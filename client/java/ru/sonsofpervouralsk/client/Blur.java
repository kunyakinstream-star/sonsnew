package ru.sonsofpervouralsk.client;

import java.lang.reflect.Method;

/**
 * Настоящее размытие картинки игры (то же, что размывает фон меню). Метод ищется по имени через рефлексию:
 * если в этой версии игры его нет или он ругается, размытие тихо отключается, всё остальное работает.
 * Сила размытия берётся из настройки "Размытие фона меню" (Настройки -> Видео).
 */
public final class Blur {
    private Blur() {}

    private static Method method;
    private static boolean searched;
    private static boolean broken;

    public static void apply(Object graphics) {
        if (broken) return;
        try {
            if (!searched) {
                searched = true;
                for (Method m : graphics.getClass().getMethods()) {
                    if (m.getParameterCount() == 0 && m.getName().toLowerCase().contains("blur")) {
                        method = m;
                        break;
                    }
                }
            }
            if (method == null) {
                broken = true;
                return;
            }
            method.invoke(graphics);
        } catch (Throwable t) {
            broken = true;
        }
    }
}
