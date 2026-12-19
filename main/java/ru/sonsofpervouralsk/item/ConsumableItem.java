package ru.sonsofpervouralsk.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import ru.sonsofpervouralsk.GameManager;

/** Напитки, сигареты, зопка и чипсы: вся логика эффектов живёт в GameManager.onConsume. */
public class ConsumableItem extends Item {
    public enum Kind { BEREZKA, MUSKAT, PIVO, CRANCH, CIGARETTE, ZOPKA, CHIPS }

    private final Kind kind;

    public ConsumableItem(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide() && entity instanceof ServerPlayer player) {
            GameManager.get().onConsume(player, kind);
        }
        return super.finishUsingItem(stack, level, entity);
    }
}
