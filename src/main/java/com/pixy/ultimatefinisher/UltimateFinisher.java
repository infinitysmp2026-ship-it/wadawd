package com.pixy.ultimatefinisher;

import com.pixy.ultimatefinisher.ability.FinisherManager;
import com.pixy.ultimatefinisher.config.FinisherConfig;
import com.pixy.ultimatefinisher.entities.FinisherRemainsEntity;
import com.pixy.ultimatefinisher.networking.FinisherNetworking;
import com.pixy.ultimatefinisher.sound.FinisherSoundManager;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class UltimateFinisher implements ModInitializer {
    public static final String MOD_ID = "ultimatefinisher";
    public static final Logger LOGGER = LoggerFactory.getLogger("UltimateFinisher");

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        FinisherConfig.load();
        FinisherSoundManager.register();
        FinisherRemainsEntity.register();
        FinisherNetworking.registerPayloads();
        FinisherNetworking.registerServerReceivers();
        FinisherManager.init();
        LOGGER.info("Ultimate Finisher initialised");
    }
}
