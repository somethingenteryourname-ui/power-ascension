package dev.powerascension.power.list;

import dev.powerascension.fx.Vfx;
import dev.powerascension.power.Ctx;
import dev.powerascension.power.PowerManager;
import dev.powerascension.util.Bolt;
import dev.powerascension.util.Fx;
import dev.powerascension.util.Scheduler;
import dev.powerascension.util.Targets;
import dev.powerascension.util.World2;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Building blocks for abilities: projectiles, novas, zones, beams, rains, chains, breath streams,
 * orbiting orbs, vortexes and more. Every ability in the mod is a few lines on top of these.
 */
public final class Kit {

    private Kit() {
    }

    // ------------------------------------------------------------------ on-hit helpers

    public static Consumer<LivingEntity> none() {
        return e -> {
        };
    }

    public static Consumer<LivingEntity> effect(RegistryEntry<StatusEffect> type, int ticks, int amp) {
        return e -> e.addStatusEffect(new StatusEffectInstance(type, ticks, amp));
    }

    public static Consumer<LivingEntity> burn(int seconds) {
        return e -> e.setOnFireFor(seconds);
    }

    public static Consumer<LivingEntity> freeze(int ticks) {
        return e -> e.setFrozenTicks(Math.max(e.getFrozenTicks(), e.getMinFreezeDamageTicks() + ticks));
    }

    public static Consumer<LivingEntity> launch(double up) {
        return e -> Targets.push(e, new Vec3d(0, up, 0));
    }

    public static Consumer<LivingEntity> lifesteal(Ctx c, float amount) {
        return e -> c.p().heal(amount);
    }

    public static Vec3d jitter(Vec3d dir, double amount) {
        return dir.add(Fx.rand(-amount, amount), Fx.rand(-amount, amount), Fx.rand(-amount, amount)).normalize();
    }

    public static boolean big(Ctx c) {
        return c.power().tier.ordinal() >= dev.powerascension.power.Tier.LEGENDARY.ordinal();
    }

    // ------------------------------------------------------------------ projectiles

    /** A glowing projectile. On impact it damages everything in {@code aoe} (or just the target if 0). */
    public static void bolt(Ctx c, Vec3d dir, double speed, int ticks, int color, ParticleEffect trail,
                            float dmg, double aoe, Consumer<LivingEntity> onHit, Consumer<Vec3d> onImpact) {
        Vec3d start = c.eye().add(dir.multiply(0.8)).add(0, -0.2, 0);
        Bolt.fire(c, start, dir, speed, ticks, 0.35,
                at -> {
                    Fx.p(c.w(), trail, at, 2, 0.06, 0.01);
                    Fx.p(c.w(), Fx.dust(color, 1.3f), at, 1, 0.05, 0);
                },
                (at, target) -> {
                    Fx.p(c.w(), Fx.dust(color, 1.8f), at, 25, Math.max(0.3, aoe * 0.3), 0.1);
                    Fx.p(c.w(), trail, at, 20, 0.3, 0.15);
                    if (aoe > 0) {
                        for (LivingEntity e : Targets.enemies(c, at, aoe)) {
                            Targets.hit(c, e, dmg);
                            onHit.accept(e);
                        }
                    }
                    if (target != null && (aoe <= 0 || !Targets.isEnemy(target, c.p()))) {
                        Targets.hit(c, target, dmg);
                        onHit.accept(target);
                    }
                    if (big(c)) MythicPowers.flash(c, at, Vfx.Sprite.FLARE, color, (float) Math.max(2, aoe * 1.5), 2, 1, 8);
                    if (onImpact != null) onImpact.accept(at);
                });
    }

    /** Several bolts, one after another, slightly spread. */
    public static void volley(Ctx c, int count, int interval, double spread, double speed, int ticks, int color,
                              ParticleEffect trail, float dmg, double aoe, Consumer<LivingEntity> onHit, Consumer<Vec3d> onImpact) {
        for (int i = 0; i < count; i++) {
            Scheduler.later(c.p(), i * interval, () -> {
                bolt(c, jitter(c.p().getRotationVector(), spread), speed, ticks, color, trail, dmg, aoe, onHit, onImpact);
                Fx.sound(c.w(), c.p().getEntityPos(), SoundEvents.ENTITY_BLAZE_SHOOT, 0.5f, 1.4f + Fx.random().nextFloat() * 0.4f);
            });
        }
    }

