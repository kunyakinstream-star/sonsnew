package ru.sonsofpervouralsk.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import ru.sonsofpervouralsk.GameManager;

/** Сборник стихов Егаша: ПКМ - прочитать стих (раз в 5 минут). */
public class PoemBookItem extends Item {
    public PoemBookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            GameManager.get().readPoem(sp);
        }
        return InteractionResult.SUCCESS;
    }
}
