package com.arcaneclash.mixin;

import com.arcaneclash.spell.SpellVfx;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Matches the VFX gate: while a non-ultimate skill is being cast, its particle
 * effects are discarded. Ultimates, domains, shields and previews run with the
 * gate enabled.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelParticleMixin {
    @Inject(
            method = "sendParticles(Lnet/minecraft/core/particles/ParticleOptions;DDDIDDDD)I",
            at = @At("HEAD"),
            cancellable = true
    )
    private void arcaneClash$suppressSkillParticles(ParticleOptions particle,
                                                    double x, double y, double z,
                                                    int count,
                                                    double xDist, double yDist,
                                                    double zDist, double speed,
                                                    CallbackInfoReturnable<Integer> ci) {
        if (!SpellVfx.isEnabled()) {
            ci.setReturnValue(0);
        }
    }
}
