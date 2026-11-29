package com.arcaneclash.entity;

import com.arcaneclash.ArcaneClash;
import com.arcaneclash.game.GamePhase;
import com.arcaneclash.game.MatchManager;
import com.arcaneclash.game.PlayerProfile;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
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
import net.minecraft.sounds.SoundEvents;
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

    private static final double HUNT_RANGE = 16.0;
    private static final double MARKED_HUNT_RANGE = 24.0;
    private static final double LEASH_RANGE = 28.0;
    private static final int BITE_COOLDOWN_TICKS = 20;
    private static final int REPATH_INTERVAL_TICKS = 10;

    private static boolean initialized;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private LivingEntity target;
    private int attackCooldown;
    private int repathCooldown;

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
        nagini.playSound(SoundEvents.EVOKER_CAST_SPELL, 0.6F, 0.6F);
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

        if (MatchManager.INSTANCE.phase() != GamePhase.RUNNING) {
            follow(owner);
            return;
        }

        if (target != null && (!target.isAlive() || target.isRemoved()
                || target.level() != level() || distanceToSqr(target) > 40.0 * 40.0)) {
            target = null;
        }
        if (target == null && repathCooldown <= 0) {
            target = findTarget(owner);
        }
        if (target != null) {
            hunt(target);
        } else {
            follow(owner);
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
        if (distanceToSqr(owner) > LEASH_RANGE * LEASH_RANGE) {
            teleportTo(owner.getX(), owner.getY(), owner.getZ());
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

    private void follow(ServerPlayer owner) {
        double distanceSqr = distanceToSqr(owner);
        if (distanceSqr > 4.0 * 4.0) {
            getLookControl().setLookAt(owner, 20.0F, 20.0F);
            if (repathCooldown <= 0) {
                repathCooldown = REPATH_INTERVAL_TICKS;
                getNavigation().moveTo(owner, 1.2);
            }
        } else {
            getNavigation().stop();
        }
    }

    private void bite(LivingEntity prey) {
        if (attackCooldown > 0) {
            return;
        }
        attackCooldown = BITE_COOLDOWN_TICKS;

        boolean marked = isMarked(prey);
        float damage = marked ? 4.5F : 3.0F;
        prey.hurt(damageSources().mobAttack(this), damage);
        prey.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0));
        if (!marked) {
            // A short glow lets Voldemort track whoever the snake is biting.
            prey.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0));
        }
        playSound(SoundEvents.SILVERFISH_AMBIENT, 0.7F, 0.8F);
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

    private LivingEntity findTarget(ServerPlayer owner) {
        PlayerProfile own = MatchManager.INSTANCE.profile(owner);
        MinecraftServer server = owner.getServer();
        if (own == null || own.team == null || server == null) {
            return null;
        }
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (PlayerProfile candidate : MatchManager.INSTANCE.participants()) {
            if (!candidate.alive || candidate.team == null || candidate.team == own.team) {
                continue;
            }
            ServerPlayer player = server.getPlayerList().getPlayer(candidate.uuid);
            if (player == null || player.level() != level() || player.isSpectator()) {
                continue;
            }
            boolean marked = isMarked(player);
            double limit = marked ? MARKED_HUNT_RANGE : HUNT_RANGE;
            double distanceSqr = distanceToSqr(player);
            if (distanceSqr > limit * limit) {
                continue;
            }
            double score = marked ? distanceSqr * 0.25 : distanceSqr;
            if (score < bestScore) {
                bestScore = score;
                best = player;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------
    // Damage / lifecycle
    // ------------------------------------------------------------------

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) {
            MatchManager.INSTANCE.onNaginiKilled(this);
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
