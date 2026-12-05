package com.arcaneclash.mixin.client;

import com.arcaneclash.game.ShieldTags;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * While the shield is active, the main arm is raised forward (wand tip or bare
 * hand pointing at the front), matching the shield presentation.
 */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererShieldPoseMixin {
    @Inject(method = "getArmPose", at = @At("RETURN"), cancellable = true)
    private static void arcaneClash$shieldArmPose(AbstractClientPlayer player,
                                                  InteractionHand hand,
                                                  CallbackInfoReturnable<HumanoidModel.ArmPose> ci) {
        if (hand == InteractionHand.MAIN_HAND && ShieldTags.isActive(player)) {
            ci.setReturnValue(HumanoidModel.ArmPose.THROW_SPEAR);
        }
    }
}
