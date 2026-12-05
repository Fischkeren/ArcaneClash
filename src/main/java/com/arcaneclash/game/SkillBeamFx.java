package com.arcaneclash.game;

import com.arcaneclash.spell.Domains;
import com.arcaneclash.spell.Spell;
import com.arcaneclash.spell.SpellTag;
import com.arcaneclash.spell.SpellTargeting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Short-lived direction ray for ranged skills.
 *
 * <p>Travels 10 blocks over 0.45 s, stops at the first entity or solid block,
 * and uses yellow for control skills and red for damage skills. Death Eater
 * black magic is green and instant.</p>
 */
public final class SkillBeamFx {
    private static final int DURATION_TICKS = 9;
    private static final double RANGE = 10.0;
    private static final Set<String> NON_RANGED = Set.of(
            "yuji_heavy_strike", "yuji_ultimate",
            "todo_boogie_woogie", "todo_ultimate",
            "hanami_barrier", "hanami_flower_field",
            "mahito_idle_transfiguration",
            "jacob_smoke", "jacob_lucky_charm", "jacob_ultimate",
            "arthur_tape", "arthur_wrench", "arthur_ultimate",
            "nobara_ultimate", "nanami_ultimate",
            "simple_domain", "reverse_cursed_technique",
            "cursed_energy_reinforcement",
            "episkey", "lumos", "nox", "apparition", "alohomora",
            "finite_incantatem", "disillusionment",
            "hermione_barrier"
    );

    private static final List<Beam> ACTIVE = new ArrayList<>();

    private SkillBeamFx() {
    }

    public static void spawn(ServerPlayer caster, PlayerProfile profile, Spell spell) {
        if (caster == null || spell == null || !isRanged(spell)) {
            return;
        }
        Faction faction = profile == null || profile.playerClass() == null
                ? null : profile.playerClass().faction();
        boolean deathEater = faction == Faction.DEATH_EATER;
        SpellTag tag = spell.tag();
        Vector3f rgb;
        if (deathEater) {
            rgb = new Vector3f(0.20F, 0.95F, 0.35F);
        } else if (tag == SpellTag.CONTROL) {
            rgb = new Vector3f(0.95F, 0.76F, 0.18F);
        } else if (tag == SpellTag.DAMAGE) {
            rgb = new Vector3f(0.95F, 0.10F, 0.10F);
        } else {
            return;
        }

        ServerLevel level = caster.serverLevel();
        Vec3 eye = caster.getEyePosition();
        Vec3 direction = caster.getViewVector(1.0F).normalize();
        Vec3 end = eye.add(direction.scale(RANGE));

        double limit = RANGE;
        BlockHitResult blockHit = level.clip(new ClipContext(
                eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (blockHit != null && blockHit.getType() != HitResult.Type.MISS) {
            limit = Math.min(limit, eye.distanceTo(blockHit.getLocation()));
        }

        LivingEntity hit = SpellTargeting.raycastEntity(caster, RANGE);
        if (hit != null) {
            limit = Math.min(limit, eye.distanceTo(SpellTargeting.centerOf(hit)));
        }
        limit = Math.max(0.2, limit);

        long now = level.getGameTime();
        int travelTicks = deathEater
                ? 0
                : Math.max(1, (int) Math.round(limit / RANGE * DURATION_TICKS));
        ACTIVE.add(new Beam(level, eye, direction, limit, travelTicks,
                now, now + DURATION_TICKS, rgb, hit != null));
    }

    public static void tick(MinecraftServer server) {
        if (server == null || ACTIVE.isEmpty()) {
            return;
        }
        long now = server.overworld().getGameTime();
        Iterator<Beam> iterator = ACTIVE.iterator();
        while (iterator.hasNext()) {
            Beam beam = iterator.next();
            if (now >= beam.endTick) {
                iterator.remove();
                continue;
            }
            beam.render(now);
        }
    }

    public static boolean isRanged(Spell spell) {
        if (spell == null || Domains.isDomain(spell.id())) {
            return false;
        }
        SpellTag tag = spell.tag();
        if (tag == SpellTag.UTILITY) {
            return false;
        }
        return !NON_RANGED.contains(spell.id().getPath());
    }

    private static final class Beam {
        private final ServerLevel level;
        private final Vec3 start;
        private final Vec3 direction;
        private final double limit;
        private final int travelTicks;
        private final long startTick;
        private final long endTick;
        private final DustParticleOptions dust;
        private final boolean impact;
        private boolean impacted;

        private Beam(ServerLevel level, Vec3 start, Vec3 direction, double limit,
                     int travelTicks, long startTick, long endTick,
                     Vector3f rgb, boolean impact) {
            this.level = level;
            this.start = start;
            this.direction = direction;
            this.limit = limit;
            this.travelTicks = travelTicks;
            this.startTick = startTick;
            this.endTick = endTick;
            this.dust = new DustParticleOptions(rgb, 0.55F);
            this.impact = impact;
        }

        private void render(long now) {
            double head = travelTicks <= 0
                    ? limit
                    : limit * Math.min(1.0, (now - startTick) / (double) travelTicks);
            head = Math.max(0.2, head);

            for (double distance = 0.5; distance <= head; distance += 0.35) {
                Vec3 point = start.add(direction.scale(distance));
                level.sendParticles(dust, point.x, point.y, point.z,
                        1, 0.0, 0.0, 0.0, 0.0);
                if (((int) (distance * 10)) % 10 == 0) {
                    level.sendParticles(ParticleTypes.END_ROD,
                            point.x, point.y, point.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }

            if (impact && !impacted && head >= limit - 0.01) {
                impacted = true;
                Vec3 point = start.add(direction.scale(limit));
                level.sendParticles(ParticleTypes.CRIT,
                        point.x, point.y, point.z, 14, 0.25, 0.25, 0.25, 0.08);
                level.sendParticles(ParticleTypes.END_ROD,
                        point.x, point.y, point.z, 8, 0.2, 0.2, 0.2, 0.02);
            }
        }
    }
}
