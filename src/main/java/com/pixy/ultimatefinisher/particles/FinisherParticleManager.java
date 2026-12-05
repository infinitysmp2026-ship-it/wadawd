package com.pixy.ultimatefinisher.particles;

import com.pixy.ultimatefinisher.config.FinisherConfig;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Server-side emitters using vanilla particle packets (no custom packets, client culls by distance). */
public final class FinisherParticleManager {
    private static final DustParticleOptions PURPLE = new DustParticleOptions(0x7A1FD6, 1.2f);
    private static final DustParticleOptions DARK = new DustParticleOptions(0x1A0033, 1.5f);
    private static final DustParticleOptions EYE = new DustParticleOptions(0xE040FF, 0.7f);
    private static final DustColorTransitionOptions FADE = new DustColorTransitionOptions(0xB04CFF, 0x12001F, 1.3f);

    private FinisherParticleManager() {}

    private static void emit(ServerLevel l, ParticleOptions p, double x, double y, double z, int count, double spread, double speed) {
        int c = Math.round(count * FinisherConfig.get().particleIntensity);
        if (c > 0) l.sendParticles(p, x, y, z, c, spread, spread, spread, speed);
    }

    public static void aura(ServerLevel l, Entity e) {
        emit(l, PURPLE, e.getX(), e.getY() + 0.9, e.getZ(), 6, 0.45, 0.02);
        emit(l, DARK, e.getX(), e.getY() + 0.9, e.getZ(), 4, 0.5, 0.01);
        emit(l, ParticleTypes.REVERSE_PORTAL, e.getX(), e.getY() + 0.2, e.getZ(), 2, 0.35, 0.05);
        // glowing eyes (particle approximation)
        Vec3 look = e.getViewVector(1f);
        Vec3 right = new Vec3(-look.z, 0, look.x).normalize().scale(0.12);
        Vec3 eye = e.getEyePosition().add(look.scale(0.25));
        emit(l, EYE, eye.x + right.x, eye.y, eye.z + right.z, 1, 0, 0);
        emit(l, EYE, eye.x - right.x, eye.y, eye.z - right.z, 1, 0, 0);
    }

    public static void handEnergy(ServerLevel l, Entity e) {
        Vec3 look = e.getViewVector(1f);
        Vec3 right = new Vec3(-look.z, 0, look.x).normalize();
        Vec3 hand = e.position().add(0, 1.0, 0).add(right.scale(0.4)).add(look.scale(0.5));
        emit(l, FADE, hand.x, hand.y, hand.z, 5, 0.12, 0.02);
        emit(l, ParticleTypes.ELECTRIC_SPARK, hand.x, hand.y, hand.z, 3, 0.15, 0.2);
    }

    public static void teleport(ServerLevel l, Vec3 p) {
        emit(l, ParticleTypes.REVERSE_PORTAL, p.x, p.y + 1, p.z, 40, 0.4, 0.3);
        emit(l, PURPLE, p.x, p.y + 1, p.z, 25, 0.4, 0.05);
        emit(l, ParticleTypes.ELECTRIC_SPARK, p.x, p.y + 1, p.z, 12, 0.4, 0.4);
    }

    /** Dust silhouette left at the departure point. Not a model ghost. */
    public static void afterimage(ServerLevel l, Vec3 p) {
        double[][] pts = {{0, 1.75}, {-.12, 1.6}, {.12, 1.6}, {0, 1.45}, {-.22, 1.2}, {.22, 1.2}, {0, 1.2}, {-.3, .95},
                {.3, .95}, {0, .9}, {-.1, .6}, {.1, .6}, {-.1, .3}, {.1, .3}, {-.1, .05}, {.1, .05}};
        for (double[] o : pts) emit(l, DARK, p.x + o[0], p.y + o[1], p.z, 1, 0, 0);
    }

    public static void lightning(ServerLevel l, Vec3 a, Vec3 b) {
        int seg = 8;
        for (int i = 0; i <= seg; i++) {
            double t = i / (double) seg;
            double jx = (l.random.nextDouble() - .5) * .5, jy = (l.random.nextDouble() - .5) * .5, jz = (l.random.nextDouble() - .5) * .5;
            Vec3 p = a.lerp(b, t).add(jx, jy, jz);
            emit(l, ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 2, 0.03, 0.05);
            emit(l, PURPLE, p.x, p.y, p.z, 1, 0.02, 0);
        }
    }

    public static void impactBurst(ServerLevel l, Vec3 p) {
        emit(l, PURPLE, p.x, p.y + 1, p.z, 60, 0.6, 0.15);
        emit(l, ParticleTypes.PORTAL, p.x, p.y + 1, p.z, 40, 0.5, 1.0);
        emit(l, ParticleTypes.ELECTRIC_SPARK, p.x, p.y + 1, p.z, 30, 0.5, 0.4);
        emit(l, ParticleTypes.SCULK_SOUL, p.x, p.y + 0.1, p.z, 12, 0.5, 0.05);
        if (FinisherConfig.get().particleIntensity > 0) l.sendParticles(ParticleTypes.SONIC_BOOM, p.x, p.y + 1, p.z, 1, 0, 0, 0, 0);
    }

    public static void shockwaveRing(ServerLevel l, Vec3 c, double radius) {
        int n = Math.round((float) (24 + radius * 8) * FinisherConfig.get().particleIntensity);
        for (int i = 0; i < n; i++) {
            double a = i * (Math.PI * 2 / Math.max(1, n));
            l.sendParticles(PURPLE, c.x + Math.cos(a) * radius, c.y + 0.1, c.z + Math.sin(a) * radius, 1, 0, 0.05, 0, 0.02);
        }
    }

    public static void trail(ServerLevel l, Vec3 p) {
        emit(l, PURPLE, p.x, p.y + 0.9, p.z, 3, 0.25, 0.01);
        emit(l, ParticleTypes.WITCH, p.x, p.y + 0.9, p.z, 2, 0.3, 0.02);
    }
}
