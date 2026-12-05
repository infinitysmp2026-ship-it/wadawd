package com.pixy.ultimatefinisher.sound;

import com.pixy.ultimatefinisher.UltimateFinisher;
import com.pixy.ultimatefinisher.config.FinisherConfig;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

public final class FinisherSoundManager {
    public static SoundEvent ABILITY_ACTIVATE, TELEPORT, FINISHER_IMPACT, ENERGY_BURST, CINEMATIC_KNOCKBACK;

    private FinisherSoundManager() {}

    public static void register() {
        ABILITY_ACTIVATE = reg("ability_activate");
        TELEPORT = reg("teleport");
        FINISHER_IMPACT = reg("finisher_impact");
        ENERGY_BURST = reg("energy_burst");
        CINEMATIC_KNOCKBACK = reg("cinematic_knockback");
    }

    private static SoundEvent reg(String name) {
        var id = UltimateFinisher.id(name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void play(ServerLevel level, Vec3 pos, SoundEvent event, float pitch) {
        float vol = FinisherConfig.get().soundVolume;
        if (vol > 0f) level.playSound(null, pos.x, pos.y, pos.z, event, SoundSource.PLAYERS, vol, pitch);
    }
}
