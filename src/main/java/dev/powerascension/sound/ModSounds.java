package dev.powerascension.sound;

import dev.powerascension.PowerAscension;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/** The mod's own sounds (assets/powerascension/sounds). */
public final class ModSounds {

    public static SoundEvent SUPERNOVA_BLAST;
    public static SoundEvent POWER_CHARGE;
    public static SoundEvent METEOR_WHOOSH;
    public static SoundEvent METEOR_IMPACT;
    public static SoundEvent HOLY_CHOIR;
    public static SoundEvent EARTH_REND;
    public static SoundEvent SMITE;

    private ModSounds() {
    }

    private static SoundEvent reg(String name) {
        Identifier id = PowerAscension.id(name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    public static void init() {
        SUPERNOVA_BLAST = reg("supernova_blast");
        POWER_CHARGE = reg("power_charge");
        METEOR_WHOOSH = reg("meteor_whoosh");
        METEOR_IMPACT = reg("meteor_impact");
        HOLY_CHOIR = reg("holy_choir");
        EARTH_REND = reg("earth_rend");
        SMITE = reg("smite");
    }
}
