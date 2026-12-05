package com.pixy.ultimatefinisher.client.animation;

import com.pixy.ultimatefinisher.animation.FinisherTimeline;
import com.pixy.ultimatefinisher.animation.FinisherTimeline.Phase;
import com.pixy.ultimatefinisher.config.FinisherConfig;
import com.pixy.ultimatefinisher.networking.FinisherNetworking;
import com.pixy.ultimatefinisher.networking.FinisherNetworking.StatePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Client animation state. The server sends only START/TELEPORT/IMPACT/END/CANCEL;
 * the client advances its own tick counter and re-syncs it on TELEPORT/IMPACT so drift cannot accumulate.
 */
public final class FinisherAnimationController {
    private static final class Track {
        final boolean attacker;
        final FinisherTimeline tl;
        int age;
        int impactAge = -1;
        Track(boolean attacker, FinisherTimeline tl) { this.attacker = attacker; this.tl = tl; }
        int defeatTicks() { return Math.max(14, tl.total - tl.impactTick); }
    }

    private static final Map<Integer, Track> TRACKS = new HashMap<>();
    private static final FinisherPose SCRATCH = new FinisherPose();
    private static final DustParticleOptions RING = new DustParticleOptions(0x7B1FA2, 1.0f);
    private static int lockedTargetId = -1, lockIndicatorTicks;
    private static float shakeAmp, lastDx, lastDy;
    private static int shakeTicks;

    private FinisherAnimationController() {}

    public static void clear() { TRACKS.clear(); lockedTargetId = -1; shakeTicks = 0; lastDx = lastDy = 0; }

    public static void showLockIndicator(int targetId) { lockedTargetId = targetId; lockIndicatorTicks = 20; }

    public static void onPacket(StatePayload p) {
        Minecraft mc = Minecraft.getInstance();
        switch (p.action()) {
            case FinisherNetworking.START -> {
                FinisherTimeline tl = new FinisherTimeline(p.duration());
                TRACKS.put(p.attackerId(), new Track(true, tl));
                TRACKS.put(p.targetId(), new Track(false, tl));
                if (mc.player != null && mc.player.getId() == p.attackerId()) showLockIndicator(p.targetId());
            }
            case FinisherNetworking.TELEPORT -> {
                Track t = TRACKS.get(p.attackerId());
                if (t != null) t.age = t.tl.teleportTick;
            }
            case FinisherNetworking.IMPACT -> {
                Track a = TRACKS.get(p.attackerId());
                if (a != null) a.age = a.tl.impactTick;
                Track t = TRACKS.get(p.targetId());
                if (t != null) t.impactAge = 0;
                startShake(mc, p.targetId());
            }
            case FinisherNetworking.END, FinisherNetworking.CANCEL -> {
                TRACKS.remove(p.attackerId());
                TRACKS.remove(p.targetId());
                if (lockedTargetId == p.targetId()) lockedTargetId = -1;
            }
            default -> { }
        }
    }

    private static void startShake(Minecraft mc, int targetId) {
        if (mc.player == null || mc.level == null) return;
        Entity t = mc.level.getEntity(targetId);
        if (t == null) return;
        float falloff = Mth.clamp(1f - mc.player.distanceTo(t) / 24f, 0f, 1f);
        shakeAmp = FinisherConfig.get().cameraShake * falloff * 1.2f; // degrees
        shakeTicks = shakeAmp > 0 ? 12 : 0;
    }

    public static void tick(Minecraft mc) {
        for (Iterator<Track> it = TRACKS.values().iterator(); it.hasNext(); ) {
            Track t = it.next();
            t.age++;
            if (t.impactAge >= 0) t.impactAge++;
            boolean expired = t.attacker ? t.age > t.tl.total + 5
                    : (t.impactAge < 0 ? t.age > t.tl.total + 5 : t.impactAge > t.defeatTicks());
            if (expired) it.remove();
        }
        if (mc.player == null || mc.level == null) return;

        // camera shake: remove last tick's offset, add the new one (net zero when finished)
        mc.player.setXRot(mc.player.getXRot() - lastDx);
        mc.player.setYRot(mc.player.getYRot() - lastDy);
        lastDx = lastDy = 0;
        if (shakeTicks > 0) {
            float a = shakeAmp * shakeTicks / 12f;
            lastDx = (mc.level.random.nextFloat() - .5f) * 2f * a;
            lastDy = (mc.level.random.nextFloat() - .5f) * 2f * a;
            mc.player.setXRot(mc.player.getXRot() + lastDx);
            mc.player.setYRot(mc.player.getYRot() + lastDy);
            shakeTicks--;
        }

        // target indicator: purple ring + halo over the locked target
        if (lockIndicatorTicks > 0 || (lockedTargetId != -1 && TRACKS.containsKey(lockedTargetId))) {
            lockIndicatorTicks = Math.max(0, lockIndicatorTicks - 1);
            Entity target = mc.level.getEntity(lockedTargetId);
            if (target == null) { lockedTargetId = -1; }
            else if (mc.player.tickCount % 3 == 0 && FinisherConfig.get().particleIntensity > 0) {
                for (int i = 0; i < 12; i++) {
                    double ang = i * Math.PI / 6 + mc.player.tickCount * 0.2;
                    mc.level.addParticle(RING, target.getX() + Math.cos(ang) * 0.8, target.getY() + 0.05,
                            target.getZ() + Math.sin(ang) * 0.8, 0, 0, 0);
                    mc.level.addParticle(RING, target.getX() + Math.cos(ang) * 0.35, target.getY() + target.getBbHeight() + 0.35,
                            target.getZ() + Math.sin(ang) * 0.35, 0, 0, 0);
                }
            }
        }
    }

    /** @return a shared scratch pose (valid until the next call) or null if this entity has no active animation. */
    public static FinisherPose poseFor(int entityId, float partialTick) {
        Track t = TRACKS.get(entityId);
        if (t == null) return null;
        FinisherPose p = SCRATCH;
        if (t.attacker) {
            float time = t.age + partialTick;
            Phase ph = t.tl.phaseAt(time);
            if (ph == Phase.DONE) return null;
            p.blend(FinisherPose.FROM[ph.ordinal()], FinisherPose.TO[ph.ordinal()], t.tl.progress(time));
            p.weight = 1f;
            if (ph == Phase.FINAL) {
                float pr = t.tl.progress(time);
                if (pr > 0.7f) p.weight = 1f - (pr - 0.7f) / 0.3f;
            }
            return p;
        }
        if (t.impactAge < 0) return null;
        float time = t.impactAge + partialTick;
        p.blend(FinisherPose.NEUTRAL, FinisherPose.DEFEAT, Mth.clamp(time / 5f, 0f, 1f));
        float frac = time / t.defeatTicks();
        p.weight = frac > 0.6f ? Mth.clamp(1f - (frac - 0.6f) / 0.4f, 0f, 1f) : 1f;
        return p;
    }
}
