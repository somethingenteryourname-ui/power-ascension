package dev.powerascension.util;

import dev.powerascension.power.Ctx;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.Tameable;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Who powers hit, and where the player is aiming. */
public final class Targets {

    private Targets() {
    }

    /** Anything a power is allowed to touch: not you, not your pets, not armor stands. */
    public static boolean isValid(LivingEntity e, ServerPlayerEntity p) {
        if (e == p || !e.isAlive() || e.isSpectator()) return false;
        if (e instanceof ArmorStandEntity) return false;
        if (e instanceof Tameable t && t.getOwner() == p) return false;
        return true;
    }

    /** Hostile mobs, or any mob that is currently attacking you. Area powers only hit these. */
    public static boolean isEnemy(LivingEntity e, ServerPlayerEntity p) {
        if (!isValid(e, p)) return false;
        if (dev.powerascension.power.list.Minions.isAlly(e) || e.getCommandTags().contains("pa_decoy")) return false;
        if (e instanceof MerchantEntity) return false;
        if (e instanceof Monster) return true;
        return e instanceof MobEntity m && m.getTarget() == p;
    }

    public static List<LivingEntity> enemies(Ctx c, Vec3d center, double r) {
        return c.w().getEntitiesByClass(LivingEntity.class, Box.of(center, r * 2, r * 2, r * 2),
                e -> isEnemy(e, c.p()) && e.getEntityPos().squaredDistanceTo(center) <= r * r);
    }

    public static List<LivingEntity> living(Ctx c, Vec3d center, double r) {
        return c.w().getEntitiesByClass(LivingEntity.class, Box.of(center, r * 2, r * 2, r * 2),
                e -> isValid(e, c.p()) && e.getEntityPos().squaredDistanceTo(center) <= r * r);
    }

    /** The block the player looks at (within range), or a miss. */
    public static BlockHitResult lookBlock(Ctx c, double range) {
        Vec3d eye = c.eye();
        Vec3d end = eye.add(c.look().multiply(range));
        return c.w().raycast(new RaycastContext(eye, end, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, c.p()));
    }

    /** The living thing the player looks at (blocks stop the search), or null. */
    public static LivingEntity lookEntity(Ctx c, double range) {
        Vec3d eye = c.eye();
        BlockHitResult block = lookBlock(c, range);
        double maxDist = block.getType() == HitResult.Type.MISS ? range : block.getPos().distanceTo(eye);
        Vec3d end = eye.add(c.look().multiply(maxDist));
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity e : c.w().getEntitiesByClass(LivingEntity.class, new Box(eye, end).expand(1.5), x -> isValid(x, c.p()))) {
            Optional<Vec3d> hit = e.getBoundingBox().expand(0.4).raycast(eye, end);
            if (hit.isPresent()) {
                double d = hit.get().squaredDistanceTo(eye);
                if (d < bestDist) {
                    bestDist = d;
                    best = e;
                }
            }
        }
        return best;
    }

    /** Where the player is aiming: the entity, else the block, else max range. */
    public static Vec3d lookPoint(Ctx c, double range) {
        LivingEntity e = lookEntity(c, range);
        if (e != null) return e.getEntityPos();
        BlockHitResult b = lookBlock(c, range);
        if (b.getType() != HitResult.Type.MISS) return b.getPos();
        return c.eye().add(c.look().multiply(range));
    }

    /** Ground level near a point (scans a little up and down), so effects sit on the floor. */
    public static Vec3d ground(ServerWorld w, Vec3d at) {
        BlockPos start = BlockPos.ofFloored(at);
        for (int dy = 2; dy >= -12; dy--) {
            BlockPos pos = start.add(0, dy, 0);
            BlockState below = w.getBlockState(pos.down());
            if (w.getBlockState(pos).isAir() && !below.isAir() && below.getFluidState().isEmpty()) {
                return new Vec3d(at.x, pos.getY(), at.z);
            }
        }
        return at;
    }

    /** Power damage, credited to the player (so you get XP and loot). Ignores hurt-cooldown. */
    public static void hit(Ctx c, LivingEntity e, float amount) {
        if (!e.isAlive()) return;
        e.timeUntilRegen = 0;
        e.damage(c.w(), c.w().getDamageSources().playerAttack(c.p()), amount);
        // Executioner (skill tree): finish off normal monsters that are almost dead
        if (e.isAlive() && c.perks().execute() && e.getMaxHealth() < 100 && e.getHealth() < e.getMaxHealth() * 0.15f) {
            e.timeUntilRegen = 0;
            e.damage(c.w(), c.w().getDamageSources().playerAttack(c.p()), e.getHealth() + 50);
            Fx.p(c.w(), net.minecraft.particle.ParticleTypes.DAMAGE_INDICATOR, e.getEntityPos().add(0, 1, 0), 8, 0.3, 0.1);
        }
        dev.powerascension.power.Combos.onHit(c, e, amount);
        dev.powerascension.power.WorldReactions.onHit(c, e);
        if (!e.isAlive()) dev.powerascension.power.PowerManager.onPowerKill(c, e);
    }

    public static void push(Entity e, Vec3d v) {
        e.addVelocity(v.x, v.y, v.z);
        e.velocityDirty = true;
    }

    public static void setVel(Entity e, Vec3d v) {
        e.setVelocity(v);
        e.velocityDirty = true;
    }

    /** Push away from a point, with some lift. */
    public static void knockFrom(Entity e, Vec3d from, double strength, double lift) {
        Vec3d d = e.getEntityPos().subtract(from);
        d = new Vec3d(d.x, 0, d.z);
        if (d.lengthSquared() < 1e-4) d = new Vec3d(Fx.rand(-1, 1), 0, Fx.rand(-1, 1));
        push(e, d.normalize().multiply(strength).add(0, lift, 0));
    }

    /** A spot near {@code target} where the player's hitbox fits, or null. */
    public static Vec3d safeSpot(Ctx c, Vec3d target) {
        Vec3d[] tries = {Vec3d.ZERO, new Vec3d(0, 1, 0), new Vec3d(0, -1, 0), new Vec3d(0, 2, 0),
                new Vec3d(0.6, 0, 0), new Vec3d(-0.6, 0, 0), new Vec3d(0, 0, 0.6), new Vec3d(0, 0, -0.6)};
        Vec3d base = new Vec3d(Math.floor(target.x) + 0.5, Math.floor(target.y), Math.floor(target.z) + 0.5);
        for (Vec3d off : tries) {
            Vec3d at = base.add(off);
            Box box = c.p().getBoundingBox().offset(at.subtract(c.p().getEntityPos()));
            if (c.w().isSpaceEmpty(c.p(), box)) return at;
        }
        return null;
    }

    /** Teleport the player, keeping or setting where they look. */
    public static void teleport(Ctx c, Vec3d at, float yaw, float pitch) {
        c.p().teleport(c.w(), at.x, at.y, at.z, java.util.Set.of(), yaw, pitch, false);
        c.p().fallDistance = 0;
    }

    public static List<LivingEntity> copy(List<LivingEntity> in) {
        return new ArrayList<>(in);
    }
}
