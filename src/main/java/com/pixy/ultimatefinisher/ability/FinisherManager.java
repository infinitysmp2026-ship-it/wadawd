package com.pixy.ultimatefinisher.ability;

import com.pixy.ultimatefinisher.animation.FinisherTimeline;
import com.pixy.ultimatefinisher.config.FinisherConfig;
import com.pixy.ultimatefinisher.damage.FinisherDamageHandler;
import com.pixy.ultimatefinisher.entities.FinisherRemainsEntity;
import com.pixy.ultimatefinisher.knockback.CinematicKnockbackManager;
import com.pixy.ultimatefinisher.networking.FinisherNetworking;
import com.pixy.ultimatefinisher.networking.FinisherNetworking.StatePayload;
import com.pixy.ultimatefinisher.particles.FinisherParticleManager;
import com.pixy.ultimatefinisher.sound.FinisherSoundManager;
import com.pixy.ultimatefinisher.targeting.TargetLockManager;
import com.pixy.ultimatefinisher.teleport.TeleportManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Server-authoritative state machine. One session per attacker; all damage/teleport/knockback happens here. */
public final class FinisherManager {
    private static final int PACKET_GUARD_TICKS = 4;
    private static final double MAX_IMPACT_DISTANCE = 8.0;

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final Map<UUID, Integer> LAST_REQUEST = new HashMap<>();

    private static final class Session {
        final ServerPlayer attacker, target;
        final FinisherTimeline tl;
        int tick;
        boolean impacted, dead;
        Vec3 afterimagePos, impactPos;
        int afterimageLeft, shockTicks, trailTicks;
        Session(ServerPlayer a, ServerPlayer t, FinisherTimeline tl) { this.attacker = a; this.target = t; this.tl = tl; }
    }

