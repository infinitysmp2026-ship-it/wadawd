package com.pixy.ultimatefinisher.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.pixy.ultimatefinisher.UltimateFinisher;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Mth;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Loaded from config/ultimatefinisher.json. Server values are authoritative; visual values are read per-side. */
public class FinisherConfig {
    public boolean abilityEnabled = true;
    public int defaultKeybind = 71;            // GLFW_KEY_G; changeable in Controls
    public double targetRange = 20.0;
    public float baseDamage = 20.0f;
    public boolean armorBypass = true;
    public boolean ignoreInvulnerabilityFrames = true;
    public boolean teleportEnabled = true;
    public boolean teleportSafetyChecks = true;
    public int animationTicks = 50;            // total length of the sequence
    public double knockbackStrength = 1.6;
    public double knockbackUpward = 0.45;
    public float particleIntensity = 1.0f;     // 0 disables
    public float soundVolume = 1.0f;
    public float cameraShake = 1.0f;           // 0 disables (client)
    public boolean teamProtection = true;
    public boolean respectPvpSetting = true;
    public String permissionMode = "ALL";      // ALL | TAG_REQUIRED
    public String requiredTag = "finisher_allowed";
    public String deniedTag = "finisher_denied";
    public int cooldownTicks = 0;              // 0 = none (a 4-tick anti-spam guard still applies)
    public int remainsLifetimeTicks = 100;
    public boolean logKeybindConflicts = true;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static FinisherConfig instance = new FinisherConfig();

    public static FinisherConfig get() { return instance; }

    public static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("ultimatefinisher.json");
        try {
            if (Files.exists(path)) {
                FinisherConfig loaded = GSON.fromJson(Files.readString(path), FinisherConfig.class);
                if (loaded != null) instance = loaded;
            }
            instance.sanitize();
            Files.writeString(path, GSON.toJson(instance));
        } catch (IOException | RuntimeException e) {
            UltimateFinisher.LOGGER.error("Could not read/write config, using defaults", e);
            instance = new FinisherConfig();
        }
    }

    private void sanitize() {
        targetRange = Mth.clamp(targetRange, 2.0, 64.0);
        baseDamage = Math.max(0f, baseDamage);
        animationTicks = Mth.clamp(animationTicks, 20, 200);
        knockbackStrength = Mth.clamp(knockbackStrength, 0.0, 5.0);
        knockbackUpward = Mth.clamp(knockbackUpward, 0.0, 1.5);
        particleIntensity = Mth.clamp(particleIntensity, 0f, 3f);
        soundVolume = Mth.clamp(soundVolume, 0f, 2f);
        cameraShake = Mth.clamp(cameraShake, 0f, 3f);
        cooldownTicks = Math.max(0, cooldownTicks);
        remainsLifetimeTicks = Mth.clamp(remainsLifetimeTicks, 20, 1200);
    }
}
