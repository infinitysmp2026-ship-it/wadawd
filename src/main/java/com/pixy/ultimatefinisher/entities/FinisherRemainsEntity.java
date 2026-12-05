package com.pixy.ultimatefinisher.entities;

import com.pixy.ultimatefinisher.UltimateFinisher;
import com.pixy.ultimatefinisher.config.FinisherConfig;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Cosmetic, non-saved, self-expiring marker for a lethal finish. Never touches the player's skin/model. */
public class FinisherRemainsEntity extends Entity {
    public static EntityType<FinisherRemainsEntity> TYPE;
    private static final DustParticleOptions DUST = new DustParticleOptions(0x5B1A99, 1.0f);
    private int life;

    public FinisherRemainsEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static void register() {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, UltimateFinisher.id("remains"));
        TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
                EntityType.Builder.<FinisherRemainsEntity>of(FinisherRemainsEntity::new, MobCategory.MISC)
                        .sized(1.8f, 0.4f).clientTrackingRange(8).updateInterval(20).noSave().build(key));
    }

    public static void spawn(ServerLevel level, double x, double y, double z, float yaw) {
        FinisherRemainsEntity e = new FinisherRemainsEntity(TYPE, level);
        e.setPos(x, y, z);
        e.setYRot(yaw);
        level.addFreshEntity(e);
    }

    @Override
    public void tick() {
        super.tick();
        life++;
        if (!level().isClientSide()) {
            if (life >= FinisherConfig.get().remainsLifetimeTicks) discard();
        } else if (FinisherConfig.get().particleIntensity > 0) {
            double r = Math.toRadians(getYRot());
            double dx = -Math.sin(r), dz = Math.cos(r);
            for (int i = 0; i < 3; i++) {
                double t = (random.nextDouble() - 0.5) * 1.7;
                level().addParticle(DUST, getX() + dx * t, getY() + 0.15, getZ() + dz * t, 0, 0, 0);
            }
            if (life % 6 == 0) level().addParticle(ParticleTypes.SCULK_SOUL, getX(), getY() + 0.2, getZ(), 0, 0.04, 0);
        }
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean shouldBeSaved() { return false; }
}
