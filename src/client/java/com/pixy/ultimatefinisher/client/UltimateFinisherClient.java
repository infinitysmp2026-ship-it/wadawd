package com.pixy.ultimatefinisher.client;

import com.pixy.ultimatefinisher.client.animation.FinisherAnimationController;
import com.pixy.ultimatefinisher.client.animation.FinisherRemainsRenderer;
import com.pixy.ultimatefinisher.entities.FinisherRemainsEntity;
import com.pixy.ultimatefinisher.networking.FinisherNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class UltimateFinisherClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        FinisherKeybind.register();
        EntityRendererRegistry.register(FinisherRemainsEntity.TYPE, FinisherRemainsRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(FinisherNetworking.StatePayload.TYPE,
                (payload, context) -> FinisherAnimationController.onPacket(payload));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            FinisherKeybind.poll(mc);
            FinisherAnimationController.tick(mc);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> FinisherAnimationController.clear());
    }
}
