package ru.sonsofpervouralsk.client;

import java.util.Random;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import ru.sonsofpervouralsk.Balance;

/** Экран GAME OVER: комната на глазах покрывается льдом. */
public final class Ice {
    private Ice() {}

    private static final int SPIKES = 16;
    // для каждой из 4 сторон: позиция (0..1), длина (0.4..1), толщина
    private static final float[][][] EDGE = new float[4][SPIKES][3];
    private static final float[][] SNOW = new float[60][3];

    static {
        Random r = new Random(1917);
        for (int e = 0; e < 4; e++) {
            for (int i = 0; i < SPIKES; i++) {
                EDGE[e][i][0] = (i + 0.2f + r.nextFloat() * 0.6f) / SPIKES;
                EDGE[e][i][1] = 0.4f + r.nextFloat() * 0.6f;
                EDGE[e][i][2] = 0.12f + r.nextFloat() * 0.12f;
            }
        }
        for (float[] s : SNOW) {
            s[0] = r.nextFloat();
            s[1] = r.nextFloat();
            s[2] = 0.3f + r.nextFloat() * 0.7f;
        }
    }

    public static void render(GuiGraphicsExtractor g, Font font, int w, int h, int ticksLeft, long time) {
        int elapsed = Balance.GAME_OVER_TICKS - ticksLeft;
        float p = Math.min(1f, elapsed / 90f);            // рост льда
        float fadeIn = Math.min(1f, elapsed / 30f);
        float fadeOut = Math.min(1f, ticksLeft / 20f);
        float master = fadeIn * fadeOut;

        // синий холодный фон
        g.fill(0, 0, w, h, Ui.argb((int) (255 * 0.80f * master), 0x0A2552));
        g.fill(0, 0, w, h, Ui.argb((int) (255 * 0.14f * p * master), 0x66CCFF));

        // иней по краям
        Ui.vignette(g, w, h, 0xCFF1FF, 0.95f * master * p, 0.10f + 0.34f * p);

        // ледяные шипы со всех сторон
        float maxLen = Math.min(w, h) * 0.30f * p;
        for (int e = 0; e < 4; e++) {
            for (int i = 0; i < SPIKES; i++) {
                float[] sp = EDGE[e][i];
                int len = (int) (maxLen * sp[1]);
                if (len < 4) continue;
                int along = (int) (sp[0] * (e < 2 ? w : h));
                spike(g, e, along, len, sp[2], w, h, master);
            }
        }

        // снег
        for (float[] s : SNOW) {
            float y = ((s[1] + time / (9000f / s[2])) % 1f) * h;
            float x = (s[0] + (float) Math.sin(time / 1300.0 + s[1] * 20) * 0.01f) * w;
            int a = (int) (200 * master * s[2]);
            int sz = s[2] > 0.7f ? 2 : 1;
            g.fill((int) x, (int) y, (int) x + sz, (int) y + sz, Ui.argb(a, 0xFFFFFF));
        }

        // надпись: дрожит от холода
        if (elapsed > 25) {
            float ta = Math.min(1f, (elapsed - 25) / 30f) * fadeOut;
            int ox = (int) Math.round(Math.sin(time / 55.0) * 1.2);
            int oy = (int) Math.round(Math.cos(time / 61.0) * 1.0);
            String text = "GAME OVER. В баньке -30°";
            int cx = w / 2 + ox, cy = h / 2 - 10 + oy;
            Ui.big(g, font, text, cx + 2, cy + 2, 2.2f, Ui.argb((int) (255 * ta), 0x061638));
            Ui.big(g, font, text, cx - 1, cy - 1, 2.2f, Ui.argb((int) (200 * ta), 0x6FD3FF));
            Ui.big(g, font, text, cx, cy, 2.2f, Ui.argb((int) (255 * ta), 0xEAF8FF));
            Ui.centered(g, font, "Печь погасла. Все заснули на морозе...", w / 2, h / 2 + 24,
                    Ui.argb((int) (230 * ta), 0xA9DFFF), true);
        }
    }

    private static void spike(GuiGraphicsExtractor g, int edge, int along, int len, float thick, int w, int h, float master) {
        for (int s = 0; s < len; s += 4) {
            int half = Math.max(1, (int) ((len - s) * thick));
            float t = s / (float) len;
            int base = t < 0.5f ? 0xFF6FB8E8 : 0xFFBFE9FF;
            int color = Ui.argb((int) (230 * master), base);
            int core = Ui.argb((int) (230 * master), 0xFFFFFFFF);
            switch (edge) {
                case 0 -> {      // сверху
                    g.fill(along - half, s, along + half, s + 4, color);
                    g.fill(along - 1, s, along + 1, s + 4, core);
                }
                case 1 -> {      // снизу
                    g.fill(along - half, h - s - 4, along + half, h - s, color);
                    g.fill(along - 1, h - s - 4, along + 1, h - s, core);
                }
                case 2 -> {      // слева
                    g.fill(s, along - half, s + 4, along + half, color);
                    g.fill(s, along - 1, s + 4, along + 1, core);
                }
                default -> {     // справа
                    g.fill(w - s - 4, along - half, w - s, along + half, color);
                    g.fill(w - s - 4, along - 1, w - s, along + 1, core);
                }
            }
        }
    }
}
