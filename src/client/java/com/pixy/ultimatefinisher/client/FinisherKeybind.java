package com.pixy.ultimatefinisher.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.pixy.ultimatefinisher.UltimateFinisher;
import com.pixy.ultimatefinisher.client.animation.FinisherAnimationController;
import com.pixy.ultimatefinisher.config.FinisherConfig;
import com.pixy.ultimatefinisher.networking.FinisherNetworking;
import com.pixy.ultimatefinisher.targeting.TargetLockManager;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

public final class FinisherKeybind {
    public static KeyMapping KEY;

    private FinisherKeybind() {}

    public static void register() {
        KeyMapping.Category category = KeyMapping.Category.register(UltimateFinisher.id("main"));
        KEY = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.ultimatefinisher.activate", InputConstants.Type.KEYSYM, FinisherConfig.get().defaultKeybind, category));

        if (FinisherConfig.get().logKeybindConflicts) {
            ClientLifecycleEvents.CLIENT_STARTED.register(mc -> {
                for (KeyMapping other : mc.options.keyMappings) {
                    if (other != KEY && other.same(KEY)) {
                        UltimateFinisher.LOGGER.warn("Ultimate Finisher key conflicts with '{}'. Rebind in Controls.", other.getName());
                    }
                }
            });
        }
    }

    public static void poll(Minecraft mc) {
        if (KEY == null) return;
        boolean pressed = false;
        while (KEY.consumeClick()) pressed = true;
        if (!pressed || mc.player == null || mc.level == null || mc.screen != null) return;

        // Client-side pre-check is feedback only. The server re-validates everything.
        Player target = TargetLockManager.findTarget(mc.player, FinisherConfig.get().targetRange);
        if (target == null) {
            mc.player.displayClientMessage(Component.literal("No valid target under crosshair."), true);
            return;
        }
        FinisherAnimationController.showLockIndicator(target.getId());
        ClientPlayNetworking.send(FinisherNetworking.ActivatePayload.INSTANCE);
    }
}
