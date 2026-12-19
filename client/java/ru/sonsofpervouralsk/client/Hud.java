package ru.sonsofpervouralsk.client;

import java.util.Random;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import ru.sonsofpervouralsk.Balance;
import ru.sonsofpervouralsk.ModItems;
import ru.sonsofpervouralsk.Role;

/** HUD мода: шкалы (Угар, Опьянение, Жара), сообщения, слова песни и все экранные эффекты. */
public final class Hud {
    private Hud() {}

    private static final String[] SQUIRREL = {
            "...DDDD.......D...D...",
            "..DDOODD......DD..D...",
            ".DDOOOODD.....DO.DO...",
            ".DOOOLOOD.....DDDDDD..",
            "DOOOLLLOOD....DDOODD..",
            "DOOLLLLLOD...DDOOOODD.",
            "DOOLLLLLODDDDDOOOKOOD.",
            "DOOLLLLLDOOOODOOOOOOK.",
            "DOOLLLLDOOOOODDOOOODD.",
            "DOOOLLDOOOOCCCDDOODD..",
            ".DOOOLDOOOCCCCCDDDD...",
            ".DDOOODOOOCCCCCCD.....",
            "..DDOODDOOCCCCCC......",
            "...DDDD.DOOCCCC.......",
            "........DDDDDDDD......",
            "........DDD..DDD......"
    };

    private static int squirrelColor(char c) {
        return switch (c) {
            case 'O' -> 0xFFC8691E;
            case 'D' -> 0xFF6E370F;
            case 'C' -> 0xFFF0D7A5;
            case 'K' -> 0xFF000000;
            case 'L' -> 0xFFE69646;
            default -> 0;
        };
    }

    // =====================================================================
    //  Слой эффектов (под хотбаром)
    // =====================================================================

    public static void renderEffects(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !ClientState.active) return;
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        long time = System.currentTimeMillis();
        float di = ClientState.drunkI();
        float hi = ClientState.heatI();
        float zi = ClientState.zopkaI();
        boolean smoking = ClientState.smoke > 0;

        // Настоящее размытие картинки: пьяному всё вокруг расплывается (и немного - под зопкой).
        if (mc.gui.screen() == null && ClientState.sleep <= 0 && (di >= 0.3f || zi > 0.3f)) {
            Blur.apply(g);
        }

        // Лёгкая дымка: контраст чуть падает, картинка "мылится".
        float haze = Math.max(di * 0.07f, smoking ? 0.07f : 0f);
        if (haze > 0.005f) {
            float breathe = 0.85f + 0.15f * (float) Math.sin(time / 900.0);
            g.fill(0, 0, w, h, Ui.argb((int) (255 * haze * breathe), 0xE6E6EE));
        }

        if (di > 0.05f) {
            // Тёплая "плывущая" пелена.
            float swim = 0.6f + 0.4f * (float) Math.sin(time / 1300.0);
            g.fill(0, 0, w, h, Ui.argb((int) (255 * di * 0.07f * swim), 0xFFD9A0));
            // Двоение по краям: красная и голубая кайма, дышит и смещается.
            float off = 0.5f + 0.5f * (float) Math.sin(time / 700.0);
            int band = (int) (w * (0.03f + 0.09f * di) * (0.7f + 0.6f * off));
            Ui.fringe(g, w, h, band, Math.min(0.30f, di * 0.32f));
        }

        // Туннельное зрение: темнеет по краям и "дышит" вместе с пьяной головой.
        float sleepy = Math.max(0f, (di - Balance.STAGE_SLEEPY / 100f) / (1f - Balance.STAGE_SLEEPY / 100f));
        float dark = Math.min(0.9f, di * 0.62f + (smoking ? 0.22f : 0f) + sleepy * 0.25f);
        if (dark > 0.02f) {
            float thick = 0.20f + di * 0.14f + 0.03f * (float) Math.sin(time / 1100.0);
            Ui.vignette(g, w, h, 0x000000, dark, thick);
        }
        // Засыпает: весь экран темнеет (глаза пока не закрываются, это случится при полном опьянении).
        if (sleepy > 0f && ClientState.sleep <= 0) {
            g.fill(0, 0, w, h, Ui.argb((int) (255 * 0.5f * sleepy), 0x000000));
        }

