package com.arcaneclash.mixin.client.model;

import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Removes the vanilla element rotation angle restriction. Minecraft 1.21.1
 * only accepts -45 / -22.5 / 0 / 22.5 / 45 for elements[].rotation.angle and
 * throws a JsonParseException for any other angle. Returning the raw JSON
 * angle keeps Blockbench models intact while the renderer still applies the
 * single-axis rotation normally.
 */
@Mixin(targets = "net.minecraft.client.renderer.block.model.BlockElement$Deserializer")
public class BlockElementRotationUnlockMixin {
    @Inject(method = "getAngle", at = @At("HEAD"), cancellable = true)
    private void arcaneClash$allowAnyAngle(JsonObject json, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(GsonHelper.getAsFloat(json, "angle"));
    }
}
