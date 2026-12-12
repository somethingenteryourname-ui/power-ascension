package dev.powerascension.power;

/**
 * A superpower with up to five abilities. Abilities unlock as the power levels up:
 * slot 0 and 1 at level 1, slot 2 at level 2, slot 3 (the ultimate) at level 4, slot 4 (a rare final ability) at level 5.
 */
public final class Power {

    public static final int SLOTS = 5;
    public static final int[] UNLOCK_LEVEL = {1, 1, 2, 4, 5};
    public static final String[] SLOT_LABEL = {"Primary", "Secondary", "Third", "Ultimate", "Final"};

    public final String id;
    public final String name;
    public final int color;
    public final Tier tier;
    public final String blurb;

    public final String[] names = {"", "", "", "", ""};
    public final String[] descs = {"", "", "", "", ""};
    public final int[] cooldowns = {20, 20, 20, 20, 20};
    public final Ability[] abilities = {c -> false, c -> false, c -> false, c -> false, c -> false};
    /**
     * Target preview while charging: radius of the area where the ability lands (at the spot you aim at),
     * negative = an area around you, 0 = no preview.
     */
    public final double[] aim = new double[SLOTS];

    public Power(String id, String name, int color, Tier tier, String blurb) {
        this.id = id;
        this.name = name;
        this.color = color;
        this.tier = tier;
        this.blurb = blurb;
    }

    public Power ability(int slot, String name, String desc, int cooldownTicks, Ability ability) {
        names[slot] = name;
        descs[slot] = desc;
        cooldowns[slot] = cooldownTicks;
        abilities[slot] = ability;
        return this;
    }

    public Power primary(String name, String desc, int cooldownTicks, Ability ability) {
        return ability(0, name, desc, cooldownTicks, ability);
    }

    public Power secondary(String name, String desc, int cooldownTicks, Ability ability) {
        return ability(1, name, desc, cooldownTicks, ability);
    }

    /** Unlocks at power level 2. */
    public Power third(String name, String desc, int cooldownTicks, Ability ability) {
        return ability(2, name, desc, cooldownTicks, ability);
    }

    /** Unlocks at power level 4. */
    public Power ultimate(String name, String desc, int cooldownTicks, Ability ability) {
        return ability(3, name, desc, cooldownTicks, ability);
    }

    /** A rare fifth ability, unlocks at max power level (5). */
    public Power fifth(String name, String desc, int cooldownTicks, Ability ability) {
        return ability(4, name, desc, cooldownTicks, ability);
    }

    /** Show a target preview of this radius while charging (negative = around you). */
    public Power aim(int slot, double radius) {
        aim[slot] = radius;
        return this;
    }

    public boolean has(int slot) {
        return slot >= 0 && slot < SLOTS && !names[slot].isEmpty();
    }

    public static boolean unlocked(int slot, int level) {
        return slot >= 0 && slot < SLOTS && level >= UNLOCK_LEVEL[slot];
    }

    /** Cooldown in ticks: -8% per power level, and less again with Mastery. */
    public int cooldown(int slot, int level, int mastery) {
        double base = cooldowns[slot] * (1.0 - 0.08 * (level - 1)) * Mastery.cooldownMultiplier(mastery);
        return Math.max(10, (int) Math.round(base));
    }

    public String crystalItemId() {
        return id + "_crystal";
    }
}
