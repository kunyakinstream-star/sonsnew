package ru.sonsofpervouralsk.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Рисование в древнерусском, деревенском стиле: тёмное дерево, резьба, красное и золото. */
public final class Ui {
    private Ui() {}

    public static final int WOOD_DARK = 0xFF2B170A;
    public static final int WOOD = 0xFF4A2D16;
    public static final int WOOD_MID = 0xFF5E3A1D;
    public static final int WOOD_LIGHT = 0xFF77502A;
    public static final int RED = 0xFFB3261E;
    public static final int RED_DARK = 0xFF6E1410;
    public static final int GOLD = 0xFFD9A441;
    public static final int GOLD_DARK = 0xFF8C6420;
    public static final int PARCH = 0xFFE8D5A5;
    public static final int INK = 0xFF2A1608;

    public static int argb(int alpha, int rgb) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (rgb & 0xFFFFFF);
    }

    public static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = (a >>> 24), ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int ba = (b >>> 24), br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16)
                | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    public static int hsv(float h, float s, float v) {
        h = h - (float) Math.floor(h);
        int i = (int) (h * 6);
        float f = h * 6 - i, p = v * (1 - s), q = v * (1 - f * s), t = v * (1 - (1 - f) * s);
        float r, g, b;
        switch (i % 6) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return 0xFF000000 | ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    // ---------------------------------------------------------------- дерево и резьба

    /** Деревянная доска с волокнами и резной рамкой. */
    public static void plank(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, WOOD);
        for (int i = 0; i < w; i += 5) {
            g.fill(x + i, y, x + i + 2, y + h, (i / 5) % 2 == 0 ? WOOD_MID : WOOD);
        }
        for (int j = 6; j < h - 4; j += 11) {
            g.fill(x + 3, y + j, x + w - 3, y + j + 1, argb(70, 0x000000));
        }
        frame(g, x, y, w, h);
    }

    /** Резная рамка: тёмный контур, золотая нить и красно-золотой "зубчик". */
    public static void frame(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + 1, WOOD_DARK);
        g.fill(x, y + h - 1, x + w, y + h, WOOD_DARK);
        g.fill(x, y, x + 1, y + h, WOOD_DARK);
        g.fill(x + w - 1, y, x + w, y + h, WOOD_DARK);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, GOLD_DARK);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, GOLD_DARK);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, GOLD_DARK);
        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, GOLD_DARK);
        for (int i = 4; i < w - 6; i += 4) {
            int c = ((i / 4) % 2 == 0) ? RED : GOLD;
            g.fill(x + i, y + 3, x + i + 2, y + 5, c);
            g.fill(x + i, y + h - 5, x + i + 2, y + h - 3, c);
        }
        // заклёпки по углам
        for (int[] c : new int[][] {{3, 3}, {w - 6, 3}, {3, h - 6}, {w - 6, h - 6}}) {
            g.fill(x + c[0], y + c[1], x + c[0] + 3, y + c[1] + 3, GOLD);
            g.fill(x + c[0] + 1, y + c[1] + 1, x + c[0] + 2, y + c[1] + 2, GOLD_DARK);
        }
    }

    /** Орнамент "городки" (ступенчатые треугольники) вдоль горизонтали. */
    public static void townsRow(GuiGraphicsExtractor g, int x, int y, int w, int color) {
        for (int i = 0; i + 9 <= w; i += 10) {
            g.fill(x + i, y + 4, x + i + 9, y + 6, color);
            g.fill(x + i + 2, y + 2, x + i + 7, y + 4, color);
            g.fill(x + i + 4, y, x + i + 5, y + 2, color);
        }
    }

    // ---------------------------------------------------------------- шкалы

    /** Резная шкала. frac 0..1. */
    public static void bar(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, float frac, String label,
                           int colorLow, int colorHigh, long time) {
        frac = Math.max(0f, Math.min(1f, frac));
        g.fill(x, y, x + w, y + h, WOOD_DARK);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, GOLD_DARK);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xFF1A0E06);
        int innerW = w - 4;
        int fillW = (int) (innerW * frac);
        int color = lerp(colorLow, colorHigh, frac);
        if (fillW > 0) {
            g.fill(x + 2, y + 2, x + 2 + fillW, y + h - 2, color);
            g.fill(x + 2, y + 2, x + 2 + fillW, y + 3, lerp(color, 0xFFFFFFFF, 0.35f));
            g.fill(x + 2, y + h - 3, x + 2 + fillW, y + h - 2, lerp(color, 0xFF000000, 0.35f));
        }
        for (int i = 1; i < 10; i++) {
            int tx = x + 2 + innerW * i / 10;
            g.fill(tx, y + 2, tx + 1, y + 2 + (i % 5 == 0 ? 4 : 2), argb(150, 0x000000));
        }
        if (frac > 0.85f && (time / 250) % 2 == 0) {
            g.fill(x, y, x + w, y + 1, RED);
            g.fill(x, y + h - 1, x + w, y + h, RED);
        }
        // уголки-"городки" по краям
        g.fill(x - 3, y + h / 2 - 1, x, y + h / 2 + 2, GOLD);
        g.fill(x + w, y + h / 2 - 1, x + w + 3, y + h / 2 + 2, GOLD);

        g.text(font, label, x + 5, y + (h - font.lineHeight) / 2 + 1, PARCH, true);
        String pct = Math.round(frac * 100) + "%";
        g.text(font, pct, x + w - 5 - font.width(pct), y + (h - font.lineHeight) / 2 + 1, PARCH, true);
    }

    // ---------------------------------------------------------------- текст

    public static void centered(GuiGraphicsExtractor g, Font font, String text, int cx, int y, int color, boolean shadow) {
        g.text(font, text, cx - font.width(text) / 2, y, color, shadow);
    }

    /** Крупный текст через матрицу GUI. */
    public static void big(GuiGraphicsExtractor g, Font font, String text, int cx, int y, float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(cx, y);
        g.pose().scale(scale, scale);
        g.text(font, text, -font.width(text) / 2, 0, color, true);
        g.pose().popMatrix();
    }

    /** Многострочный крупный текст по центру (строки разделены \n). */
    public static void bigLines(GuiGraphicsExtractor g, Font font, String text, int cx, int cy, float scale, int color) {
        String[] lines = text.split("\n");
        float lineH = (font.lineHeight + 2) * scale;
        float startY = cy - lineH * lines.length / 2f;
        for (int i = 0; i < lines.length; i++) {
            big(g, font, lines[i], cx, (int) (startY + i * lineH), scale, color);
        }
    }

    // ---------------------------------------------------------------- экранные эффекты

    /** Веки: closed 0..1 (1 - полностью закрыты). */
    public static void lids(GuiGraphicsExtractor g, int w, int h, float closed) {
        int lh = (int) (h * 0.5f * Math.max(0f, Math.min(1f, closed)));
        if (lh <= 0) return;
        g.fill(0, 0, w, lh, 0xFF000000);
        g.fill(0, h - lh, w, h, 0xFF000000);
        if (closed < 1f) {
            int soft = 14;
            for (int i = 0; i < soft; i++) {
                int a = (int) (200 * (1f - i / (float) soft));
                g.fill(0, lh + i, w, lh + i + 1, a << 24);
                g.fill(0, h - lh - i - 1, w, h - lh - i, a << 24);
            }
        }
    }

    /** Плавная виньетка по краям экрана. thickFrac - толщина затемнения в долях меньшей стороны. */
    public static void vignette(GuiGraphicsExtractor g, int w, int h, int rgb, float maxAlpha, float thickFrac) {
        int thick = (int) (Math.min(w, h) * thickFrac);
        int n = 24;
        int step = Math.max(1, thick / n);
        for (int i = 0; i < n; i++) {
            float k = 1f - i / (float) n;
            int a = (int) (255 * maxAlpha * k * k * k);
            if (a <= 0) continue;
            int c = argb(a, rgb);
            g.fill(i * step, i * step, (i + 1) * step, h - i * step, c);
            g.fill(w - (i + 1) * step, i * step, w - i * step, h - i * step, c);
            g.fill((i + 1) * step, i * step, w - (i + 1) * step, (i + 1) * step, c);
            g.fill((i + 1) * step, h - (i + 1) * step, w - (i + 1) * step, h - i * step, c);
        }
    }

    /** Тонкая шкала в духе ванильных, с каплей резьбы (золотой кант). */
    public static void slimBar(GuiGraphicsExtractor g, int x, int y, int w, int h, float frac,
                               int colorLow, int colorHigh, long time) {
        frac = Math.max(0f, Math.min(1f, frac));
        g.fill(x, y, x + w, y + h, 0xFF1A0E06);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, GOLD_DARK);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xFF2A2A2A);
        int iw = w - 4;
        int fw = (int) (iw * frac);
        int color = lerp(colorLow, colorHigh, frac);
        if (fw > 0) {
            g.fill(x + 2, y + 2, x + 2 + fw, y + h - 2, color);
            g.fill(x + 2, y + 2, x + 2 + fw, y + 3, lerp(color, 0xFFFFFFFF, 0.4f));
            g.fill(x + 2, y + h - 3, x + 2 + fw, y + h - 2, lerp(color, 0xFF000000, 0.35f));
        }
        for (int k = 1; k < 4; k++) {
            int tx = x + 2 + iw * k / 4;
            g.fill(tx, y + 2, tx + 1, y + h - 2, argb(110, 0x000000));
        }
        if (frac > 0.85f && (time / 300) % 2 == 0) {
            g.fill(x, y, x + w, y + 1, RED);
            g.fill(x, y + h - 1, x + w, y + h, RED);
            g.fill(x, y, x + 1, y + h, RED);
            g.fill(x + w - 1, y, x + w, y + h, RED);
        }
    }

    // ---------------------------------------------------------------- новые элементы

    /** Ромб (рисуется горизонтальными полосками). */
    public static void diamond(GuiGraphicsExtractor g, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int half = r - Math.abs(dy);
            g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, color);
        }
    }

    /** "Двоение" по краям экрана: красная кайма слева, голубая справа. Только мягкие градиенты, без полос. */
    public static void fringe(GuiGraphicsExtractor g, int w, int h, int band, float maxAlpha) {
        if (band < 2) return;
        for (int i = 0; i < band; i += 2) {
            float k = 1f - i / (float) band;
            int a = (int) (255 * maxAlpha * k * k);
            if (a <= 0) continue;
            g.fill(i, 0, i + 2, h, argb(a, 0xFF3A3A));
            g.fill(w - i - 2, 0, w - i, h, argb(a, 0x3AD8FF));
        }
    }

    /** Большая позолоченная шкала Угара: золотой градиент, бегущий блик, ромбики по краям. */
    public static void goldBar(GuiGraphicsExtractor g, int x, int y, int w, int h, float frac, long time) {
        frac = Math.max(0f, Math.min(1f, frac));
        boolean full = frac >= 0.995f;
        if (full && (time / 220) % 2 == 0) {
            g.fill(x - 4, y - 4, x + w + 4, y + h + 4, argb(70, 0xFFD25A));
        }
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xFF1A0E06);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, GOLD);
        g.fill(x, y, x + w, y + h, 0xFF5A3A10);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF140C04);
        int iw = w - 2;
        int fw = (int) (iw * frac);
        if (fw > 0) {
            for (int row = 0; row < h - 2; row++) {
                float t = row / (float) Math.max(1, h - 3);
                int c = lerp(0xFFFFE680, 0xFFB5761A, t);
                g.fill(x + 1, y + 1 + row, x + 1 + fw, y + 2 + row, c);
            }
            int sx = (int) ((time / 16) % (iw + 40)) - 20;
            for (int k = 0; k < 12; k++) {
                int bx = x + 1 + sx + k;
                if (bx >= x + 1 && bx < x + 1 + fw) {
                    g.fill(bx, y + 1, bx + 1, y + h - 1, argb(120 - k * 9, 0xFFFFFF));
                }
            }
        }
        for (int i = 1; i < 10; i++) {
            int tx = x + 1 + iw * i / 10;
            g.fill(tx, y + 1, tx + 1, y + (i % 5 == 0 ? 5 : 3), argb(130, 0x3A2208));
        }
        diamond(g, x - 5, y + h / 2, 3, GOLD);
        diamond(g, x + w + 5, y + h / 2, 3, GOLD);
        diamond(g, x - 5, y + h / 2, 1, RED);
        diamond(g, x + w + 5, y + h / 2, 1, RED);
    }
}
