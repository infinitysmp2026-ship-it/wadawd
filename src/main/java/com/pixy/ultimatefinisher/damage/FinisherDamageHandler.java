package com.pixy.ultimatefinisher.damage;

import com.pixy.ultimatefinisher.config.FinisherConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;

public final class FinisherDamageHandler {
    private FinisherDamageHandler() {}

    /**
     * Server-only. Called exactly once per session (FinisherManager guards with Session.impacted).
     * armorBypass uses the magic damage type (ignores armor; still affected by Resistance, Absorption, magic-protection).
     * @return true if the target actually took damage.
     */
    public static boolean apply(ServerPlayer attacker, ServerPlayer target) {
        FinisherConfig cfg = FinisherConfig.get();
        ServerLevel level = (ServerLevel) target.level();
        DamageSource src = cfg.armorBypass
                ? level.damageSources().indirectMagic(attacker, attacker)
                : level.damageSources().playerAttack(attacker);
        if (target.isInvulnerableTo(level, src)) return false;
        if (cfg.ignoreInvulnerabilityFrames) target.invulnerableTime = 0;
        return target.hurtServer(level, src, cfg.baseDamage);
    }
}
