package com.pixy.ultimatefinisher.knockback;

import com.pixy.ultimatefinisher.config.FinisherConfig;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;

public final class CinematicKnockbackManager {
    private CinematicKnockbackManager() {}

    /**
     * One velocity impulse applied server-side; vanilla physics does the rest, so there is no
     * client-driven movement. Respects knockback resistance (LivingEntity.knockback does).
     */
    public static void apply(ServerPlayer attacker, ServerPlayer target) {
        FinisherConfig cfg = FinisherConfig.get();
        if (cfg.knockbackStrength <= 0 || !target.isAlive()) return;
        target.knockback(cfg.knockbackStrength, attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
        target.setDeltaMovement(target.getDeltaMovement().add(0, cfg.knockbackUpward, 0));
        target.connection.send(new ClientboundSetEntityMotionPacket(target));
    }
}