    private FinisherManager() {}

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(FinisherManager::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayer p = handler.getPlayer();
            LAST_REQUEST.remove(p.getUUID());
            for (Session s : SESSIONS.values()) {
                if (s.attacker == p || s.target == p) cancel(s, null);
            }
            SESSIONS.values().removeIf(s -> s.dead);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> { SESSIONS.clear(); LAST_REQUEST.clear(); });
    }

    private static ServerLevel sl(Entity e) { return (ServerLevel) e.level(); }

    private static void fail(ServerPlayer p, String msg) { p.sendSystemMessage(Component.literal(msg), true); }

    public static void request(ServerPlayer attacker) {
        FinisherConfig cfg = FinisherConfig.get();
        MinecraftServer server = attacker.level().getServer();
        if (server == null) return;
        int now = server.getTickCount();
        Integer last = LAST_REQUEST.get(attacker.getUUID());
        if (last != null && now - last < Math.max(PACKET_GUARD_TICKS, cfg.cooldownTicks)) return; // packet-spam guard
        LAST_REQUEST.put(attacker.getUUID(), now);
        if (SESSIONS.containsKey(attacker.getUUID())) return;

        String err = TargetLockManager.canUse(attacker);
        if (err != null) { fail(attacker, err); return; }

        // Server does its own raycast; the client never tells us who the target is.
        Player found = TargetLockManager.findTarget(attacker, cfg.targetRange);
        ServerPlayer target = found instanceof ServerPlayer sp ? sp : null;
        err = TargetLockManager.validate(attacker, target);
        if (err != null) { fail(attacker, err); return; }

        if (cfg.teleportEnabled) {
            if (TeleportManager.findSafeSpot(attacker, target) == null) { fail(attacker, "No safe space next to the target."); return; }
        } else if (attacker.distanceTo(target) > 4.0) {
            fail(attacker, "Target too far (teleport disabled).");
            return;
        }

        Session s = new Session(attacker, target, new FinisherTimeline(cfg.animationTicks));
        SESSIONS.put(attacker.getUUID(), s);
        ServerLevel level = sl(attacker);
        FinisherSoundManager.play(level, attacker.position(), FinisherSoundManager.ABILITY_ACTIVATE, 1f);
        FinisherNetworking.broadcast(level, attacker,
                new StatePayload(FinisherNetworking.START, attacker.getId(), target.getId(), s.tl.total, false));
    }

    private static void tick(MinecraftServer server) {
        if (SESSIONS.isEmpty()) return;
        Iterator<Session> it = SESSIONS.values().iterator();
        while (it.hasNext()) {
            Session s = it.next();
            if (s.dead || !step(s)) it.remove();
        }
    }

    /** @return false when the session is finished or cancelled. */
    private static boolean step(Session s) {
        if (s.attacker.isRemoved() || !s.attacker.isAlive()) { cancel(s, null); return false; }
        if (!s.impacted && (s.target.isRemoved() || !s.target.isAlive() || sl(s.target) != sl(s.attacker))) {
            cancel(s, "Target lost."); return false;
        }
        ServerLevel level = sl(s.attacker);
        s.tick++;

        if (s.tick % 2 == 0 && !s.impacted) FinisherParticleManager.aura(level, s.attacker);
        if (s.tick == s.tl.teleportTick && !doTeleport(s, level)) return false;
        if (s.afterimageLeft > 0 && s.tick % 2 == 0) { FinisherParticleManager.afterimage(level, s.afterimagePos); s.afterimageLeft--; }
        if (s.tick >= s.tl.arrivalEnd && s.tick < s.tl.impactTick) {
            FinisherParticleManager.handEnergy(level, s.attacker);
            if (s.tick % 3 == 0) FinisherParticleManager.lightning(level, s.attacker.position().add(0, 1, 0), s.target.position().add(0, 1, 0));
        }
        if (s.tick == s.tl.impactTick && !doImpact(s, level)) return false;
        if (s.shockTicks > 0) { FinisherParticleManager.shockwaveRing(level, s.impactPos, 1.0 + (8 - s.shockTicks) * 0.7); s.shockTicks--; }
        if (s.trailTicks > 0 && s.target.isAlive() && !s.target.isRemoved()) { FinisherParticleManager.trail(level, s.target.position()); s.trailTicks--; }

        if (s.tick >= s.tl.total) {
            FinisherNetworking.broadcast(level, s.attacker, new StatePayload(FinisherNetworking.END, s.attacker.getId(), s.target.getId(), 0, false));
            return false;
        }
        return true;
    }

    private static boolean doTeleport(Session s, ServerLevel level) {
        if (!FinisherConfig.get().teleportEnabled) return true;
        TeleportManager.Spot spot = TeleportManager.findSafeSpot(s.attacker, s.target);
        if (spot == null) { cancel(s, "No safe position to teleport to."); return false; }
        Vec3 from = s.attacker.position();
        FinisherParticleManager.teleport(level, from);
        FinisherSoundManager.play(level, from, FinisherSoundManager.TELEPORT, 1f);
        s.afterimagePos = from;
        s.afterimageLeft = 12;
        s.attacker.connection.teleport(spot.pos().x, spot.pos().y, spot.pos().z, spot.yaw(), 0f);
        s.attacker.setDeltaMovement(Vec3.ZERO);
        s.attacker.fallDistance = 0;
        FinisherParticleManager.teleport(level, spot.pos());
        FinisherSoundManager.play(level, spot.pos(), FinisherSoundManager.TELEPORT, 1.2f);
        FinisherNetworking.broadcast(level, s.attacker,
                new StatePayload(FinisherNetworking.TELEPORT, s.attacker.getId(), s.target.getId(), 0, false));
        return true;
    }

    private static boolean doImpact(Session s, ServerLevel level) {
        if (s.impacted) return true; // exactly-once guard
        if (s.attacker.distanceTo(s.target) > MAX_IMPACT_DISTANCE) { cancel(s, "Target escaped."); return false; }
        s.impacted = true;
        if (!FinisherDamageHandler.apply(s.attacker, s.target)) { cancel(s, "Target can't be damaged."); return false; }

        s.impactPos = s.target.position();
        boolean lethal = !s.target.isAlive();
        FinisherParticleManager.impactBurst(level, s.impactPos);
        FinisherSoundManager.play(level, s.impactPos, FinisherSoundManager.FINISHER_IMPACT, 1f);
        FinisherSoundManager.play(level, s.impactPos, FinisherSoundManager.ENERGY_BURST, 1f);
        s.shockTicks = 8;
        if (lethal) {
            FinisherRemainsEntity.spawn(level, s.impactPos.x, s.impactPos.y, s.impactPos.z, s.attacker.getYRot());
        } else {
            CinematicKnockbackManager.apply(s.attacker, s.target);
            FinisherSoundManager.play(level, s.impactPos, FinisherSoundManager.CINEMATIC_KNOCKBACK, 1f);
            s.trailTicks = 20;
        }
        FinisherNetworking.broadcast(level, s.attacker,
                new StatePayload(FinisherNetworking.IMPACT, s.attacker.getId(), s.target.getId(), 0, lethal));
        return true;
    }

    private static void cancel(Session s, String reason) {
        if (s.dead) return;
        s.dead = true;
        if (reason != null && !s.attacker.isRemoved()) fail(s.attacker, reason);
        if (!s.attacker.isRemoved()) {
            FinisherNetworking.broadcast(sl(s.attacker), s.attacker,
                    new StatePayload(FinisherNetworking.CANCEL, s.attacker.getId(), s.target.getId(), 0, false));
        }
    }
}
