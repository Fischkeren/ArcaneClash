package com.arcaneclash.mixin;

import com.arcaneclash.game.MatchManager;
import com.arcaneclash.game.PlayerProfile;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Avada Kedavra backlash: the caster takes 40% more damage for 8 seconds.
 */
@Mixin(LivingEntity.class)
public abstract class DamageTakenMixin {
    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true)
    private float arcaneClash$avadaBacklash(float amount, DamageSource source) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof ServerPlayer player)) {
            return amount;
        }
        PlayerProfile profile = MatchManager.INSTANCE.profile(player);
        if (profile == null) {
            return amount;
        }
        long now = player.serverLevel().getGameTime();
        return now < profile.defenseDropUntil ? amount * 1.4F : amount;
    }
}
