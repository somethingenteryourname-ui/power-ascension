package dev.powerascension.power;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

/** Everything an ability needs: who used it, where, at what power level (1-5), and the bonuses for this use. */
public record Ctx(ServerPlayerEntity p, ServerWorld w, int level, Power power, int mastery, Perks perks) {

    /**
     * Bonuses for one use of an ability.
     *
     * @param charge     0..1, how long the key was held (charge-up)
     * @param damageMul  skill tree, empowered, charge, critical
     * @param rangeMul   skill tree, empowered, charge
     * @param durationMul skill tree
     * @param execute    Executioner perk
     */
    public record Perks(double charge, double damageMul, double rangeMul, double durationMul, boolean critical, boolean execute) {
        public static final Perks NONE = new Perks(0, 1, 1, 1, false, false);
    }

    public Ctx(ServerPlayerEntity p, ServerWorld w, int level, Power power, int mastery) {
        this(p, w, level, power, mastery, Perks.NONE);
    }

    /** Overall strength multiplier: 1.0 at level 1, 2.0 at level 5. */
    public double s() {
        return 1.0 + 0.25 * (level - 1);
    }

    /** Damage scaled by level and Mastery. */
    public float dmg(double base) {
        return (float) (base * s() * Mastery.damageMultiplier(mastery) * perks.damageMul()
                * dev.powerascension.Config.get().damageMultiplier);
    }

    /** Radius / range scaled by level (+12% per level). */
    public double r(double base) {
        return base * (1.0 + 0.12 * (level - 1)) * Mastery.rangeMultiplier(mastery) * perks.rangeMul();
    }

    /** Duration in ticks scaled by level (+15% per level). */
    public int dur(int baseTicks) {
        return (int) Math.round(baseTicks * (1.0 + 0.15 * (level - 1)) * Mastery.durationMultiplier(mastery) * perks.durationMul());
    }

    /** Count scaled by level. */
    public int n(int base, double perLevel) {
        return base + (int) Math.floor(perLevel * (level - 1));
    }

    public Vec3d pos() {
        return p.getEntityPos();
    }

    public Vec3d eye() {
        return p.getEyePos();
    }

    public Vec3d look() {
        return p.getRotationVector();
    }

    public Vec3d chest() {
        return p.getEntityPos().add(0, p.getHeight() * 0.6, 0);
    }
}
