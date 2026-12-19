package ru.sonsofpervouralsk;

import java.util.ArrayList;
import java.util.List;

/** Песня для гитары: ноты (по шкале нотного блока, 0..24) и слова. Текст песни авторский. */
public final class Songs {
    private Songs() {}

    /** delay - тик от начала песни, note - нота 0..24 (12 = обычная высота), lyric - строка, которая появляется на экране. */
    public record Step(int delay, int note, String lyric) {}

    private static final String[] LYRICS = {
            "Ой, печка гудит, на дворе метель,",
            "Налей-ка, брат, мускатный хмель!",
            "Егаш рифмует, Кранч мешает,",
            "Иван поленья в печь кидает.",
            "Ой, парься, парься - не робей,",
            "Нет в Первоуральске друзей веселей!"
    };

    /** Шесть фраз по восемь нот (ля минор). */
    private static final int[][] PHRASES = {
            {15, 18, 22, 18, 20, 18, 17, 15},
            {18, 22, 23, 22, 20, 18, 17, 15},
            {15, 20, 22, 20, 18, 20, 17, 15},
            {17, 20, 22, 20, 17, 18, 17, 15},
            {22, 22, 20, 22, 23, 22, 20, 18},
            {20, 18, 17, 18, 20, 17, 15, 15}
    };

    private static final int NOTE_GAP = 8;     // тиков между нотами
    private static final int PHRASE_LEN = 88;  // тиков на одну строку

    public static final List<Step> BANYA = build();

    private static List<Step> build() {
        List<Step> out = new ArrayList<>();
        for (int p = 0; p < PHRASES.length; p++) {
            int start = p * PHRASE_LEN;
            out.add(new Step(start, 3, LYRICS[p]));            // бас на начале строки
            for (int n = 0; n < PHRASES[p].length; n++) {
                out.add(new Step(start + 4 + n * NOTE_GAP, PHRASES[p][n], null));
            }
            out.add(new Step(start + 4 + 4 * NOTE_GAP, 8, null)); // бас посередине
        }
        out.sort((a, b) -> Integer.compare(a.delay(), b.delay()));
        return out;
    }

    /** Высота звука для ноты нотного блока. */
    public static float pitch(int note) {
        return (float) Math.pow(2.0, (note - 12) / 12.0);
    }
}
