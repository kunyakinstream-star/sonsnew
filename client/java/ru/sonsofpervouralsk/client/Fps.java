package ru.sonsofpervouralsk.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;

/**
 * Эффект зопки "как будто 30 fps": на время эффекта ограничиваем частоту кадров, потом возвращаем как было.
 * Сделано через рефлексию: если в игре что-то поменяется, эффект просто не сработает, но мод не упадёт.
 */
public final class Fps {
    private Fps() {}

    private static Integer saved;
    private static boolean broken;

    @SuppressWarnings("unchecked")
    private static OptionInstance<Integer> option(Minecraft mc) throws Exception {
        return (OptionInstance<Integer>) mc.options.getClass().getMethod("framerateLimit").invoke(mc.options);
    }

    public static void limit(Minecraft mc, boolean on) {
        if (broken) return;
        try {
            OptionInstance<Integer> o = option(mc);
            if (on) {
                if (saved == null && o.get() > 30) {
                    saved = o.get();
                    o.set(30);
                }
            } else if (saved != null) {
                o.set(saved);
                saved = null;
            }
        } catch (Throwable t) {
            broken = true;
            saved = null;
        }
    }

    /** Вернуть настройку немедленно (выход из мира, закрытие игры). */
    public static void restore(Minecraft mc) {
        limit(mc, false);
    }
}
