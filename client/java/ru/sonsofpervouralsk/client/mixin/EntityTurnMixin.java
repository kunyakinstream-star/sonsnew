package ru.sonsofpervouralsk.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import ru.sonsofpervouralsk.client.ClientState;

/** Клиентский миксин: пьяному игроку тяжелее вертеть мышью (камера "вязнет"). */
@Mixin(Entity.class)
public abstract class EntityTurnMixin {
    @ModifyVariable(method = "turn", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private double sons$heavyYaw(double value) {
        return ((Object) this instanceof LocalPlayer) ? value * ClientState.turnFactor() : value;
    }

    @ModifyVariable(method = "turn", at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
    private double sons$heavyPitch(double value) {
        return ((Object) this instanceof LocalPlayer) ? value * ClientState.turnFactor() : value;
    }
}
