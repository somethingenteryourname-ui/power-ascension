package dev.powerascension.power;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

/** Everything an ability needs: who used it, where, and at what power level (1-5). */
public record Ctx(ServerPlayerEntity p, ServerWorld w, int level, Power power, int mastery) {

    /** Overall strength multiplier: 1.0 at level 1, 2.0 at level 5. */
    public double s() {
        return 1.0 + 0.25 * (level - 1);
    }

    /** Damage scaled by level and Mastery. */
    public float dmg(double base) {
        return (float) (base * s() * Mastery.damageMultiplier(mastery));
    }

    /** Radius / range scaled by level (+12% per level). */
    public double r(double base) {
        return base * (1.0 + 0.12 * (level - 1)) * Mastery.rangeMultiplier(mastery);
    }

    /** Duration in ticks scaled by level (+15% per level). */
    public int dur(int baseTicks) {
        return (int) Math.round(baseTicks * (1.0 + 0.15 * (level - 1)) * Mastery.durationMultiplier(mastery));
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
