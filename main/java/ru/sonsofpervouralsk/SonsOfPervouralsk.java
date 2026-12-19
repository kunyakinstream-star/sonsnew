package ru.sonsofpervouralsk;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public class SonsOfPervouralsk implements ModInitializer {
    public static final String MOD_ID = "sons_of_pervouralsk";

    @Override
    public void onInitialize() {
        Net.register();
        ModBlocks.init();
        ModItems.init();
        ModCreativeTab.init();

        ServerPlayNetworking.registerGlobalReceiver(Net.SelectRolePayload.TYPE,
                (payload, ctx) -> GameManager.get().selectRole(ctx.server(), ctx.player(), payload.role()));
        ServerPlayNetworking.registerGlobalReceiver(Net.ShakePayload.TYPE,
                (payload, ctx) -> GameManager.get().shake(ctx.player(), payload.slotA(), payload.slotB(), payload.slotC()));

        ServerTickEvents.END_SERVER_TICK.register(server -> GameManager.get().tick(server));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> GameManager.reset());

        // Печка: только Иван (после выбора роли), дрова "закидываются" ПКМ, термометр показывает цифры.
        UseBlockCallback.EVENT.register((player, level, hand, hit) ->
                GameManager.get().onUseBlock(player, level, hand, hit));

        // Запоминаем, что игрок бросил взрывную бутылочку воды (для "поддать пару" на печке).
        UseItemCallback.EVENT.register((player, level, hand) ->
                GameManager.get().onUseItem(player, level, hand));
        // Бутылочка разбилась (сущность исчезла) - смотрим, упала ли она на печку.
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) ->
                GameManager.get().onEntityGone(entity, world));
    }
}