        // Жара: красный экран, пульсирует всё чаще.
        if (hi > 0.35f) {
            float k = (hi - 0.35f) / 0.65f;
            float pulse = 0.75f + 0.25f * (float) Math.sin(time / (420.0 - 280.0 * k));
            g.fill(0, 0, w, h, Ui.argb((int) (255 * 0.38f * k * pulse), 0xC01010));
            Ui.vignette(g, w, h, 0x7A0000, 0.7f * k, 0.25f);
        }

        // Зопка: красноватое мигание, разноцветные глюки и вспышки.
        if (zi > 0.01f) {
            renderZopka(g, w, h, time, zi);
        }

        // Тошнит.
        if (ClientState.vomit > 0) {
            g.fill(0, 0, w, h, Ui.argb((int) (255 * 0.40f * Math.min(1f, ClientState.vomit / 20f)), 0x6BBF3A));
        }

        // Дымные клубы (сигарета - мелкие, зопка - огромные).
        for (float[] pf : ClientState.puffs) {
            float life = pf[3] / pf[4];
            float a = (float) Math.sin(Math.PI * life) * 0.05f * (pf.length > 7 ? pf[7] : 1f);
            int cx = (int) (pf[0] * w);
            int cy = (int) (pf[1] * h);
            int size = (int) (pf[2] * (0.7f + 0.6f * life));
            for (int layer = 0; layer < 4; layer++) {
                int r = size * (4 - layer) / 4;
                g.fill(cx - r, cy - r, cx + r, cy + r, Ui.argb((int) (255 * a), 0xD2D2DC));
            }
        }

