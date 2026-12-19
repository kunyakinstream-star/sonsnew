package ru.sonsofpervouralsk;

import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.Consumable;

/**
 * Компоненты "употребляемое": анимация и звук.
 * Весь код, зависящий от класса Consumable, собран здесь, чтобы при смене пакета
 * в новых версиях Minecraft править только этот файл.
 */
public final class ModConsumables {
    private ModConsumables() {}

    /** Питьё: анимация и звук питья, без частиц еды. */
    public static final Consumable DRINK = Consumable.builder()
            .consumeSeconds(1.6f)
            .animation(ItemUseAnimation.DRINK)
            .sound(SoundEvents.GENERIC_DRINK)
            .hasConsumeParticles(false)
            .build();

    /** Затяжка: рука у рта (поза горна), тихий звук зажигалки, без частиц еды. */
    public static final Consumable DRAG = Consumable.builder()
            .consumeSeconds(1.5f)
            .animation(ItemUseAnimation.TOOT_HORN)
            .sound(Holder.direct(SoundEvent.createVariableRangeEvent(Net.mc("item.flintandsteel.use"))))
            .hasConsumeParticles(false)
            .build();
}
