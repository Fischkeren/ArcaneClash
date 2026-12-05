package com.arcaneclash.entity.vfx;

import com.arcaneclash.ArcaneClash;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A short-lived, non-colliding entity that only exists to render a GeckoLib
 * spell model. Everything that matters visually is synced from the server so
 * every client sees the same ring / beam / domain / impact.
 *
 * <p>The entity is intentionally tiny and physics-free; its renderer disables
 * frustum culling and inflates the culling box so long beams and large domains
 * do not pop out of view.</p>
 */
public final class SpellVfxEntity extends Entity implements GeoEntity {
    public static final EntityType<SpellVfxEntity> TYPE = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            ArcaneClash.id("spell_vfx"),
            EntityType.Builder.<SpellVfxEntity>of(
                            (type, level) -> new SpellVfxEntity(type, level), MobCategory.MISC)
                    .sized(0.2F, 0.2F)
                    .clientTrackingRange(16)
                    .noSummon()
                    .noSave()
                    .build(ArcaneClash.id("spell_vfx").toString())
    );

    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(SpellVfxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFETIME =
            SynchedEntityData.defineId(SpellVfxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SCALE =
            SynchedEntityData.defineId(SpellVfxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_LENGTH =
            SynchedEntityData.defineId(SpellVfxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_COLOR =
            SynchedEntityData.defineId(SpellVfxEntity.class, EntityDataSerializers.INT);

    private static final boolean VFX_DEMO = Boolean.getBoolean("arcaneclash.vfxDemo");
    private static boolean initialized;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public SpellVfxEntity(EntityType<? extends SpellVfxEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        // Entity type is registered in the static initializer above.
        ArcaneClash.LOGGER.debug("Spell VFX entity registered");
    }

    private SpellVfxEntity(Level level) {
        this(TYPE, level);
    }

    public static SpellVfxEntity spawn(ServerLevel level,
                                       VfxVariant variant,
                                       Vec3 position,
                                       float yaw,
                                       float pitch,
                                       int lifetimeTicks,
                                       float scale,
                                       float length,
                                       int color) {
        if (!com.arcaneclash.spell.SpellVfx.isEnabled()) {
            return null;
        }
        SpellVfxEntity entity = new SpellVfxEntity(level);
        entity.moveTo(position.x, position.y, position.z, yaw, pitch);
        entity.setVariant(variant);
        entity.setLifetimeTicks(Math.max(2, lifetimeTicks));
        entity.setScale(Math.max(0.05F, scale));
        entity.setLength(Math.max(0.05F, length));
        entity.setColor(color);
        boolean added = level.addFreshEntity(entity);
        if (VFX_DEMO) {
            ArcaneClash.LOGGER.info("[VFX SERVER] spawn {} at {},{},{} added={} id={}",
                    variant, position.x, position.y, position.z, added, entity.getId());
        }
        return entity;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_VARIANT, VfxVariant.RING.id());
        builder.define(DATA_LIFETIME, 20);
        builder.define(DATA_SCALE, 1.0F);
        builder.define(DATA_LENGTH, 1.0F);
        builder.define(DATA_COLOR, 0xFFFFFFFF);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        // Transient visual entity: nothing to persist.
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        // Transient visual entity: nothing to persist.
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount >= getLifetimeTicks()) {
            discard();
        }
    }

    @Override
    public EntityType<?> getType() {
        return TYPE;
    }

    public VfxVariant getVariant() {
        return VfxVariant.byId(entityData.get(DATA_VARIANT));
    }

    public void setVariant(VfxVariant variant) {
        entityData.set(DATA_VARIANT, variant.id());
    }

    public int getLifetimeTicks() {
        return entityData.get(DATA_LIFETIME);
    }

    public void setLifetimeTicks(int ticks) {
        entityData.set(DATA_LIFETIME, ticks);
    }

    public float getScale() {
        return entityData.get(DATA_SCALE);
    }

    public void setScale(float scale) {
        entityData.set(DATA_SCALE, scale);
    }

    public float getLength() {
        return entityData.get(DATA_LENGTH);
    }

    public void setLength(float length) {
        entityData.set(DATA_LENGTH, length);
    }

    public int getColor() {
        return entityData.get(DATA_COLOR);
    }

    public void setColor(int color) {
        entityData.set(DATA_COLOR, color);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distanceSqr) {
        return distanceSqr < 256.0 * 256.0;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double radius = Math.max(getScale(), getLength()) + 0.75;
        return super.getBoundingBoxForCulling().inflate(radius);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // Motion is animated procedurally in SpellVfxModel#setCustomAnimations.
        controllers.add(new AnimationController<>(this, "vfx", 0, state -> PlayState.STOP));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public double getTick(Object object) {
        return tickCount;
    }
}
