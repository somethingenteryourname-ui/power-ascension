package dev.powerascension.power.list;

import dev.powerascension.power.Ctx;
import dev.powerascension.power.Power;
import dev.powerascension.power.PowerManager;
import dev.powerascension.power.Powers;
import dev.powerascension.power.Tier;
import dev.powerascension.util.Bolt;
import dev.powerascension.util.Fx;
import dev.powerascension.util.Scheduler;
import dev.powerascension.util.Targets;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Tier 2: useful, mid-cost powers. */
public final class AdeptPowers {

    private AdeptPowers() {
    }

    private static void portalBurst(Ctx c, Vec3d at, int color) {
        Fx.p(c.w(), ParticleTypes.PORTAL, at.add(0, 1, 0), 120, 0.4, 1.2);
        Fx.p(c.w(), ParticleTypes.REVERSE_PORTAL, at.add(0, 1, 0), 60, 0.3, 0.2);
        Fx.sphere(c.w(), Fx.dust(color, 1.3f), at.add(0, 1, 0), 1.2, 60);
    }

    public static void register() {
        // ------------------------------------------------------------- BLINK
        int blink = 0xC77DFF;
        Powers.add(new Power("blink", "Blink", blink, Tier.ADEPT, "Fold space and step through it."))
                .primary("Blink", "Teleport to where you are looking.", 60, c -> {
                    double range = c.r(24);
                    BlockHitResult hit = Targets.lookBlock(c, range);
                    Vec3d dest = null;
                    double dist = hit.getType() == HitResult.Type.MISS ? range : hit.getPos().distanceTo(c.eye());
                    for (double d = dist; d > 1; d -= 0.5) {
                        Vec3d point = c.eye().add(c.look().multiply(d - 0.6));
                        dest = Targets.safeSpot(c, point.subtract(0, 1.2, 0));
                        if (dest != null) break;
                    }
                    if (dest == null) return false;
                    Vec3d from = c.pos();
                    PowerManager.saveBlink(c.p());
                    portalBurst(c, from, blink);
                    Fx.helix(c.w(), Fx.dust(blink, 1.0f), from.add(0, 1, 0), dest.add(0, 1, 0), 0.4, 0.5, 0, 0.25);
                    Fx.line(c.w(), ParticleTypes.END_ROD, from.add(0, 1, 0), dest.add(0, 1, 0), 0.6, 1, 0.02);
                    Targets.teleport(c, dest, c.p().getYaw(), c.p().getPitch());
                    portalBurst(c, dest, blink);
                    Fx.sound(c.w(), from, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 1f, 1.2f);
                    Fx.sound(c.w(), dest, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 1f, 0.9f);
                    return true;
                })
                .secondary("Recall", "Snap back to where you were before your last Blink (within 30s).", 200, c -> {
                    PowerManager.BlinkMark mark = PowerManager.blinkMark(c.p());
                    if (mark == null || PowerManager.now() - mark.time() > 600 || mark.world() != c.w().getRegistryKey()) {
                        c.p().sendMessage(net.minecraft.text.Text.literal("Nothing to recall."), true);
                        return false;
                    }
                    Vec3d from = c.pos();
                    PowerManager.clearBlink(c.p());
                    Scheduler.repeat(c.p(), 10, age -> Fx.ring(c.w(), Fx.dust(blink, 1.5f), c.p().getEntityPos().add(0, age * 0.2, 0), 1.0, 24, age));
                    Scheduler.later(c.p(), 10, () -> {
                        portalBurst(c, c.p().getEntityPos(), blink);
                        Targets.teleport(c, mark.pos(), c.p().getYaw(), c.p().getPitch());
                        portalBurst(c, mark.pos(), blink);
                        Fx.sound(c.w(), mark.pos(), SoundEvents.ENTITY_ILLUSIONER_MIRROR_MOVE, 1f, 1f);
                    });
                    Fx.sound(c.w(), from, SoundEvents.BLOCK_PORTAL_TRIGGER, 0.4f, 2f);
                    return true;
                });

        // ------------------------------------------------------------- MAGNETISM
        int magnet = 0xFF4D6D;
        Powers.add(new Power("magnet", "Magnetism", magnet, Tier.ADEPT, "Bend the pull of metal and matter."))
                .primary("Vacuum", "Pull every dropped item and XP orb nearby straight to you.", 100, c -> {
                    double r = c.r(24);
                    Box box = Box.of(c.pos(), r * 2, r * 2, r * 2);
                    List<Entity> stuff = new ArrayList<>();
                    stuff.addAll(c.w().getEntitiesByClass(ItemEntity.class, box, e -> e.isAlive()));
                    stuff.addAll(c.w().getEntitiesByClass(ExperienceOrbEntity.class, box, e -> e.isAlive()));
                    if (stuff.isEmpty()) {
                        c.p().sendMessage(net.minecraft.text.Text.literal("Nothing to pull."), true);
                        return false;
                    }
                    for (Entity e : stuff) if (e instanceof ItemEntity ie) ie.setPickupDelay(0);
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_BEACON_POWER_SELECT, 0.8f, 1.8f);
                    Scheduler.repeat(c.p(), 14, age -> {
                        Vec3d target = c.p().getEntityPos().add(0, 0.8, 0);
                        for (Entity e : stuff) {
                            if (!e.isAlive()) continue;
                            Vec3d at = e.getEntityPos();
                            Vec3d next = at.lerp(target, age >= 12 ? 1.0 : 0.3);
                            Fx.line(c.w(), Fx.fade(magnet, 0x4D7DFF, 0.7f), at, next, 0.4, 1, 0);
                            e.setVelocity(Vec3d.ZERO);
                            e.setPosition(next);
                        }
                        Fx.ring(c.w(), Fx.dust(magnet, 1.0f), target, 1.2, 20, age * 0.5);
                    });
                    return true;
                })
                .secondary("Repulse", "Throw every creature around you far away.", 140, c -> {
                    Vec3d at = c.chest();
                    double r = c.r(9);
                    Fx.sphereVel(c.w(), Fx.dust(magnet, 1.6f), at, 0.6, 120, 0.8);
                    Fx.sphereVel(c.w(), Fx.dust(0x4D7DFF, 1.6f), at, 0.6, 120, 0.6);
                    Fx.shockwave(c.p(), c.w(), ParticleTypes.ELECTRIC_SPARK, c.pos().add(0, 0.2, 0), r, 6, 60);
                    Fx.sound(c.w(), at, SoundEvents.ENTITY_IRON_GOLEM_HURT, 1f, 0.6f);
                    Fx.sound(c.w(), at, SoundEvents.ENTITY_BREEZE_WIND_BURST, 1f, 0.6f);
                    for (LivingEntity e : Targets.living(c, at, r)) {
                        if (!(e instanceof MobEntity)) continue;
                        Targets.knockFrom(e, at, 2.2 * (1 + 0.12 * (c.level() - 1)), 0.6);
                        if (Targets.isEnemy(e, c.p())) Targets.hit(c, e, c.dmg(2));
                    }
                    return true;
                });

