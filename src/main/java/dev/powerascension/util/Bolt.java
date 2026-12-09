package dev.powerascension.util;

import dev.powerascension.power.Ctx;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** A particle "projectile" that flies forward over several ticks and reacts on impact. */
public final class Bolt {

    private Bolt() {
    }

    /**
     * @param speed   blocks per tick
     * @param maxTicks how long it may fly
     * @param trail   called for every 0.5 blocks of path
     * @param onHit   impact point + the entity hit (null when it hit a block or ran out)
     */
    public static void fire(Ctx c, Vec3d start, Vec3d dir, double speed, int maxTicks, double hitRadius,
                            Consumer<Vec3d> trail, BiConsumer<Vec3d, LivingEntity> onHit) {
        Vec3d d = dir.normalize();
        Vec3d[] pos = {start};
        Scheduler.run(c.p(), age -> {
            Vec3d from = pos[0];
            Vec3d to = from.add(d.multiply(speed));

            // blocks
            BlockHitResult bh = c.w().raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE, c.p()));
            Vec3d stop = bh.getType() == HitResult.Type.MISS ? to : bh.getPos();

            // trail
            double len = stop.distanceTo(from);
            for (double t = 0; t <= len; t += 0.5) trail.accept(from.add(d.multiply(t)));

            // entities along the segment
            Box sweep = new Box(from, stop).expand(hitRadius + 1);
            List<LivingEntity> list = c.w().getEntitiesByClass(LivingEntity.class, sweep, e -> Targets.isValid(e, c.p()));
            LivingEntity best = null;
            double bestD = Double.MAX_VALUE;
            for (LivingEntity e : list) {
                var hit = e.getBoundingBox().expand(hitRadius).raycast(from, stop);
                if (hit.isPresent()) {
                    double dd = hit.get().squaredDistanceTo(from);
                    if (dd < bestD) {
                        bestD = dd;
                        best = e;
                    }
                }
            }
            if (best != null) {
                onHit.accept(best.getEntityPos().add(0, best.getHeight() / 2, 0), best);
                return true;
            }
            if (bh.getType() != HitResult.Type.MISS) {
                onHit.accept(stop, null);
                return true;
            }
            pos[0] = to;
            if (age >= maxTicks) {
                onHit.accept(to, null);
                return true;
            }
            return false;
        });
    }
}
