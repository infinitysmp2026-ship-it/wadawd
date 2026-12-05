package com.pixy.ultimatefinisher.targeting;

import com.pixy.ultimatefinisher.config.FinisherConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.Set;

/** findTarget/hasLineOfSight are side-agnostic (client indicator + server authority). validate/canUse are server-only. */
public final class TargetLockManager {
    private TargetLockManager() {}

    public static Player findTarget(Player viewer, double range) {
        Vec3 eye = viewer.getEyePosition();
        Vec3 look = viewer.getViewVector(1f);
        Vec3 end = eye.add(look.scale(range));
        AABB search = viewer.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);
        Player best = null;
        double bestD = range * range;
        for (Player p : viewer.level().players()) {
            if (p == viewer || p.isSpectator() || !p.isAlive()) continue;
            if (!p.getBoundingBox().intersects(search)) continue;
            Optional<Vec3> hit = p.getBoundingBox().inflate(0.1).clip(eye, end);
            if (hit.isEmpty()) continue;
            double d = eye.distanceToSqr(hit.get());
            if (d < bestD) { bestD = d; best = p; }
        }
        return best;
    }

    public static boolean hasLineOfSight(Player viewer, Player target) {
        Vec3 eye = viewer.getEyePosition();
        Vec3[] points = { target.getEyePosition(), target.position().add(0, target.getBbHeight() * 0.5, 0) };
        for (Vec3 to : points) {
            BlockHitResult r = viewer.level().clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, viewer));
            if (r.getType() == HitResult.Type.MISS) return true;
        }
        return false;
    }

    /** @return null if allowed, otherwise a short reason. */
    public static String canUse(ServerPlayer p) {
        FinisherConfig cfg = FinisherConfig.get();
        if (!cfg.abilityEnabled) return "Ultimate Finisher is disabled on this server.";
        if (!p.isAlive() || p.isSpectator()) return "You can't use that right now.";
        Set<String> tags = p.getTags();
        if (tags.contains(cfg.deniedTag)) return "You are not allowed to use Ultimate Finisher.";
        if ("TAG_REQUIRED".equalsIgnoreCase(cfg.permissionMode) && !tags.contains(cfg.requiredTag))
            return "You don't have permission to use Ultimate Finisher.";
        return null;
    }

    /** @return null if the target is valid, otherwise a short reason. */
    public static String validate(ServerPlayer a, ServerPlayer t) {
        FinisherConfig cfg = FinisherConfig.get();
        if (t == null) return "No valid target.";
        if (t.isRemoved() || !t.isAlive() || t.level() != a.level()) return "Invalid target.";
        if (t.isSpectator() || t.isCreative()) return "That target is protected.";
        if (a.distanceTo(t) > cfg.targetRange + 2.0) return "Target out of range.";
        if (!hasLineOfSight(a, t)) return "No line of sight.";
        if (cfg.teamProtection && a.isAlliedTo(t)) return "Team protection: can't target a teammate.";
        var server = a.level().getServer();
        if (cfg.respectPvpSetting && server != null && !server.isPvpAllowed()) return "PvP is disabled.";
        return null;
    }
}
