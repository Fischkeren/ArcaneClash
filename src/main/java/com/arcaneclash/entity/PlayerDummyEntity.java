package com.arcaneclash.entity;

import com.arcaneclash.ArcaneClash;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.core.Registry;

/**
 * A stationary player-shaped training dummy. It has no AI, keeps a custom
 * name and can be damaged by spells so spell behaviour can be tested without
 * a second client.
 */
public class PlayerDummyEntity extends Mob {
    public static final EntityType<PlayerDummyEntity> TYPE = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            ArcaneClash.id("player_dummy"),
            EntityType.Builder.of(PlayerDummyEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)
                    .build(ArcaneClash.id("player_dummy").toString())
    );

    private static boolean initialized;

    public PlayerDummyEntity(EntityType<? extends PlayerDummyEntity> type, Level level) {
        super(type, level);
        setNoAi(true);
        setPersistenceRequired();
        setCustomNameVisible(true);
        xpReward = 0;
        setHealth(getMaxHealth());
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        FabricDefaultAttributeRegistry.register(TYPE, createAttributes());
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 100.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ATTACK_DAMAGE, 0.0);
    }

    @Override
    public EntityType<?> getType() {
        return TYPE;
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        discard();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean isPersistenceRequired() {
        return true;
    }
}
