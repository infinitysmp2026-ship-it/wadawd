package com.pixy.ultimatefinisher.teleport;

import com.pixy.ultimatefinisher.config.FinisherConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

public final class TeleportManager {
    public record Spot(Vec3 pos, float yaw) {}

    private static final double[] DISTANCES = {1.6, 2.2, 2.8};
    private static final int[] ANGLES = {0, 35, -35, 70, -70, 110, -110, 180};
    private static final double[] DY = {0, 1, -1};
    private static final Set<Block> HAZARDS = Set.of(Blocks.FIRE, Blocks.SOUL_FIRE, Blocks.CACTUS, Blocks.MAGMA_BLOCK,
            Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE, Blocks.SWEET_BERRY_BUSH, Blocks.WITHER_ROSE, Blocks.POWDER_SNOW,
            Blocks.COBWEB, Blocks.LAVA, Blocks.WATER);

    private TeleportManager() {}

    /** Finds a safe standing spot in front of the target (falls back around it). Null if none. */
    public static Spot findSafeSpot(ServerPlayer attacker, ServerPlayer target) {
        ServerLevel level = (ServerLevel) target.level();
        double yawRad = Math.toRadians(target.getYRot());
        double fx = -Math.sin(yawRad), fz = Math.cos(yawRad);
        for (double dist : DISTANCES) {
            for (int angle : ANGLES) {
                double r = Math.toRadians(angle);
                double dx = fx * Math.cos(r) - fz * Math.sin(r);
                double dz = fx * Math.sin(r) + fz * Math.cos(r);
                for (double dy : DY) {
                    Vec3 p = new Vec3(target.getX() + dx * dist, target.getY() + dy, target.getZ() + dz * dist);
                    if (isSafe(level, attacker, p)) {
                        float yaw = (float) (Mth.atan2(target.getZ() - p.z, target.getX() - p.x) * 180.0 / Math.PI) - 90f;
                        return new Spot(p, yaw);
                    }
                }
            }
        }
        return null;
    }

    private static boolean isSafe(ServerLevel level, ServerPlayer entity, Vec3 p) {
        BlockPos feet = BlockPos.containing(p);
        if (!level.hasChunkAt(feet) || !level.getWorldBorder().isWithinBounds(feet)) return false;
        if (p.y <= level.getMinY() + 1) return false;
        AABB box = entity.getDimensions(entity.getPose()).makeBoundingBox(p);
        if (!level.noCollision(entity, box)) return false;
        if (!FinisherConfig.get().teleportSafetyChecks) return true;
        if (level.containsAnyLiquid(box)) return false;
        BlockPos below = BlockPos.containing(p.x, p.y - 0.05, p.z);
        BlockState ground = level.getBlockState(below);
        if (!ground.isFaceSturdy(level, below, Direction.UP)) return false;
        for (BlockPos check : new BlockPos[]{feet, feet.above(), below}) {
            if (HAZARDS.contains(level.getBlockState(check).getBlock())) return false;
        }
        return true;
    }
}
