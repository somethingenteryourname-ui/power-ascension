package dev.powerascension.power;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Per power: its element (combos + world reactions + aura look), the conditions that empower it
 * (day / night / storm ...) and its passive perk (only active while the power is selected).
 */
public final class PowerTraits {

    public enum Element {
        FIRE("Fire", 0xFF7A1A), ICE("Ice", 0x9FE8FF), LIGHTNING("Lightning", 0xC8B8FF), WIND("Wind", 0xD8FFF4),
        EARTH("Earth", 0xA0804F), WATER("Water", 0x3FA9FF), NATURE("Nature", 0x6BE36B), LIGHT("Light", 0xFFE9A0),
        DARK("Dark", 0x7A3FB8), COSMIC("Cosmic", 0xB26BFF), ARCANE("Arcane", 0xE36BFF), BLOOD("Blood", 0xC8102E),
        POISON("Poison", 0x7FD12B), SOUND("Sound", 0x7DFFE0), TIME("Time", 0xE8D18A), METAL("Metal", 0xC0C8D0),
        ILLUSION("Illusion", 0xFF9CF0), SPIRIT("Spirit", 0x7FFFD4);

        public final String label;
        public final int color;

        Element(String label, int color) {
            this.label = label;
            this.color = color;
        }
    }

    /** When a power is empowered: +30% damage and +15% range. */
    public enum Affinity {
        NONE("-"), DAY("in daylight"), NIGHT("at night"), STORM("in rain and storms"), WATER("in water or rain"),
        NETHER("in the Nether"), END("in the End"), COLD("in cold places"), HOT("in hot places (desert, Nether)"),
        UNDERGROUND("underground"), SKY("high up (above y 100)");

        public final String label;

        Affinity(String label) {
            this.label = label;
        }

        public boolean active(PlayerEntity p) {
            World w = p.getEntityWorld();
            BlockPos pos = p.getBlockPos();
            return switch (this) {
                case NONE -> false;
                case DAY -> w.getRegistryKey() == World.OVERWORLD && w.isDay() && !w.isRaining() && w.isSkyVisible(pos.up());
                case NIGHT -> w.getRegistryKey() == World.OVERWORLD && w.isNight();
                case STORM -> w.getRegistryKey() == World.OVERWORLD && w.isRaining();
                case WATER -> p.isTouchingWater() || w.hasRain(pos.up());
                case NETHER -> w.getRegistryKey() == World.NETHER;
                case END -> w.getRegistryKey() == World.END;
                case COLD -> w.getBiome(pos).value().getTemperature() < 0.3f;
                case HOT -> w.getRegistryKey() == World.NETHER || w.getBiome(pos).value().getTemperature() >= 1.0f;
                case UNDERGROUND -> pos.getY() < 50 && !w.isSkyVisible(pos.up());
                case SKY -> pos.getY() > 100;
            };
        }
    }

    public enum Cond { ALWAYS, IN_WATER, IN_RAIN, ON_SAND, IN_SUN, AT_NIGHT, BURNING, SNEAKING, ON_GRASS }

    public enum Flag {
        DOUBLE_JUMP, NO_FALL, FROST_WALK, MAGNET, IGNITE_ATTACKERS, POISON_ATTACKERS, LIFESTEAL, KILL_HEAL,
        CLEANSE_POISON, LIGHTNING_IMMUNE, SLOW_FALL_SNEAK, UNDEAD_IGNORE, MOBS_FORGET, PET_BUFF, CROP_GROWTH,
        NO_HUNGER, REACH, FREEZE_IMMUNE
    }

    public record Eff(RegistryEntry<StatusEffect> type, int amp, Cond cond) {
    }

    public record Passive(String name, String desc, List<Eff> effects, EnumSet<Flag> flags) {
        public boolean has(Flag f) {
            return flags.contains(f);
        }
    }

    public record Traits(Element element, Affinity affinity, Passive passive) {
    }

    private static final Map<String, Traits> MAP = new HashMap<>();
    private static final Traits DEFAULT = new Traits(Element.ARCANE, Affinity.NONE,
            new Passive("None", "", List.of(), EnumSet.noneOf(Flag.class)));

    private PowerTraits() {
    }

    public static Traits of(String powerId) {
        return MAP.getOrDefault(powerId, DEFAULT);
    }

