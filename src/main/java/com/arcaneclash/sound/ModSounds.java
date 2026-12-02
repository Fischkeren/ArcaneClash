package com.arcaneclash.sound;

import com.arcaneclash.ArcaneClash;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/**
 * Sound events owned by the mod. The matching audio lives in
 * {@code assets/arcane_clash/sounds/} and is described by
 * {@code assets/arcane_clash/sounds.json}.
 */
public final class ModSounds {
    public static final SoundEvent NAGINI_SUMMON = register("nagini_summon");
    public static final SoundEvent NAGINI_BITE = register("nagini_bite");
    public static final SoundEvent NAGINI_DEATH = register("nagini_death");
    public static final SoundEvent HERMIONE_BARRIER = register("hermione_barrier");

    private ModSounds() {
    }

    public static void init() {
        // Registration happens in the static initializers above.
    }

    private static SoundEvent register(String path) {
        ResourceLocation id = ArcaneClash.id(path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id,
                SoundEvent.createVariableRangeEvent(id));
    }
}
