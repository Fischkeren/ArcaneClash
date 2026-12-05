package com.arcaneclash.game;

import com.arcaneclash.ArcaneClash;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * "Heavy 2" for the active shield: -22% movement speed and -30% jump height.
 * Attribute modifiers are transient and removed when the shield ends, breaks
 * or is cleared.
 */
public final class ShieldAttributes {
    private static final ResourceLocation SPEED_ID = ArcaneClash.id("shield_heavy_speed");
    private static final ResourceLocation JUMP_ID = ArcaneClash.id("shield_heavy_jump");

    private ShieldAttributes() {
    }

    public static void apply(ServerPlayer player) {
        if (player == null) {
            return;
        }
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && speed.getModifier(SPEED_ID) == null) {
            speed.addTransientModifier(new AttributeModifier(SPEED_ID, -0.22,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        AttributeInstance jump = player.getAttribute(Attributes.JUMP_STRENGTH);
        if (jump != null && jump.getModifier(JUMP_ID) == null) {
            jump.addTransientModifier(new AttributeModifier(JUMP_ID, -0.30,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    public static void remove(ServerPlayer player) {
        if (player == null) {
            return;
        }
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(SPEED_ID);
        }
        AttributeInstance jump = player.getAttribute(Attributes.JUMP_STRENGTH);
        if (jump != null) {
            jump.removeModifier(JUMP_ID);
        }
    }
}
