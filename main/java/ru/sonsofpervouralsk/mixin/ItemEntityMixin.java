package ru.sonsofpervouralsk.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import ru.sonsofpervouralsk.GameManager;
import ru.sonsofpervouralsk.ModItems;

/** Угольки (ember) может подобрать только Иван. */
@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void sons$emberOnlyForIvan(Player player, CallbackInfo ci) {
        ItemEntity self = (ItemEntity) (Object) this;
        if (self.getItem().is(ModItems.EMBER) && !GameManager.isIvan(player)) {
            ci.cancel();
        }
    }
}