        // ------------------------------------------------------------- FROST
        int frost = 0x9FE8FF;
        Powers.add(new Power("frost", "Frost", frost, Tier.ADEPT, "Winter answers your call."))
                .primary("Ice Lance", "Hurl a spear of ice that freezes and slows its target.", 40, c -> {
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_PLAYER_HURT_FREEZE, 1f, 1.5f);
                    Bolt.fire(c, c.eye().add(c.look().multiply(0.8)), c.look(), 2.2, 18, 0.35,
                            at -> {
                                Fx.p(c.w(), ParticleTypes.SNOWFLAKE, at, 2, 0.05, 0.01);
                                Fx.p(c.w(), Fx.dust(frost, 1.1f), at, 1, 0.04, 0);
                                Fx.p(c.w(), ParticleTypes.END_ROD, at, 1, 0.02, 0);
                            },
                            (at, target) -> {
                                Fx.p(c.w(), Fx.block(Blocks.ICE.getDefaultState()), at, 40, 0.3, 0.1);
                                Fx.p(c.w(), ParticleTypes.SNOWFLAKE, at, 40, 0.4, 0.1);
                                Fx.sound(c.w(), at, SoundEvents.BLOCK_GLASS_BREAK, 1f, 1.3f);
                                if (target != null) {
                                    Targets.hit(c, target, c.dmg(7));
                                    target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, c.dur(80), 2));
                                    target.setFrozenTicks(Math.max(target.getFrozenTicks(), target.getMinFreezeDamageTicks() + 120));
                                }
                            });
                    return true;
                })
                .secondary("Frost Nova", "Freeze everything around you. Water turns to ice, lava to obsidian.", 200, c -> {
                    Vec3d at = c.pos();
                    double r = c.r(7);
                    Fx.shockwave(c.p(), c.w(), ParticleTypes.SNOWFLAKE, at.add(0, 0.3, 0), r, 10, 80);
                    Fx.shockwave(c.p(), c.w(), Fx.dust(frost, 1.6f), at.add(0, 0.8, 0), r, 10, 60);
                    Fx.sphereVel(c.w(), ParticleTypes.SNOWFLAKE, at.add(0, 1, 0), 0.4, 100, 0.4);
                    Fx.sound(c.w(), at, SoundEvents.BLOCK_GLASS_BREAK, 1.2f, 0.5f);
                    Fx.sound(c.w(), at, SoundEvents.ENTITY_PLAYER_HURT_FREEZE, 1.2f, 0.6f);
                    for (LivingEntity e : Targets.enemies(c, at, r)) {
                        Targets.hit(c, e, c.dmg(5));
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, c.dur(120), 3));
                        e.setFrozenTicks(Math.max(e.getFrozenTicks(), e.getMinFreezeDamageTicks() + 160));
                        Fx.p(c.w(), Fx.block(Blocks.ICE.getDefaultState()), e.getEntityPos().add(0, 1, 0), 20, 0.3, 0.1);
                    }
                    int br = (int) Math.min(9, Math.round(r));
                    BlockPos center = c.p().getBlockPos();
                    for (BlockPos pos : BlockPos.iterate(center.add(-br, -3, -br), center.add(br, 2, br))) {
                        if (pos.getSquaredDistance(center) > br * br) continue;
                        BlockState state = c.w().getBlockState(pos);
                        FluidState fluid = state.getFluidState();
                        if (state.isOf(Blocks.WATER) && fluid.isStill() && c.w().getBlockState(pos.up()).isAir()) {
                            c.w().setBlockState(pos, Blocks.ICE.getDefaultState());
                        } else if (state.isOf(Blocks.LAVA) && pos.getSquaredDistance(center) <= 25) {
                            c.w().setBlockState(pos, fluid.isStill() ? Blocks.OBSIDIAN.getDefaultState() : Blocks.COBBLESTONE.getDefaultState());
                            Fx.p(c.w(), ParticleTypes.LARGE_SMOKE, Vec3d.ofCenter(pos), 4, 0.3, 0.02);
                        } else if (state.isOf(Blocks.FIRE) || state.isOf(Blocks.SOUL_FIRE)) {
                            c.w().setBlockState(pos, Blocks.AIR.getDefaultState());
                        } else if (state.isAir() && Fx.random().nextFloat() < 0.45f
                                && Blocks.SNOW.getDefaultState().canPlaceAt(c.w(), pos)
                                && !c.w().getBlockState(pos.down()).isAir()) {
                            c.w().setBlockState(pos, Blocks.SNOW.getDefaultState());
                        }
                    }
                    return true;
                });

        // ------------------------------------------------------------- SHADOW
        int shadow = 0x6B3FA0;
        Powers.add(new Power("shadow", "Shadow", shadow, Tier.ADEPT, "Become one with the dark."))
                .primary("Vanish", "Turn invisible and fast. Monsters lose track of you.", 400, c -> {
                    int dur = c.dur(300);
                    PowerManager.effectLasts(dur);
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, dur, 0, false, false, true));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, dur, 1, false, false, true));
                    for (MobEntity m : c.w().getEntitiesByClass(MobEntity.class, Box.of(c.pos(), 64, 32, 64), x -> x.getTarget() == c.p())) {
                        m.setTarget(null);
                    }
                    Vec3d at = c.pos().add(0, 1, 0);
                    Fx.p(c.w(), ParticleTypes.SQUID_INK, at, 80, 0.5, 0.15);
                    Fx.p(c.w(), ParticleTypes.LARGE_SMOKE, at, 40, 0.6, 0.05);
                    Fx.sphereVel(c.w(), Fx.dust(shadow, 1.5f), at, 1.5, 80, -0.3);
                    Fx.sound(c.w(), at, SoundEvents.ENTITY_ILLUSIONER_MIRROR_MOVE, 1f, 0.6f);
                    return true;
                })
                .secondary("Shadow Strike", "Teleport behind your target and strike from the dark.", 100, c -> {
                    LivingEntity target = Targets.lookEntity(c, c.r(20));
                    if (target == null) return false;
                    Vec3d dir = target.getEntityPos().subtract(c.pos());
                    dir = new Vec3d(dir.x, 0, dir.z);
                    if (dir.lengthSquared() < 1e-4) dir = new Vec3d(1, 0, 0);
                    dir = dir.normalize();
                    Vec3d behind = Targets.safeSpot(c, target.getEntityPos().add(dir.multiply(target.getWidth() / 2 + 1.0)));
                    if (behind == null) behind = Targets.safeSpot(c, target.getEntityPos().subtract(dir.multiply(target.getWidth() / 2 + 1.0)));
                    if (behind == null) return false;
                    Vec3d from = c.pos();
                    Fx.line(c.w(), ParticleTypes.SQUID_INK, from.add(0, 1, 0), behind.add(0, 1, 0), 0.4, 1, 0.1);
                    Fx.p(c.w(), ParticleTypes.LARGE_SMOKE, from.add(0, 1, 0), 30, 0.4, 0.02);
                    Vec3d face = target.getEntityPos().subtract(behind);
                    float yaw = (float) (Math.toDegrees(Math.atan2(face.z, face.x)) - 90.0);
                    Targets.teleport(c, behind, yaw, 10f);
                    Targets.hit(c, target, c.dmg(9));
                    target.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 60, 0));
                    target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1));
                    Vec3d mid = target.getEntityPos().add(0, target.getHeight() / 2, 0);
                    Fx.p(c.w(), ParticleTypes.SWEEP_ATTACK, mid, 3, 0.4, 0);
                    Fx.p(c.w(), Fx.dust(shadow, 1.4f), mid, 40, 0.4, 0);
                    Fx.p(c.w(), ParticleTypes.CRIT, mid, 30, 0.3, 0.4);
                    Fx.sound(c.w(), behind, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1f, 0.7f);
                    Fx.sound(c.w(), behind, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 0.6f, 0.5f);
                    return true;
                });

        // ------------------------------------------------------------- TIDECALLER
        int tide = 0x2E86FF;
        Powers.add(new Power("tide", "Tidecaller", tide, Tier.ADEPT, "The ocean fights for you."))
                .primary("Ocean's Blessing", "Breathe and swim like a sea creature, and see underwater.", 600, c -> {
                    PowerManager.effectLasts(c.dur(1200));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING, c.dur(3600), 0));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.DOLPHINS_GRACE, c.dur(1200), 0));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.CONDUIT_POWER, c.dur(1200), 0));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, c.dur(1200), 0));
                    Scheduler.repeat(c.p(), 30, age -> {
                        Vec3d at = c.p().getEntityPos();
                        Fx.spiral(c.w(), Fx.dust(tide, 1.3f), at, 1.0, 2.4, 2, 24, age * 0.35);
                        Fx.p(c.w(), ParticleTypes.NAUTILUS, at.add(0, 1.2, 0), 6, 0.6, 0.3);
                        Fx.p(c.w(), ParticleTypes.SPLASH, at.add(0, 2.2, 0), 8, 0.4, 0);
                    });
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_CONDUIT_ACTIVATE, 1f, 1.2f);
                    return true;
                })
                .secondary("Tidal Wave", "Send a crashing wave forward that sweeps enemies away and puts out fires.", 160, c -> {
                    Vec3d dir = new Vec3d(c.look().x, 0, c.look().z);
                    if (dir.lengthSquared() < 1e-4) dir = new Vec3d(0, 0, 1);
                    Vec3d d = dir.normalize();
                    Vec3d side = new Vec3d(-d.z, 0, d.x);
                    Vec3d start = c.pos();
                    double length = c.r(14);
                    int ticks = 16;
                    Set<LivingEntity> hitOnce = new HashSet<>();
                    c.p().extinguish();
                    Fx.sound(c.w(), start, SoundEvents.ENTITY_GENERIC_SPLASH, 1.5f, 0.6f);
                    Scheduler.repeat(c.p(), ticks, age -> {
                        Vec3d front = start.add(d.multiply(1.5 + length * age / ticks));
                        for (double s = -3; s <= 3; s += 0.5) {
                            Vec3d base = Targets.ground(c.w(), front.add(side.multiply(s)));
                            double h = 2.2 - Math.abs(s) * 0.35;
                            for (double y = 0; y <= h; y += 0.4) {
                                Fx.p(c.w(), Fx.dust(y > h - 0.5 ? 0xDFF6FF : tide, 1.6f), base.add(0, y, 0), 1, 0.05, 0);
                            }
                            Fx.p(c.w(), ParticleTypes.SPLASH, base.add(0, h, 0), 3, 0.2, 0);
                            Fx.p(c.w(), ParticleTypes.FALLING_WATER, base.add(0, h, 0), 1, 0.2, 0);
                            BlockPos bp = BlockPos.ofFloored(base);
                            for (int dy = 0; dy <= 1; dy++) {
                                BlockState st = c.w().getBlockState(bp.up(dy));
                                if (st.isOf(Blocks.FIRE) || st.isOf(Blocks.SOUL_FIRE)) {
                                    c.w().setBlockState(bp.up(dy), Blocks.AIR.getDefaultState());
                                }
                            }
                        }
                        if (age % 4 == 0) Fx.sound(c.w(), front, SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 0.6f, 0.8f);
                        for (LivingEntity e : Targets.living(c, front, 3.5)) {
                            e.extinguish();
                            if (!(e instanceof MobEntity)) continue;
                            Targets.push(e, d.multiply(0.9).add(0, 0.25, 0));
                            if (Targets.isEnemy(e, c.p()) && hitOnce.add(e)) Targets.hit(c, e, c.dmg(4));
                        }
                    });
                    return true;
                });
    }
}
