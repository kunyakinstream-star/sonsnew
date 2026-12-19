package ru.sonsofpervouralsk.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import ru.sonsofpervouralsk.Net;

public class SonsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(Net.StatePayload.TYPE,
                (payload, ctx) -> ClientState.apply(payload));
        ClientPlayNetworking.registerGlobalReceiver(Net.MessagePayload.TYPE,
                (payload, ctx) -> ClientState.showMessage(payload));
        ClientPlayNetworking.registerGlobalReceiver(Net.LyricPayload.TYPE,
                (payload, ctx) -> ClientState.showLyric(payload));
        ClientPlayNetworking.registerGlobalReceiver(Net.OpenRoleScreenPayload.TYPE,
                (payload, ctx) -> ctx.client().gui.setScreen(
                        new RoleScreen(payload.takenMask(), payload.myRole(), payload.locked())));
        ClientPlayNetworking.registerGlobalReceiver(Net.OpenShakerPayload.TYPE,
                (payload, ctx) -> ctx.client().gui.setScreen(new ShakerScreen()));

        ClientTickEvents.END_CLIENT_TICK.register(client -> ClientState.tick(client));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientState.reset());
        // Если игру закрыли посреди зопки - вернуть частоту кадров как была.
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Fps.restore(client));

        HudElementRegistry.attachElementBefore(VanillaHudElements.HOTBAR, Net.id("effects"), Hud::renderEffects);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Net.id("ui"), Hud::renderUi);
    }
}
