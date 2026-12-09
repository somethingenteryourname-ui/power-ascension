package dev.powerascension.power;

/** A superpower: two abilities, a color for its effects, and a tier that decides its cost. */
public final class Power {

    public final String id;
    public final String name;
    public final int color;
    public final Tier tier;
    public final String blurb;

    public String primaryName = "";
    public String primaryDesc = "";
    public int primaryCooldown = 20;
    public Ability primary = c -> false;

    public String secondaryName = "";
    public String secondaryDesc = "";
    public int secondaryCooldown = 20;
    public Ability secondary = c -> false;

    public Power(String id, String name, int color, Tier tier, String blurb) {
        this.id = id;
        this.name = name;
        this.color = color;
        this.tier = tier;
        this.blurb = blurb;
    }

    public Power primary(String name, String desc, int cooldownTicks, Ability ability) {
        this.primaryName = name;
        this.primaryDesc = desc;
        this.primaryCooldown = cooldownTicks;
        this.primary = ability;
        return this;
    }

    public Power secondary(String name, String desc, int cooldownTicks, Ability ability) {
        this.secondaryName = name;
        this.secondaryDesc = desc;
        this.secondaryCooldown = cooldownTicks;
        this.secondary = ability;
        return this;
    }

    /** Cooldown in ticks for slot 0 (primary) or 1 (secondary) at a level: -8% per level. */
    public int cooldown(int slot, int level) {
        int base = slot == 0 ? primaryCooldown : secondaryCooldown;
        return Math.max(10, (int) Math.round(base * (1.0 - 0.08 * (level - 1))));
    }

    public String crystalItemId() {
        return id + "_crystal";
    }
}
