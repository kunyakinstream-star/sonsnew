package ru.sonsofpervouralsk.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import ru.sonsofpervouralsk.GameManager;

public class LeninBustItem extends Item {
    public LeninBustItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            GameManager.get().openRoleScreen(sp);
        }
        return InteractionResult.SUCCESS;
    }
}