    public static Traits of(Power power) {
        return power == null ? DEFAULT : of(power.id);
    }

    private static Eff e(RegistryEntry<StatusEffect> type, int amp) {
        return new Eff(type, amp, Cond.ALWAYS);
    }

    private static Eff e(RegistryEntry<StatusEffect> type, int amp, Cond cond) {
        return new Eff(type, amp, cond);
    }

    private static void put(String id, Element el, Affinity af, String name, String desc, List<Eff> effects, Flag... flags) {
        EnumSet<Flag> set = EnumSet.noneOf(Flag.class);
        for (Flag f : flags) set.add(f);
        MAP.put(id, new Traits(el, af, new Passive(name, desc, effects, set)));
    }

    static {
        var FIRE_RES = StatusEffects.FIRE_RESISTANCE;
        var NV = StatusEffects.NIGHT_VISION;
        // ---------------------------------------------------------------- starters
        put("ember", Element.FIRE, Affinity.DAY, "Fireproof", "You can't burn.", List.of(e(FIRE_RES, 0)));
        put("gale", Element.WIND, Affinity.SKY, "Double Jump", "Jump again in mid-air. No fall damage.", List.of(),
                Flag.DOUBLE_JUMP, Flag.NO_FALL);
        put("stoneskin", Element.EARTH, Affinity.UNDERGROUND, "Rock Body", "No fall damage, and you take less damage.",
                List.of(e(StatusEffects.RESISTANCE, 0)), Flag.NO_FALL);
        put("spark", Element.LIGHTNING, Affinity.STORM, "Charged", "Faster, and lightning can't hurt you.",
                List.of(e(StatusEffects.SPEED, 0)), Flag.LIGHTNING_IMMUNE);
        put("verdant", Element.NATURE, Affinity.DAY, "Photosynthesis", "You heal while standing on grass, and crops near you grow faster.",
                List.of(e(StatusEffects.REGENERATION, 0, Cond.ON_GRASS)), Flag.CROP_GROWTH);
        // ---------------------------------------------------------------- adept
        put("blink", Element.ARCANE, Affinity.END, "Quickstep", "You move much faster. No fall damage.",
                List.of(e(StatusEffects.SPEED, 1)), Flag.NO_FALL);
        put("magnet", Element.METAL, Affinity.UNDERGROUND, "Magnetic Pull", "Items and XP within 10 blocks fly to you.", List.of(), Flag.MAGNET);
        put("frost", Element.ICE, Affinity.COLD, "Frost Walker", "Water freezes under your feet and you never freeze.",
                List.of(), Flag.FROST_WALK, Flag.FREEZE_IMMUNE);
        put("shadow", Element.DARK, Affinity.NIGHT, "Shade", "See in the dark. Invisible while sneaking.",
                List.of(e(NV, 0), e(StatusEffects.INVISIBILITY, 0, Cond.SNEAKING)));
        put("tide", Element.WATER, Affinity.WATER, "Gills", "Breathe and swim fast underwater, and see clearly in it.",
                List.of(e(StatusEffects.WATER_BREATHING, 0), e(StatusEffects.DOLPHINS_GRACE, 0, Cond.IN_WATER),
                        e(StatusEffects.CONDUIT_POWER, 0, Cond.IN_WATER)));
        put("sonic", Element.SOUND, Affinity.SKY, "Supersonic", "You run very fast and can double jump.",
                List.of(e(StatusEffects.SPEED, 1)), Flag.DOUBLE_JUMP);
        // ---------------------------------------------------------------- master
        put("inferno", Element.FIRE, Affinity.NETHER, "Burning Body", "You can't burn, and anything that hits you catches fire.",
                List.of(e(FIRE_RES, 0)), Flag.IGNITE_ATTACKERS);
        put("tempest", Element.LIGHTNING, Affinity.STORM, "Storm Born", "Lightning can't hurt you. Faster in storms.",
                List.of(e(StatusEffects.SPEED, 0), e(StatusEffects.SPEED, 1, Cond.IN_RAIN)), Flag.LIGHTNING_IMMUNE);
        put("quake", Element.EARTH, Affinity.UNDERGROUND, "Stone Breaker", "You mine much faster. No fall damage.",
                List.of(e(StatusEffects.HASTE, 1)), Flag.NO_FALL);
        put("excavator", Element.EARTH, Affinity.UNDERGROUND, "Born Digger", "You mine extremely fast and see in the dark.",
                List.of(e(StatusEffects.HASTE, 2), e(NV, 0)));
        put("lifebloom", Element.NATURE, Affinity.DAY, "Evergreen", "You always slowly heal, and crops near you grow faster.",
                List.of(e(StatusEffects.REGENERATION, 0)), Flag.CROP_GROWTH);
        put("gravity", Element.COSMIC, Affinity.END, "Light Step", "You jump higher and take no fall damage.",
                List.of(e(StatusEffects.JUMP_BOOST, 1)), Flag.NO_FALL);
        put("magma", Element.FIRE, Affinity.NETHER, "Molten Core", "You can't burn and you mine faster.",
                List.of(e(FIRE_RES, 0), e(StatusEffects.HASTE, 0)));
        // ---------------------------------------------------------------- legendary
        put("void", Element.DARK, Affinity.END, "Void Sight", "See in the dark and take less damage.",
                List.of(e(NV, 0), e(StatusEffects.RESISTANCE, 0)));
        put("solar", Element.LIGHT, Affinity.DAY, "Sunlit", "You can't burn and you heal in sunlight.",
                List.of(e(FIRE_RES, 0), e(StatusEffects.REGENERATION, 1, Cond.IN_SUN)));
        put("phoenix", Element.FIRE, Affinity.HOT, "Ember Heart", "You can't burn, and fire heals you.",
                List.of(e(FIRE_RES, 0), e(StatusEffects.REGENERATION, 2, Cond.BURNING)));
        put("chronos", Element.TIME, Affinity.NIGHT, "Quickened", "Time runs faster for you: faster moving and mining.",
                List.of(e(StatusEffects.SPEED, 0), e(StatusEffects.HASTE, 1)));
        put("titan", Element.EARTH, Affinity.DAY, "Giant's Blood", "More health and stronger hits. No fall damage.",
                List.of(e(StatusEffects.HEALTH_BOOST, 1), e(StatusEffects.STRENGTH, 0)), Flag.NO_FALL);
        put("venom", Element.POISON, Affinity.NIGHT, "Venom Blood", "Poison and wither can't hurt you, and attackers get poisoned.",
                List.of(), Flag.CLEANSE_POISON, Flag.POISON_ATTACKERS);
        put("arcanist", Element.ARCANE, Affinity.NIGHT, "Arcane Ward", "A magic shield of golden hearts that keeps refilling. More luck.",
                List.of(e(StatusEffects.ABSORPTION, 1), e(StatusEffects.LUCK, 1)));
        put("crimson", Element.BLOOD, Affinity.NIGHT, "Bloodthirst", "Your melee hits heal you for part of the damage.", List.of(), Flag.LIFESTEAL);
        // ---------------------------------------------------------------- mythic
        put("supernova", Element.COSMIC, Affinity.DAY, "Star Core", "You can't burn and you hit harder.",
                List.of(e(FIRE_RES, 0), e(StatusEffects.STRENGTH, 0)));
        put("cataclysm", Element.FIRE, Affinity.NETHER, "Unshakable", "You can't burn and you take less damage.",
                List.of(e(FIRE_RES, 0), e(StatusEffects.RESISTANCE, 0)));
        put("ascendant", Element.LIGHT, Affinity.DAY, "Divine Body", "You always slowly heal and never get hungry.",
                List.of(e(StatusEffects.REGENERATION, 0)), Flag.NO_HUNGER);
        put("blacksun", Element.DARK, Affinity.NIGHT, "Dark Star", "See in the dark and hit harder.",
                List.of(e(NV, 0), e(StatusEffects.STRENGTH, 0)));
        put("leviathan", Element.WATER, Affinity.WATER, "Lord of the Deep", "Breathe underwater, swim like a dolphin, and hit much harder in water.",
                List.of(e(StatusEffects.WATER_BREATHING, 0), e(StatusEffects.DOLPHINS_GRACE, 0, Cond.IN_WATER),
                        e(StatusEffects.CONDUIT_POWER, 0, Cond.IN_WATER), e(StatusEffects.STRENGTH, 1, Cond.IN_WATER)));
        put("stormlord", Element.LIGHTNING, Affinity.STORM, "Thunder Step", "Double jump, faster, and lightning can't hurt you.",
                List.of(e(StatusEffects.SPEED, 0)), Flag.DOUBLE_JUMP, Flag.LIGHTNING_IMMUNE, Flag.NO_FALL);
        put("dragonheart", Element.FIRE, Affinity.SKY, "Dragon Blood", "Double jump, you can't burn and you take less damage.",
                List.of(e(FIRE_RES, 0), e(StatusEffects.RESISTANCE, 0)), Flag.DOUBLE_JUMP, Flag.NO_FALL);
        put("absolutezero", Element.ICE, Affinity.COLD, "Permafrost", "Water freezes under you, you never freeze and you take less damage.",
                List.of(e(StatusEffects.RESISTANCE, 0)), Flag.FROST_WALK, Flag.FREEZE_IMMUNE);
        put("nebula", Element.COSMIC, Affinity.NIGHT, "Stardust", "See in the dark, and you float down slowly while sneaking.",
                List.of(e(NV, 0)), Flag.SLOW_FALL_SNEAK, Flag.NO_FALL);
        put("reaper", Element.DARK, Affinity.NIGHT, "Soul Harvest", "Every kill heals you. See in the dark.",
                List.of(e(NV, 0)), Flag.KILL_HEAL);
        put("genesis", Element.NATURE, Affinity.DAY, "Lifegiver", "You always slowly heal and plants around you grow very fast.",
                List.of(e(StatusEffects.REGENERATION, 0)), Flag.CROP_GROWTH);
        put("reality", Element.ARCANE, Affinity.END, "Unbound", "Faster, jump higher and see in the dark.",
                List.of(e(StatusEffects.SPEED, 1), e(StatusEffects.JUMP_BOOST, 0), e(NV, 0)));
        // ---------------------------------------------------------------- new powers
        put("mirage", Element.ILLUSION, Affinity.NIGHT, "Fade", "Invisible while sneaking, and faster.",
                List.of(e(StatusEffects.SPEED, 0), e(StatusEffects.INVISIBILITY, 0, Cond.SNEAKING)));
        put("sandstorm", Element.WIND, Affinity.HOT, "Dune Runner", "Faster, and much faster on sand.",
                List.of(e(StatusEffects.SPEED, 0), e(StatusEffects.SPEED, 2, Cond.ON_SAND)));
        put("architect", Element.METAL, Affinity.NONE, "Master Builder", "Longer reach and faster mining.",
                List.of(e(StatusEffects.HASTE, 1)), Flag.REACH);
        put("beastmaster", Element.NATURE, Affinity.DAY, "Pack Leader", "Your tamed pets near you heal and hit harder.",
                List.of(), Flag.PET_BUFF);
        put("crystal", Element.EARTH, Affinity.UNDERGROUND, "Crystal Skin", "You take less damage and mine faster.",
                List.of(e(StatusEffects.RESISTANCE, 0), e(StatusEffects.HASTE, 0)));
        put("necromancer", Element.DARK, Affinity.NIGHT, "Deathly Aura", "Undead monsters ignore you. See in the dark.",
                List.of(e(NV, 0)), Flag.UNDEAD_IGNORE);
        put("puppeteer", Element.ARCANE, Affinity.NIGHT, "Fog of Mind", "Monsters near you keep forgetting what they were doing.",
                List.of(), Flag.MOBS_FORGET);
        put("lunar", Element.COSMIC, Affinity.NIGHT, "Moonlit", "See in the dark and jump higher. Stronger at night.",
                List.of(e(NV, 0), e(StatusEffects.JUMP_BOOST, 1), e(StatusEffects.STRENGTH, 0, Cond.AT_NIGHT)));
        put("forge", Element.METAL, Affinity.HOT, "Iron Body", "You take less damage, can't burn and mine faster.",
                List.of(e(StatusEffects.RESISTANCE, 0), e(FIRE_RES, 0), e(StatusEffects.HASTE, 0)));
        put("constellation", Element.COSMIC, Affinity.NIGHT, "Starlit", "See in the dark, more luck, and you float down while sneaking.",
                List.of(e(NV, 0), e(StatusEffects.LUCK, 1)), Flag.SLOW_FALL_SNEAK, Flag.NO_FALL);
    }
}