    /** Bolts that steer toward the nearest enemies. */
    public static void homing(Ctx c, int count, int color, ParticleEffect trail, float dmg, double range, Consumer<LivingEntity> onHit) {
        List<LivingEntity> foes = new ArrayList<>(Targets.enemies(c, c.pos(), range));
        for (int i = 0; i < count; i++) {
            final int idx = i;
            Vec3d[] pos = {c.chest().add(Fx.rand(-1, 1), Fx.rand(0.2, 1.2), Fx.rand(-1, 1))};
            Vec3d[] vel = {jitter(c.look(), 0.8).multiply(0.6).add(0, 0.4, 0)};
            Scheduler.run(c.p(), age -> {
                if (age < idx * 2) return false;
                LivingEntity t = foes.isEmpty() ? null : foes.get(idx % foes.size());
                if (t != null && !t.isAlive()) {
                    t = null;
                    for (LivingEntity f : foes) if (f.isAlive()) t = f;
                }
                Vec3d target = t != null ? t.getEntityPos().add(0, t.getHeight() / 2, 0) : pos[0].add(c.look().multiply(2));
                Vec3d want = target.subtract(pos[0]).normalize().multiply(1.1);
                vel[0] = vel[0].multiply(0.75).add(want.multiply(0.35));
                Vec3d next = pos[0].add(vel[0]);
                Fx.line(c.w(), Fx.dust(color, 1.2f), pos[0], next, 0.3, 1, 0.03);
                Fx.p(c.w(), trail, next, 1, 0.02, 0);
                pos[0] = next;
                if (t != null && next.squaredDistanceTo(target) < 1.4) {
                    Targets.hit(c, t, dmg);
                    onHit.accept(t);
                    Fx.p(c.w(), Fx.dust(color, 1.8f), next, 20, 0.3, 0.1);
                    Fx.sound(c.w(), next, SoundEvents.ENTITY_SHULKER_BULLET_HIT, 0.6f, 1.6f);
                    return true;
                }
                return age > 80 || (t == null && age > 25);
            });
        }
        Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_EVOKER_CAST_SPELL, 1f, 1.4f);
    }

    // ------------------------------------------------------------------ area attacks

    /** Expanding shockwave that hits every enemy in range once. */
    public static void nova(Ctx c, Vec3d at, double r, float dmg, int color, ParticleEffect p, double knock, Consumer<LivingEntity> onHit) {
        Fx.shockwave(c.p(), c.w(), Fx.dust(color, 1.8f), at.add(0, 0.2, 0), r, 8, 70);
        Fx.shockwave(c.p(), c.w(), p, at.add(0, 0.5, 0), r, 8, 40);
        Fx.sphereVel(c.w(), p, at.add(0, 1, 0), 0.5, 60, 0.5);
        if (big(c)) {
            MythicPowers.ringWave(c, at.add(0, 0.3, 0), color, (float) (r * 2.2), 10, new Quaternionf());
            MythicPowers.flash(c, at.add(0, 1, 0), Vfx.Sprite.SHELL, color, (float) (r * 0.9), 6, 1, 8);
        }
        for (LivingEntity e : Targets.enemies(c, at, r)) {
            Targets.hit(c, e, dmg);
            if (knock > 0) Targets.knockFrom(e, at, knock, 0.4);
            onHit.accept(e);
        }
    }

    /** A lingering circle on the ground; every {@code every} ticks {@code each} runs on enemies inside. */
    public static void zone(Ctx c, Vec3d at, double r, int ticks, int every, int color, ParticleEffect p, Consumer<LivingEntity> each) {
        Vec3d ground = Targets.ground(c.w(), at);
        if (big(c)) {
            DisplayEntity ring = Vfx.sprite(c.w(), ground.add(0, 0.1, 0), Vfx.Sprite.RING, color, DisplayEntity.BillboardMode.FIXED, 0.5f, ticks + 10);
            Vfx.next(c.p(), () -> Vfx.scaleTo(ring, (float) (r * 2.1), 8));
            Scheduler.later(c.p(), ticks, () -> Vfx.scaleTo(ring, 0.01f, 8));
        }
        Scheduler.repeat(c.p(), ticks, age -> {
            Fx.ring(c.w(), Fx.dust(color, 1.5f), ground.add(0, 0.15, 0), r, (int) (r * 8), age * 0.05);
            Fx.column(c.w(), p, ground, 2.5, r, Math.max(4, (int) (r * 1.5)));
            if (age % every == 0) {
                for (LivingEntity e : Targets.enemies(c, ground, r)) each.accept(e);
            }
        });
    }

    /** A zone that follows the player. */
    public static void aura(Ctx c, int ticks, double r, int every, int color, ParticleEffect p, Consumer<LivingEntity> each) {
        PowerManager.effectLasts(ticks);
        Scheduler.repeat(c.p(), ticks, age -> {
            Vec3d at = c.p().getEntityPos();
            Fx.ring(c.w(), Fx.dust(color, 1.1f), at.add(0, 0.1, 0), r, (int) (r * 5), age * 0.1);
            if (age % 3 == 0) Fx.p(c.w(), p, at.add(0, 1, 0), 2, 0.6, 0.02);
            if (age % every == 0) {
                for (LivingEntity e : Targets.enemies(c, at, r)) each.accept(e);
            }
        });
    }

    /** Strikes at random ground points around {@code center}, spread over {@code ticks}. */
    public static void rain(Ctx c, Vec3d center, double r, int count, int ticks, Consumer<Vec3d> strike) {
        for (int i = 0; i < count; i++) {
            int delay = (int) (i * (ticks / (double) Math.max(1, count))) + Fx.random().nextInt(3);
            double a = Fx.random().nextDouble() * Math.PI * 2;
            double rr = Math.sqrt(Fx.random().nextDouble()) * r;
            Vec3d at = Targets.ground(c.w(), center.add(Math.cos(a) * rr, 0, Math.sin(a) * rr));
            Scheduler.later(c.p(), delay, () -> strike.accept(at));
        }
    }

    /** Strikes enemies (or random spots if none) around the player, spread over time. */
    public static void barrage(Ctx c, double r, int count, int ticks, Consumer<Vec3d> strike) {
        for (int i = 0; i < count; i++) {
            int delay = (int) (i * (ticks / (double) Math.max(1, count)));
            Scheduler.later(c.p(), delay, () -> {
                List<LivingEntity> foes = Targets.enemies(c, c.p().getEntityPos(), r);
                Vec3d at;
                if (!foes.isEmpty()) {
                    at = foes.get(Fx.random().nextInt(foes.size())).getEntityPos();
                } else {
                    double a = Fx.random().nextDouble() * Math.PI * 2;
                    double rr = 4 + Fx.random().nextDouble() * (r - 4);
                    at = Targets.ground(c.w(), c.p().getEntityPos().add(Math.cos(a) * rr, 0, Math.sin(a) * rr));
                }
                strike.accept(at);
            });
        }
    }

    /** A column of light/energy that hits enemies standing at {@code at}. */
    public static void pillarStrike(Ctx c, Vec3d at, int color, float dmg, double r, ParticleEffect p, Consumer<LivingEntity> onHit) {
        if (big(c)) {
            MythicPowers.pillar(c, at, color, (float) (r * 1.6), 30f, 2, 4, 8);
        }
        Fx.column(c.w(), p, at, 6, r * 0.5, 40);
        Fx.column(c.w(), Fx.dust(color, 2.0f), at, 8, r * 0.4, 30);
        Fx.ringOut(c.w(), p, at.add(0, 0.2, 0), 0.5, 24, 0.35);
        for (LivingEntity e : Targets.enemies(c, at, r)) {
            Targets.hit(c, e, dmg);
            onHit.accept(e);
        }
    }

    /** Lightning that jumps from enemy to enemy. */
    public static void chain(Ctx c, LivingEntity first, int jumps, double jumpRange, float dmg, int color, Consumer<LivingEntity> onHit) {
        List<LivingEntity> chain = new ArrayList<>();
        chain.add(first);
        LivingEntity cur = first;
        for (int i = 0; i < jumps; i++) {
            LivingEntity next = null;
            double best = Double.MAX_VALUE;
            for (LivingEntity e : Targets.enemies(c, cur.getEntityPos(), jumpRange)) {
                if (chain.contains(e)) continue;
                double d = e.squaredDistanceTo(cur);
                if (d < best) {
                    best = d;
                    next = e;
                }
            }
            if (next == null) break;
            chain.add(next);
            cur = next;
        }
        Vec3d prev = c.chest();
        for (LivingEntity e : chain) {
            Vec3d mid = e.getEntityPos().add(0, e.getHeight() / 2, 0);
            Fx.zigzag(c.w(), ParticleTypes.ELECTRIC_SPARK, prev, mid, 7, 0.45);
            Fx.zigzag(c.w(), Fx.dust(color, 1.0f), prev, mid, 5, 0.35);
            Fx.p(c.w(), ParticleTypes.ELECTRIC_SPARK, mid, 20, 0.3, 0.3);
            Targets.hit(c, e, dmg);
            onHit.accept(e);
            prev = mid;
        }
        Fx.sound(c.w(), first.getEntityPos(), SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, 0.8f, 1.6f);
    }

    /** Instant cone in front of the player (breath, sweep, shriek). */
    public static void cone(Ctx c, double range, double angleDeg, float dmg, int color, ParticleEffect p, double knock, Consumer<LivingEntity> onHit) {
        Vec3d eye = c.eye();
        Vec3d look = c.look();
        double cos = Math.cos(Math.toRadians(angleDeg));
        for (int i = 0; i < 80; i++) {
            Vec3d d = jitter(look, Math.tan(Math.toRadians(angleDeg)) * 0.8);
            Fx.vel(c.w(), p, eye.add(d.multiply(0.8)), d, 0.6 + Fx.random().nextDouble() * 0.8);
        }
        Fx.vel(c.w(), Fx.dust(color, 1.6f), eye, look, 0);
        for (LivingEntity e : Targets.enemies(c, eye, range)) {
            Vec3d to = e.getEntityPos().add(0, e.getHeight() / 2, 0).subtract(eye);
            if (to.normalize().dotProduct(look) < cos) continue;
            Targets.hit(c, e, dmg);
            if (knock > 0) Targets.push(e, to.normalize().multiply(knock).add(0, 0.3, 0));
            onHit.accept(e);
        }
    }

    /** A cone that keeps going for {@code ticks}, following where you look (fire breath). */
    public static void stream(Ctx c, int ticks, double range, double angleDeg, int color, ParticleEffect p, float dmgPerHit, int every, Consumer<LivingEntity> onHit) {
        Scheduler.repeat(c.p(), ticks, age -> {
            Vec3d eye = c.p().getEyePos();
            Vec3d look = c.p().getRotationVector();
            for (int i = 0; i < 14; i++) {
                Vec3d d = jitter(look, Math.tan(Math.toRadians(angleDeg)) * 0.7);
                Fx.vel(c.w(), p, eye.add(d.multiply(0.9)).add(0, -0.2, 0), d, range / 14.0 + Fx.random().nextDouble() * 0.3);
            }
            if (age % 2 == 0) Fx.vel(c.w(), Fx.dust(color, 2.0f), eye.add(look), look, 0.8);
            if (age % 6 == 0) Fx.sound(c.w(), eye, SoundEvents.ENTITY_BLAZE_SHOOT, 0.5f, 0.6f);
            if (age % every == 0) {
                double cos = Math.cos(Math.toRadians(angleDeg + 8));
                for (LivingEntity e : Targets.enemies(c, eye, range)) {
                    Vec3d to = e.getEntityPos().add(0, e.getHeight() / 2, 0).subtract(eye);
                    if (to.normalize().dotProduct(look) < cos) continue;
                    Targets.hit(c, e, dmgPerHit);
                    onHit.accept(e);
                }
            }
        });
    }

    /** A beam that follows your aim for {@code ticks}. Optionally melts blocks. */
    public static void beam(Ctx c, int ticks, double length, int color, ParticleEffect core, float dmgPerHit, int every,
                            float meltHardness, Consumer<LivingEntity> onHit) {
        Scheduler.repeat(c.p(), ticks, age -> {
            Vec3d eye = c.p().getEyePos();
            Vec3d look = c.p().getRotationVector();
            Vec3d hand = eye.add(look.multiply(0.9)).add(0, -0.25, 0);
            Vec3d end = eye.add(look.multiply(length));
            int melted = 0;
            for (double t = 1.2; t <= length; t += 0.5) {
                Vec3d pt = eye.add(look.multiply(t));
                BlockPos bp = BlockPos.ofFloored(pt);
                BlockState st = c.w().getBlockState(bp);
                if (st.isAir()) continue;
                if (meltHardness > 0 && melted < 10 && !World2.protectedBlock(c, bp, st, meltHardness)) {
                    World2.wreck(c, bp, meltHardness, false);
                    melted++;
                    continue;
                }
                end = pt;
                break;
            }
            Fx.line(c.w(), Fx.dust(0xFFFFFF, 1.6f), hand, end, 0.35, 1, 0.02);
            Fx.line(c.w(), Fx.dust(color, 2.6f), hand, end, 0.6, 1, 0.12);
            Fx.helix(c.w(), core, hand, end, 0.45, 0.35, age * 0.6, 0.5);
            Fx.p(c.w(), core, end, 8, 0.3, 0.1);
            if (age % 8 == 0) Fx.sound(c.w(), eye, SoundEvents.ENTITY_GUARDIAN_ATTACK, 0.8f, 1.4f);
            if (age % every == 0) {
                Vec3d a = hand, b = end;
                for (LivingEntity e : c.w().getEntitiesByClass(LivingEntity.class, new Box(a, b).expand(2), x -> Targets.isValid(x, c.p()))) {
                    if (dist(e.getEntityPos().add(0, e.getHeight() / 2, 0), a, b) <= 1.5 + e.getWidth() / 2) {
                        Targets.hit(c, e, dmgPerHit);
                        onHit.accept(e);
                    }
                }
            }
        });
    }

    public static double dist(Vec3d p, Vec3d a, Vec3d b) {
        Vec3d ab = b.subtract(a);
        double t = p.subtract(a).dotProduct(ab) / Math.max(1e-6, ab.lengthSquared());
        t = Math.max(0, Math.min(1, t));
        return p.distanceTo(a.add(ab.multiply(t)));
    }

    /** Instant line attack hitting everything along it (slashes, lances). */
    public static List<LivingEntity> line(Ctx c, double length, double width, float dmg, int color, ParticleEffect p, Consumer<LivingEntity> onHit) {
        Vec3d a = c.eye().add(0, -0.3, 0);
        Vec3d b = a.add(c.look().multiply(length));
        Fx.line(c.w(), Fx.dust(color, 2.2f), a, b, 0.3, 1, 0.05);
        Fx.line(c.w(), p, a, b, 0.5, 2, 0.15);
        List<LivingEntity> hit = new ArrayList<>();
        for (LivingEntity e : c.w().getEntitiesByClass(LivingEntity.class, new Box(a, b).expand(width + 1), x -> Targets.isValid(x, c.p()))) {
            if (dist(e.getEntityPos().add(0, e.getHeight() / 2, 0), a, b) <= width + e.getWidth() / 2) {
                Targets.hit(c, e, dmg);
                onHit.accept(e);
                hit.add(e);
            }
        }
        return hit;
    }

    // ------------------------------------------------------------------ movement / self

    /** Dash forward, hitting enemies you pass through. */
    public static void dash(Ctx c, double power, int color, ParticleEffect trail, float dmg, Consumer<LivingEntity> onHit) {
        Vec3d dir = c.look();
        Targets.setVel(c.p(), dir.multiply(power).add(0, 0.2, 0));
        Set<LivingEntity> hit = new HashSet<>();
        Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_BREEZE_WIND_BURST, 1f, 1.2f);
        Scheduler.repeat(c.p(), 14, age -> {
            c.p().fallDistance = 0;
            Vec3d at = c.p().getEntityPos();
            Fx.p(c.w(), trail, at.add(0, 0.8, 0), 6, 0.3, 0.02);
            Fx.p(c.w(), Fx.dust(color, 1.4f), at.add(0, 1, 0), 4, 0.3, 0);
            for (LivingEntity e : Targets.enemies(c, at, 2.5)) {
                if (!hit.add(e)) continue;
                Targets.hit(c, e, dmg);
                onHit.accept(e);
            }
        });
        Scheduler.repeat(c.p(), 40, age -> c.p().fallDistance = 0);
    }

    /** Status effects on yourself, with a colored swirl. Cooldown waits until it wears off. */
    public static void buff(Ctx c, int ticks, int color, StatusEffectInstance... effects) {
        PowerManager.effectLasts(ticks);
        for (StatusEffectInstance e : effects) c.p().addStatusEffect(e);
        Scheduler.repeat(c.p(), 30, age -> {
            Vec3d at = c.p().getEntityPos();
            Fx.spiral(c.w(), Fx.dust(color, 1.4f), at, 1.1, 2.4, 2, 30, age * 0.4);
        });
        Fx.p(c.w(), ParticleTypes.TOTEM_OF_UNDYING, c.chest(), 30, 0.4, 0.4);
        Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_BEACON_POWER_SELECT, 1f, 1.3f);
        if (big(c)) MythicPowers.flash(c, c.chest(), Vfx.Sprite.SHELL, color, 4f, 4, 2, 8);
    }

    public static StatusEffectInstance fx(RegistryEntry<StatusEffect> type, int ticks, int amp) {
        return new StatusEffectInstance(type, ticks, amp);
    }

    /** Orbs that circle you and shoot at enemies. */
    public static void orbs(Ctx c, int count, int ticks, int color, int fireEvery, double range, float dmg, Consumer<LivingEntity> onHit) {
        PowerManager.effectLasts(ticks);
        DisplayEntity[] sprites = new DisplayEntity[count];
        if (big(c)) {
            for (int i = 0; i < count; i++) sprites[i] = Vfx.glow(c.w(), c.chest(), Vfx.Sprite.STAR, color, 1.2f, ticks + 4);
        }
        Scheduler.repeat(c.p(), ticks, age -> {
            Vec3d at = c.p().getEntityPos().add(0, 1.2, 0);
            Vec3d[] orbPos = new Vec3d[count];
            for (int i = 0; i < count; i++) {
                double a = age * 0.15 + i * Math.PI * 2 / count;
                orbPos[i] = at.add(Math.cos(a) * 1.8, Math.sin(age * 0.1 + i) * 0.3, Math.sin(a) * 1.8);
                if (sprites[i] != null) Vfx.moveTo(sprites[i], orbPos[i]);
                else Fx.p(c.w(), Fx.dust(color, 1.6f), orbPos[i], 2, 0.05, 0);
            }
            if (age % fireEvery == 0) {
                List<LivingEntity> foes = Targets.enemies(c, at, range);
                for (int i = 0; i < Math.min(count, foes.size()); i++) {
                    LivingEntity e = foes.get(i);
                    Vec3d hitAt = e.getEntityPos().add(0, e.getHeight() / 2, 0);
                    Fx.line(c.w(), Fx.dust(color, 1.1f), orbPos[i], hitAt, 0.3, 1, 0.02);
                    Targets.hit(c, e, dmg);
                    onHit.accept(e);
                }
            }
        });
    }

    /** Sucks enemies (and items) toward a point. */
    public static void vortex(Ctx c, Vec3d center, double r, int ticks, double strength, int color, ParticleEffect p, float dmgEvery10, Consumer<LivingEntity> onHit) {
        Scheduler.repeat(c.p(), ticks, age -> {
            for (int k = 0; k < 3; k++) Fx.ring(c.w(), Fx.dust(color, 1.4f), center.add(0, k * 0.8, 0), r * (0.3 + 0.25 * k), 24, age * (0.3 + k * 0.1));
            Fx.sphereVel(c.w(), p, center, r * 0.7, 10, -0.4);
            for (LivingEntity e : Targets.enemies(c, center, r)) {
                Vec3d to = center.subtract(e.getEntityPos());
                if (to.lengthSquared() > 1) Targets.push(e, to.normalize().multiply(strength));
                if (age % 10 == 0 && dmgEvery10 > 0) {
                    Targets.hit(c, e, dmgEvery10);
                    onHit.accept(e);
                }
            }
        });
    }

    /** Temporarily places blocks (ice walls, prisons...). They turn back to air later if untouched. */
    public static void tempBlocks(Ctx c, List<BlockPos> spots, BlockState state, int ticks) {
        Map<BlockPos, BlockState> placed = new HashMap<>();
        for (BlockPos bp : spots) {
            BlockState old = c.w().getBlockState(bp);
            if (!old.isAir() && !old.isReplaceable()) continue;
            if (!old.getFluidState().isEmpty()) continue;
            c.w().setBlockState(bp, state);
            placed.put(bp.toImmutable(), state);
        }
        Scheduler.later(null, ticks, () -> {
            for (Map.Entry<BlockPos, BlockState> e : placed.entrySet()) {
                if (c.w().getBlockState(e.getKey()).getBlock() == e.getValue().getBlock()) {
                    c.w().breakBlock(e.getKey(), false);
                }
            }
        });
    }

    /** Real 3D spikes (block displays) that erupt out of the ground. */
    public static void spikes(Ctx c, Vec3d at, BlockState state, float height, int life) {
        Vec3d ground = Targets.ground(c.w(), at);
        DisplayEntity d = Vfx.block(c.w(), ground.add(0, -height / 2, 0), state, 0.05f, life + 12);
        Quaternionf tilt = new Quaternionf().rotateXYZ((float) Fx.rand(-0.25, 0.25), (float) Fx.rand(0, 6.28), (float) Fx.rand(-0.25, 0.25));
        Vfx.next(c.p(), () -> Vfx.set(d, new Vector3f(-height * 0.2f, 0, -height * 0.2f), tilt,
                new Vector3f(height * 0.4f, height, height * 0.4f), 3));
        Scheduler.later(c.p(), 1 + life, () -> Vfx.set(d, new Vector3f(-height * 0.2f, -height, -height * 0.2f), tilt,
                new Vector3f(height * 0.4f, height, height * 0.4f), 10));
        Fx.p(c.w(), Fx.block(state), ground, 20, 0.5, 0.2);
    }

    /** A line of spikes racing forward. */
    public static void spikeLine(Ctx c, BlockState state, int count, double step, float height, float dmg, int color, Consumer<LivingEntity> onHit) {
        Vec3d flat = new Vec3d(c.look().x, 0, c.look().z);
        if (flat.lengthSquared() < 1e-4) flat = new Vec3d(0, 0, 1);
        Vec3d d = flat.normalize();
        Vec3d start = c.pos();
        Set<LivingEntity> hit = new HashSet<>();
        Fx.sound(c.w(), start, SoundEvents.BLOCK_POINTED_DRIPSTONE_LAND, 1.5f, 0.6f);
        Scheduler.repeat(c.p(), count, age -> {
            Vec3d at = Targets.ground(c.w(), start.add(d.multiply(2 + age * step)));
            if (big(c)) spikes(c, at.add(Fx.rand(-0.6, 0.6), 0, Fx.rand(-0.6, 0.6)), state, height, 30);
            Fx.column(c.w(), Fx.block(state), at, height, 0.6, 20);
            Fx.p(c.w(), Fx.dust(color, 1.5f), at.add(0, 1, 0), 10, 0.5, 0);
            if (age % 3 == 0) Fx.sound(c.w(), at, SoundEvents.BLOCK_POINTED_DRIPSTONE_LAND, 0.8f, 0.8f);
            for (LivingEntity e : Targets.enemies(c, at, 2.2)) {
                if (!hit.add(e)) continue;
                Targets.hit(c, e, dmg);
                Targets.push(e, new Vec3d(0, 0.9, 0));
                onHit.accept(e);
            }
        });
    }

    /** Ice block shell around an entity (used by prisons). */
    public static List<BlockPos> shellAround(LivingEntity e) {
        List<BlockPos> out = new ArrayList<>();
        BlockPos base = e.getBlockPos();
        int h = Math.max(2, (int) Math.ceil(e.getHeight()) + 1);
        for (int y = -1; y <= h; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    boolean edge = x != 0 || z != 0 || y == -1 || y == h;
                    if (edge) out.add(base.add(x, y, z));
                }
            }
        }
        return out;
    }

    public static BlockState ice() {
        return Blocks.PACKED_ICE.getDefaultState();
    }
}