        // Белочка.
        if (ClientState.squirrelTicks > 0) {
            drawSquirrel(g, w, h, time);
        }
    }

    private static void renderZopka(GuiGraphicsExtractor g, int w, int h, long time, float zi) {
        // Мигающее покраснение.
        boolean on = ((time / 170) % 3) != 0;
        g.fill(0, 0, w, h, Ui.argb((int) (255 * zi * (on ? 0.20f : 0.07f)), 0xFF2A1E));

        // Радужная кайма по краям, цвет плавно ходит по кругу.
        float hue = (time % 6000) / 6000f;
        Ui.vignette(g, w, h, Ui.hsv(hue, 0.85f, 1f) & 0xFFFFFF, 0.55f * zi, 0.20f);

        // Цветные ромбы-глюки: набор меняется несколько раз в секунду.
        long step = time / 130;
        Random r = new Random(step * 7919L + 13);
        for (int i = 0; i < 12; i++) {
            int cx = r.nextInt(w);
            int cy = r.nextInt(h);
            int rad = 10 + r.nextInt(34);
            int col = Ui.hsv(r.nextFloat(), 0.9f, 1f) & 0xFFFFFF;
            Ui.diamond(g, cx, cy, rad, Ui.argb((int) (255 * zi * 0.16f), col));
            Ui.diamond(g, cx, cy, rad / 2, Ui.argb((int) (255 * zi * 0.14f), 0xFFFFFF));
        }

        // Вспышка раз в пару секунд.
        long cycle = 2100;
        float f = (time % cycle) / (float) cycle;
        if (f < 0.07f) {
            float fl = 1f - f / 0.07f;
            int col = Ui.hsv(((time / cycle) * 0.173f) % 1f, 0.7f, 1f) & 0xFFFFFF;
            g.fill(0, 0, w, h, Ui.argb((int) (255 * 0.30f * zi * fl), col));
        }
    }

    private static void drawSquirrel(GuiGraphicsExtractor g, int w, int h, long time) {
        int px = Math.max(2, h / 90);
        int sw = SQUIRREL[0].length();
        float progress = 1f - ClientState.squirrelTicks / 90f;
        float travel = progress * (w + sw * px * 2) - sw * px;
        int baseX = (int) (ClientState.squirrelRight ? travel : w - travel - sw * px);
        int baseY = (int) (h * ClientState.squirrelY + Math.sin(progress * 38) * px * 2);
        for (int row = 0; row < SQUIRREL.length; row++) {
            for (int col = 0; col < sw; col++) {
                char c = SQUIRREL[row].charAt(ClientState.squirrelRight ? col : sw - 1 - col);
                if (c == '.') continue;
                int x = baseX + col * px;
                int y = baseY + row * px;
                g.fill(x, y, x + px, y + px, squirrelColor(c));
            }
        }
    }

    // =====================================================================
    //  Слой интерфейса (под чатом)
    // =====================================================================

    public static void renderUi(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Font font = mc.font;
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        long time = System.currentTimeMillis();

        if (ClientState.active) {
            renderLids(g, w, h);
        }

        if (ClientState.active && ClientState.role >= 0) {
            renderBars(g, font, time);
        } else if (!ClientState.active) {
            renderWaiting(g, font, mc);
        }

        if (ClientState.active && ClientState.gameOver > 0) {
            Ice.render(g, font, w, h, ClientState.gameOver, time);
        }

        renderMessage(g, font, w, h);
        renderLyric(g, font, w, h);

        if (ClientState.active && ClientState.gameOver <= 0 && ClientState.sleep > 0
                && Balance.SLEEP_TICKS - ClientState.sleep > 40) {
            Ui.big(g, font, "Зачем я набухался..", w / 2, h / 2 - 10, 2.4f, Ui.argb(255, 0xD0C8B8));
            Ui.centered(g, font, "Zzz...  " + (ClientState.sleep / 20) + " с", w / 2, h / 2 + 22,
                    Ui.argb(255, 0x8A8070), false);
        }
    }

    /** Веки закрываются только когда игрок реально засыпает (шкала опьянения заполнена). */
    private static void renderLids(GuiGraphicsExtractor g, int w, int h) {
        if (ClientState.gameOver > 0 || ClientState.sleep <= 0) return;
        float closed = Math.min(1f, (Balance.SLEEP_TICKS - ClientState.sleep) / 40f);
        Ui.lids(g, w, h, closed);
    }

    private static void renderBars(GuiGraphicsExtractor g, Font font, long time) {
        int x = 8, y = 8;

        // Общая шкала Угара: крупнее остальных, позолоченная.
        int uw = 124;
        g.text(font, "УГАР", x, y, Ui.GOLD, true);
        String upct = Math.round(ClientState.shownUgar) + "%";
        g.text(font, upct, x + uw - font.width(upct), y, 0xFFFFE08A, true);
        Ui.goldBar(g, x, y + 11, uw, 12, ClientState.shownUgar / 100f, time);

        int by = y + 32;
        int bw = 98;
        drawBar(g, font, x, by, bw, "Опьянение", ClientState.shownDrunk, 0xFFE0A030, 0xFFD1521F, time);
        drawBar(g, font, x, by + 25, bw, "Жара", ClientState.shownPressure, 0xFFE08A2A, 0xFFD31C1C, time);

        int ty = by + 51;
        Role r = Role.byId(ClientState.role);
        if (r != null) {
            g.text(font, r.title + " - " + r.profession, x, ty, Ui.GOLD, true);
            String extra = switch (r) {
                case IVAN -> "Печь твоя";
                case KRANCH -> "Шейкер: ПКМ";
                case GOSHAN -> "Поставка " + fmt(ClientState.abilityCd);
                case EGASH -> ClientState.abilityCd > 0 ? "Стих " + fmt(ClientState.abilityCd) : "Стих готов";
            };
            g.text(font, extra, x, ty + 10, Ui.PARCH, true);
            if (ClientState.guitar > 0) {
                int cd = ClientState.guitar - 1;
                g.text(font, cd > 0 ? "Гитара " + fmt(cd) : "Гитара готова", x, ty + 20, 0xFFE0B060, true);
            }
        }
    }

    private static void drawBar(GuiGraphicsExtractor g, Font font, int x, int y, int bw, String label, float value,
                                int low, int high, long time) {
        g.text(font, label, x, y, Ui.PARCH, true);
        String pct = Math.round(value) + "%";
        g.text(font, pct, x + bw - font.width(pct), y, 0xFFB8A890, true);
        Ui.slimBar(g, x, y + 10, bw, 9, value / 100f, low, high, time);
    }

    /** Подсказка о выборе роли - только пока игрок держит Бюст Ленина. */
    private static void renderWaiting(GuiGraphicsExtractor g, Font font, Minecraft mc) {
        boolean holdsBust = mc.player.getMainHandItem().is(ModItems.LENIN_BUST)
                || mc.player.getOffhandItem().is(ModItems.LENIN_BUST);
        if (!holdsBust) return;
        String text = ClientState.role >= 0
                ? "Ждём остальных: " + ClientState.ready + "/" + ClientState.total
                : "Выбери роль: ПКМ (" + ClientState.ready + "/" + ClientState.total + ")";
        int w = font.width(text) + 20;
        Ui.plank(g, 6, 6, w, 22);
        g.text(font, text, 16, 13, Ui.PARCH, true);
    }

    private static void renderMessage(GuiGraphicsExtractor g, Font font, int w, int h) {
        if (ClientState.msgTicks <= 0 || ClientState.msgText.isEmpty()) return;
        float fade = Math.min(1f, ClientState.msgTicks / 12f);
        int alpha = Math.max(8, (int) (255 * fade));
        if (ClientState.msgStyle == 0) {
            String[] lines = ClientState.msgText.split("\n");
            int tw = 0;
            for (String l : lines) tw = Math.max(tw, font.width(l));
            int pw = tw + 28;
            int ph = lines.length * 11 + 14;
            int px = (w - pw) / 2;
            int py = 12;
            if (fade >= 1f) {
                Ui.plank(g, px, py, pw, ph);
            } else {
                g.fill(px, py, px + pw, py + ph, Ui.argb(alpha, 0x4A2D16));
            }
            for (int i = 0; i < lines.length; i++) {
                Ui.centered(g, font, lines[i], w / 2, py + 8 + i * 11, Ui.argb(alpha, 0xE8D5A5), true);
            }
        } else {
            float scale = ClientState.msgText.contains("\n") ? 1.5f : 2.4f;
            Ui.bigLines(g, font, ClientState.msgText, w / 2, (int) (h * 0.28f), scale, Ui.argb(alpha, 0xD9A441));
        }
    }

    /** Слова песни внизу экрана, над хотбаром. */
    private static void renderLyric(GuiGraphicsExtractor g, Font font, int w, int h) {
        if (ClientState.lyricTicks <= 0 || ClientState.lyricText.isEmpty()) return;
        float fadeIn = Math.min(1f, (ClientState.lyricMax - ClientState.lyricTicks) / 8f);
        float fadeOut = Math.min(1f, ClientState.lyricTicks / 14f);
        float fade = Math.min(fadeIn, fadeOut);
        int alpha = Math.max(8, (int) (255 * fade));
        int tw = (int) (font.width(ClientState.lyricText) * 1.6f) + 24;
        int cy = h - 78;
        g.fill(w / 2 - tw / 2, cy - 6, w / 2 + tw / 2, cy + 20, Ui.argb((int) (alpha * 0.45f), 0x1A0E06));
        Ui.big(g, font, ClientState.lyricText, w / 2, cy, 1.6f, Ui.argb(alpha, 0xFFD25A));
    }

    private static String fmt(int ticks) {
        int sec = ticks / 20;
        return (sec / 60) + ":" + String.format("%02d", sec % 60);
    }
}
