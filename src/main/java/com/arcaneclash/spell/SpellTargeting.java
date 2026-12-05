package com.arcaneclash.spell;

import com.arcaneclash.entity.NaginiEntity;
import com.arcaneclash.game.MatchManager;
import com.arcaneclash.game.PlayerProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

public final class SpellTargeting {
    private SpellTargeting() {
    }

    /**
     * Casts a ray from the caster's eyes and returns the closest living entity
     * in front of them, stopping at the first solid block.
     */
    public static LivingEntity raycastEntity(ServerPlayer caster, double range) {
        ServerLevel level = caster.serverLevel();
        Vec3 eye = caster.getEyePosition();
        Vec3 end = eye.add(caster.getViewVector(1.0F).scale(range));

        BlockHitResult blockHit = level.clip(new ClipContext(
                eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (blockHit != null && blockHit.getType() != HitResult.Type.MISS) {
            end = blockHit.getLocation();
        }

        AABB box = boundingBox(eye, end).inflate(1.0);
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, box,
                entity -> entity != caster && entity.isAlive() && !entity.isSpectator()
                        && !isFriendlySummon(caster, entity));

        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity candidate : candidates) {
            Optional<Vec3> hit = candidate.getBoundingBox().inflate(0.3).clip(eye, end);
            if (hit.isPresent()) {
                double distance = eye.distanceTo(hit.get());
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = candidate;
                }
            }
        }
        return best;
    }

    public static Vec3 centerOf(LivingEntity entity) {
        return entity.position().add(0.0, entity.getBbHeight() * 0.5, 0.0);
    }

    /**
     * Where a ray would stop if it hit nothing but blocks. Used to draw the
     * beam of a spell that missed.
     */
    public static Vec3 aimEnd(ServerPlayer caster, double range) {
        Vec3 eye = caster.getEyePosition();
        Vec3 end = eye.add(caster.getViewVector(1.0F).scale(range));
        BlockHitResult hit = caster.serverLevel().clip(new ClipContext(
                eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        return hit != null && hit.getType() != HitResult.Type.MISS ? hit.getLocation() : end;
    }

    /** Draws a sparkling beam line between two points, with an impact burst. */
    public static void spawnBeam(ServerLevel level, Vec3 from, Vec3 to,
                                 ParticleOptions particle, int points) {
        if (!SpellVfx.isEnabled()) {
            return;
        }
        Vec3 delta = to.subtract(from);
        int safePoints = Math.max(1, points);
        for (int i = 0; i <= safePoints; i++) {
            double progress = (double) i / safePoints;
            Vec3 point = from.add(delta.scale(progress));
            level.sendParticles(particle, point.x, point.y, point.z,
                    2, 0.03, 0.03, 0.03, 0.01);
            if (i % 3 == 0) {
                SpellEffects.beamSparkle(level, point);
            }
        }
        SpellEffects.beamImpact(level, to, particle);
    }

    /** True when both players are on the same match team. */
    public static boolean isAlly(ServerPlayer caster, LivingEntity target) {
        if (target == caster) {
            return true;
        }
        if (target instanceof NaginiEntity nagini) {
            return nagini.isOwnedBy(caster);
        }
        if (!(target instanceof ServerPlayer other)) {
            return false;
        }
        PlayerProfile own = MatchManager.INSTANCE.profile(caster);
        PlayerProfile theirs = MatchManager.INSTANCE.profile(other);
        return own != null && theirs != null && own.team != null && own.team == theirs.team;
    }

    /**
     * True when the entity is a summon owned by the caster. Friendly summons
     * must never block the caster's ray or be caught by their own area spells.
     */
    public static boolean isFriendlySummon(ServerPlayer caster, LivingEntity entity) {
        return entity instanceof NaginiEntity nagini && nagini.isOwnedBy(caster);
    }

    /**
     * Nearest living teammate inside {@code range}, or the caster when there is none.
     */
    public static ServerPlayer nearestAlly(ServerPlayer caster, double range) {
        PlayerProfile own = MatchManager.INSTANCE.profile(caster);
        if (own == null || own.team == null) {
            return caster;
        }
        MinecraftServer server = caster.getServer();
        if (server == null) {
            return caster;
        }

        ServerPlayer best = null;
        double bestDistance = range * range;
        for (PlayerProfile profile : MatchManager.INSTANCE.participants()) {
            if (profile.uuid.equals(caster.getUUID()) || !profile.alive || profile.team != own.team) {
                continue;
            }
            ServerPlayer ally = server.getPlayerList().getPlayer(profile.uuid);
            if (ally == null || ally.level() != caster.level()) {
                continue;
            }
            double distance = ally.position().distanceToSqr(caster.position());
            if (distance <= bestDistance) {
                bestDistance = distance;
                best = ally;
            }
        }
        return best == null ? caster : best;
    }

    /**
     * Teleports along {@code direction}, looking for the farthest two-block-high
     * air pocket with ground below. Returns false if no safe spot was found.
     */
    public static boolean safeTeleport(ServerPlayer player, Vec3 from, Vec3 direction, double maxDistance) {
        ServerLevel level = player.serverLevel();
        Vec3 normalized = direction.normalize();

        for (double distance = maxDistance; distance >= 1.0; distance -= 0.5) {
            Vec3 target = from.add(normalized.scale(distance));
            BlockPos feet = BlockPos.containing(target);
            if (level.getBlockState(feet).isAir()
                    && level.getBlockState(feet.above()).isAir()
                    && !level.getBlockState(feet.below()).isAir()) {
                player.teleportTo(target.x, target.y, target.z);
                level.sendParticles(ParticleTypes.PORTAL, target.x, target.y + 1.0, target.z,
                        24, 0.3, 0.6, 0.3, 0.05);
                return true;
            }
        }
        return false;
    }

    private static AABB boundingBox(Vec3 first, Vec3 second) {
        return new AABB(
                Math.min(first.x, second.x), Math.min(first.y, second.y), Math.min(first.z, second.z),
                Math.max(first.x, second.x), Math.max(first.y, second.y), Math.max(first.z, second.z)
        );
    }
}
