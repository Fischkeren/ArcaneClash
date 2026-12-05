package com.arcaneclash.entity;

import com.arcaneclash.ArcaneClash;
import com.arcaneclash.game.GamePhase;
import com.arcaneclash.game.MatchManager;
import com.arcaneclash.game.PlayerProfile;
import com.arcaneclash.sound.ModSounds;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Nagini, Voldemort's serpent familiar.
 *
 * <p>This is a match mechanic rather than an equippable spell: the
 * {@code voldemort_presence} passive summons one at the start of every round.
 * It follows its owner, hunts the nearest enemy player, bites on a one second
 * cooldown and can only be damaged by enemy participants. The AI is written by
 * hand in {@link #tick()} instead of with vanilla goals so the team rules of
 * this mod stay authoritative.</p>
 */
public class NaginiEntity extends Mob implements GeoEntity {
    public static final EntityType<NaginiEntity> TYPE = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            ArcaneClash.id("nagini"),
            EntityType.Builder.of(NaginiEntity::new, MobCategory.CREATURE)
                    .sized(0.8F, 0.45F)
                    .clientTrackingRange(10)
                    .build(ArcaneClash.id("nagini").toString())
    );

    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER =
            SynchedEntityData.defineId(NaginiEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    private static final EntityTypeTest<Entity, NaginiEntity> NAGINI_TEST =
            EntityTypeTest.forClass(NaginiEntity.class);

    private static final RawAnimation SLITHER =
            RawAnimation.begin().thenLoop("slither");

    /** Enemies inside this radius around the owner are valid targets. */
    private static final double OWNER_AGGRO_RANGE = 16.0;
    /** At or beyond this distance from the owner the familiar disengages. */
    private static final double OWNER_RECALL_RANGE = 24.0;
    /** Idle hover radius around the owner. */
    private static final double IDLE_RADIUS = 4.0;
    /** Distance at which an idle anchor counts as reached. */
    private static final double IDLE_REACHED = 1.6;
    /** Last-resort teleport so a stuck familiar never gets lost forever. */
    private static final double EMERGENCY_TELEPORT_RANGE = 48.0;
    private static final int IDLE_ANCHOR_REFRESH_TICKS = 80;
    private static final int BITE_COOLDOWN_TICKS = 20;
    private static final int REPATH_INTERVAL_TICKS = 10;
    /** How long the owner keeps the resistance rider while the familiar lives. */
    private static final int RESISTANCE_DURATION_TICKS = 24_000;

    private static boolean initialized;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private LivingEntity target;
    private Vec3 idleAnchor;
    private int idleAnchorTicks;
    private int attackCooldown;
    private int repathCooldown;
    private int scanCooldown;
    /** Grace period after a forced recall before the familiar may re-engage. */
    private int recallCooldown;

    public NaginiEntity(EntityType<? extends NaginiEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        xpReward = 0;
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
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    // ------------------------------------------------------------------
    // Summoning / cleanup
    // ------------------------------------------------------------------

    /** Summons a fresh snake next to {@code owner}, replacing any older one. */
    public static NaginiEntity summonFor(ServerPlayer owner) {
        if (owner == null || !(owner.level() instanceof ServerLevel level)) {
            return null;
        }
        despawnFor(owner);
        double yaw = Math.toRadians(owner.getYRot());
        Vec3 offset = new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw)).scale(1.4);
        Vec3 spawn = owner.position().add(offset);

        NaginiEntity nagini = new NaginiEntity(TYPE, level);
        nagini.setOwner(owner);
        nagini.moveTo(spawn.x, spawn.y, spawn.z, owner.getYRot(), 0.0F);
        nagini.setYHeadRot(owner.getYRot());
        level.addFreshEntity(nagini);
        level.sendParticles(ParticleTypes.WITCH, spawn.x, spawn.y + 0.3, spawn.z,
                24, 0.4, 0.3, 0.4, 0.02);
        nagini.playSound(ModSounds.NAGINI_SUMMON, 1.0F, 1.0F);
        // Resistance rider: it only lasts as long as the familiar is alive.
        owner.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,
                RESISTANCE_DURATION_TICKS, 0, false, false, true));
        return nagini;
    }

    /** Removes every snake belonging to {@code owner}. */
    public static void despawnFor(ServerPlayer owner) {
        if (owner == null || !(owner.level() instanceof ServerLevel level)) {
            return;
        }
        AABB area = owner.getBoundingBox().inflate(96.0);
        for (NaginiEntity nagini : level.getEntities(NAGINI_TEST, area, snake -> snake.isOwnedBy(owner))) {
            nagini.discard();
        }
        // Losing the familiar also drops the resistance rider.
        owner.removeEffect(MobEffects.DAMAGE_RESISTANCE);
    }

    /** Removes every snake in every level (match reset / server stop). */
    public static void despawnAll(MinecraftServer server) {
        if (server == null) {
            return;
        }
        for (ServerLevel level : server.getAllLevels()) {
            AABB area = new AABB(-3.0E7, level.getMinBuildHeight(), -3.0E7,
                    3.0E7, level.getMaxBuildHeight(), 3.0E7);
            List<NaginiEntity> snakes = level.getEntities(NAGINI_TEST, area, snake -> true);
            for (NaginiEntity nagini : snakes) {
                nagini.discard();
            }
        }
    }

    // ------------------------------------------------------------------
    // Owner data
    // ------------------------------------------------------------------

    public Optional<UUID> getOwnerUUID() {
        return entityData.get(DATA_OWNER);
    }

    public void setOwner(ServerPlayer owner) {
        entityData.set(DATA_OWNER, Optional.of(owner.getUUID()));
    }

    public ServerPlayer owner() {
        Optional<UUID> id = getOwnerUUID();
        if (id.isEmpty() || getServer() == null) {
            return null;
        }
        return getServer().getPlayerList().getPlayer(id.get());
    }

    public boolean isOwnedBy(Entity entity) {
        return entity instanceof ServerPlayer player
                && getOwnerUUID().map(uuid -> uuid.equals(player.getUUID())).orElse(false);
    }

    /** True when {@code attacker} is a match participant on the opposing team. */
    public boolean isHostileTo(ServerPlayer attacker) {
        ServerPlayer owner = owner();
        if (owner == null || attacker == null || attacker == owner) {
            return false;
        }
        PlayerProfile own = MatchManager.INSTANCE.profile(owner);
        PlayerProfile theirs = MatchManager.INSTANCE.profile(attacker);
        return own != null && theirs != null
                && own.team != null && theirs.team != null
                && own.team != theirs.team;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_OWNER, Optional.empty());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        getOwnerUUID().ifPresent(uuid -> tag.putUUID("Owner", uuid));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) {
            entityData.set(DATA_OWNER, Optional.of(tag.getUUID("Owner")));
        }
    }

    // ------------------------------------------------------------------
    // Behaviour
    // ------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || isDeadOrDying()) {
            return;
        }
        ServerPlayer owner = owner();
        if (owner == null || owner.isRemoved() || !owner.isAlive()) {
            discard();
            return;
        }
        if (tickCount % 20 == 0) {
            maintainLeash(owner);
        }
        if (attackCooldown > 0) {
            attackCooldown--;
        }
        if (repathCooldown > 0) {
            repathCooldown--;
        }
        if (scanCooldown > 0) {
            scanCooldown--;
        }
        if (recallCooldown > 0) {
            recallCooldown--;
        }

        if (MatchManager.INSTANCE.phase() != GamePhase.RUNNING) {
            idle(owner);
            return;
        }
        if (owner.isShiftKeyDown()) {
            // Sneaking recalls the familiar: it drops any target and hovers
            // inside the owner's ring until the owner stands up again.
            target = null;
            idle(owner);
            return;
        }

        if (target != null && (!target.isAlive() || target.isRemoved()
                || target.level() != level() || distanceToSqr(target) > 40.0 * 40.0)) {
            target = null;
        }
        // Forced recall: once the familiar is 24 blocks away from its owner it
        // gives up the chase and returns to the idle ring around the owner.
        if (target != null
                && distanceToSqr(owner) >= OWNER_RECALL_RANGE * OWNER_RECALL_RANGE) {
            target = null;
            idleAnchor = null;
            recallCooldown = 40;
        }
        if (target == null && recallCooldown <= 0 && scanCooldown <= 0
                && distanceToSqr(owner) < OWNER_RECALL_RANGE * OWNER_RECALL_RANGE) {
            scanCooldown = REPATH_INTERVAL_TICKS;
            target = findTarget(owner);
            if (target != null) {
                // Leaving idle: the next idle anchor will be picked fresh.
                idleAnchor = null;
            }
        }
        if (target != null) {
            hunt(target);
        } else {
            idle(owner);
        }
    }

    private void maintainLeash(ServerPlayer owner) {
        PlayerProfile profile = MatchManager.INSTANCE.profile(owner);
        if (profile != null && !profile.alive) {
            discard();
            return;
        }
        if (owner.level() != level()) {
            discard();
            return;
        }
        if (distanceToSqr(owner) > EMERGENCY_TELEPORT_RANGE * EMERGENCY_TELEPORT_RANGE) {
            teleportTo(owner.getX(), owner.getY(), owner.getZ());
            idleAnchor = null;
        }
    }

    private void hunt(LivingEntity prey) {
        getLookControl().setLookAt(prey, 30.0F, 30.0F);
        double distanceSqr = distanceToSqr(prey);
        if (distanceSqr > 2.4 * 2.4) {
            if (repathCooldown <= 0) {
                repathCooldown = REPATH_INTERVAL_TICKS;
                getNavigation().moveTo(prey, 1.35);
            }
            return;
        }
        getNavigation().stop();
        bite(prey);
    }

    /**
     * Idle behaviour: stay inside a 4 block ring around the owner by drifting
     * between random points, refreshing the point periodically or whenever the
     * owner walks away from it.
     */
    private void idle(ServerPlayer owner) {
        idleAnchorTicks++;
        if (idleAnchor == null
                || idleAnchorTicks > IDLE_ANCHOR_REFRESH_TICKS
                || idleAnchor.distanceToSqr(owner.position())
                > (IDLE_RADIUS + 0.5) * (IDLE_RADIUS + 0.5)) {
            idleAnchor = pickIdleAnchor(owner);
            idleAnchorTicks = 0;
        }
        if (distanceToSqr(idleAnchor) > IDLE_REACHED * IDLE_REACHED) {
            getLookControl().setLookAt(idleAnchor.x, idleAnchor.y + 0.3, idleAnchor.z,
                    20.0F, 20.0F);
            if (repathCooldown <= 0) {
                repathCooldown = REPATH_INTERVAL_TICKS;
                getNavigation().moveTo(idleAnchor.x, idleAnchor.y, idleAnchor.z, 1.15);
            }
        } else {
            getNavigation().stop();
        }
    }

    /** A random standable spot 1-4 blocks away from the owner. */
    private Vec3 pickIdleAnchor(ServerPlayer owner) {
        for (int attempt = 0; attempt < 8; attempt++) {
            double angle = getRandom().nextDouble() * Math.PI * 2.0;
            double radius = 1.0 + getRandom().nextDouble() * (IDLE_RADIUS - 1.0);
            double x = owner.getX() + Math.cos(angle) * radius;
            double z = owner.getZ() + Math.sin(angle) * radius;
            double y = owner.getY();
            BlockPos feet = BlockPos.containing(x, y, z);
            if (level().isEmptyBlock(feet) && level().isEmptyBlock(feet.above())
                    && !level().isEmptyBlock(feet.below())) {
                return new Vec3(x, y, z);
            }
        }
        return owner.position();
    }

    private void bite(LivingEntity prey) {
        if (attackCooldown > 0) {
            return;
        }
        attackCooldown = BITE_COOLDOWN_TICKS;

        boolean marked = isMarked(prey);
        float damage = marked ? 4.5F : 3.0F;
        if (!prey.hurt(damageSources().mobAttack(this), damage)) {
            // Blocked by a shield: the bite must not apply poison/glow either.
            return;
        }
        prey.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0));
        if (!marked) {
            // A short glow lets Voldemort track whoever the snake is biting.
            prey.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0));
        }
        playSound(ModSounds.NAGINI_BITE, 0.9F, 1.0F);
        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.CRIT,
                    prey.getX(), prey.getY() + prey.getBbHeight() * 0.5, prey.getZ(),
                    12, 0.3, 0.3, 0.3, 0.08);
        }
    }

    /** A dark mark glow lasts long; the snake's own 3 second glow does not count. */
    private static boolean isMarked(LivingEntity entity) {
        MobEffectInstance glowing = entity.getEffect(MobEffects.GLOWING);
        return glowing != null && glowing.getDuration() > 100;
    }

    /**
     * Picks an enemy standing inside the owner's 16 block aggro radius. Dark
     * marked targets win over unmarked ones; ties break by distance to the
     * owner.
     */
    private LivingEntity findTarget(ServerPlayer owner) {
        PlayerProfile own = MatchManager.INSTANCE.profile(owner);
        MinecraftServer server = owner.getServer();
        if (own == null || own.team == null || server == null) {
            return null;
        }
        double rangeSqr = OWNER_AGGRO_RANGE * OWNER_AGGRO_RANGE;
        LivingEntity nearest = null;
        LivingEntity nearestMarked = null;
        double nearestSqr = Double.MAX_VALUE;
        double nearestMarkedSqr = Double.MAX_VALUE;
        for (PlayerProfile candidate : MatchManager.INSTANCE.participants()) {
            if (!candidate.alive || candidate.team == null || candidate.team == own.team) {
                continue;
            }
            ServerPlayer player = server.getPlayerList().getPlayer(candidate.uuid);
            if (player == null || player.level() != level() || player.isSpectator()) {
                continue;
            }
            double distanceSqr = player.distanceToSqr(owner);
            if (distanceSqr > rangeSqr) {
                continue;
            }
            if (isMarked(player)) {
                if (distanceSqr < nearestMarkedSqr) {
                    nearestMarkedSqr = distanceSqr;
                    nearestMarked = player;
                }
            } else if (distanceSqr < nearestSqr) {
                nearestSqr = distanceSqr;
                nearest = player;
            }
        }
        return nearestMarked != null ? nearestMarked : nearest;
    }

    // ------------------------------------------------------------------
    // Damage / lifecycle
    // ------------------------------------------------------------------

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) {
            playSound(ModSounds.NAGINI_DEATH, 1.0F, 1.0F);
            MatchManager.INSTANCE.onNaginiKilled(this,
                    source.getEntity() instanceof ServerPlayer killer ? killer : null);
        }
    }

    @Override
    public void checkDespawn() {
        // Managed by the match: never despawn on distance or difficulty.
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean isPersistenceRequired() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    // ------------------------------------------------------------------
    // GeckoLib
    // ------------------------------------------------------------------

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "slither", 4, state -> {
            double speed = getDeltaMovement().horizontalDistanceSqr() > 0.0025 ? 1.0 : 0.55;
            state.getController().setAnimationSpeed(speed);
            return state.setAndContinue(SLITHER);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
