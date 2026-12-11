package dev.powerascension.power.list;

import dev.powerascension.power.Ctx;
import dev.powerascension.power.Power;
import dev.powerascension.power.PowerManager;
import dev.powerascension.power.Powers;
import dev.powerascension.power.Tier;
import dev.powerascension.util.Fx;
import dev.powerascension.util.Scheduler;
import dev.powerascension.util.Targets;
import dev.powerascension.util.World2;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Tier 4: very strong, very expensive. Some of these wreck the world. */
public final class LegendaryPowers {

    private LegendaryPowers() {
    }

    /** Shortest distance from point p to segment a-b. */
    private static double distToSegment(Vec3d p, Vec3d a, Vec3d b) {
        Vec3d ab = b.subtract(a);
        double t = p.subtract(a).dotProduct(ab) / Math.max(1e-6, ab.lengthSquared());
        t = Math.max(0, Math.min(1, t));
        return p.distanceTo(a.add(ab.multiply(t)));
    }

    public static void register() {
        // ------------------------------------------------------------- VOID RIFT
        int voidc = 0x9D4EDD;
        Powers.add(new Power("void", "Void Rift", voidc, Tier.LEGENDARY, "Tear a hole in reality. Very destructive!"))
                .primary("Black Hole", "Open a black hole that drags in mobs, items and blocks, then implodes.", 600, c -> {
                    Vec3d center = Targets.lookPoint(c, c.r(32)).add(0, 1.5, 0);
                    int dur = c.dur(120);
                    PowerManager.effectLasts(dur);
                    double pull = c.r(14);
                    Fx.sound(c.w(), center, SoundEvents.BLOCK_END_PORTAL_SPAWN, 1.5f, 0.5f);
                    Fx.sound(c.w(), center, SoundEvents.ENTITY_WARDEN_SONIC_CHARGE, 2f, 0.5f);
                    Scheduler.repeat(c.p(), dur + 1, age -> {
                        double grow = Math.min(1.0, age / 20.0);
                        double eat = 1.0 + grow * 2.0 + 2.0 * age / dur;
                        // the core
                        Fx.sphere(c.w(), Fx.dust(0x050008, 3.5f), center, 0.2 + 1.1 * grow, 40);
                        Fx.p(c.w(), ParticleTypes.SQUID_INK, center, 6, 0.4 * grow, 0.02);
                        // accretion disk
                        for (int k = 0; k < 3; k++) {
                            double rad = (1.8 + k * 0.8) * grow;
                            Fx.ring(c.w(), Fx.fade(0xFF4DF5, 0x3B0764, 1.7f), center, rad, 30 + k * 8, age * 0.25 * (k % 2 == 0 ? 1 : -1));
                        }
                        Fx.ring(c.w(), Fx.dust(0xFFFFFF, 0.8f), center.add(0, 0.05, 0), 1.6 * grow, 24, -age * 0.4);
                        // stuff falling in
                        Fx.sphereVel(c.w(), ParticleTypes.END_ROD, center, pull * 0.6, 12, -0.5);
                        Fx.sphereVel(c.w(), ParticleTypes.REVERSE_PORTAL, center, 3, 20, -0.2);
                        if (age % 20 == 0) Fx.sound(c.w(), center, SoundEvents.BLOCK_BEACON_AMBIENT, 2f, 0.5f);

                        // gravity
                        for (Entity e : c.w().getOtherEntities(c.p(), Box.of(center, pull * 2, pull * 2, pull * 2))) {
                            boolean ok = (e instanceof LivingEntity le && Targets.isValid(le, c.p()) && !(e instanceof MerchantEntity))
                                    || e instanceof ItemEntity;
                            if (!ok) continue;
                            Vec3d to = center.subtract(e.getEntityPos().add(0, e.getHeight() / 2, 0));
                            double dist = to.length();
                            if (dist > pull || dist < 0.3) continue;
                            double strength = 0.10 + 0.30 * (1 - dist / pull);
                            Targets.setVel(e, e.getVelocity().multiply(0.6).add(to.normalize().multiply(strength)));
                            e.fallDistance = 0;
                            if (age % 10 == 0 && dist < 3 && e instanceof LivingEntity hurt) Targets.hit(c, hurt, c.dmg(3));
                        }
                        // devour blocks
                        if (age % 2 == 0 && grow >= 1) {
                            BlockPos cb = BlockPos.ofFloored(center);
                            int r = (int) Math.ceil(eat);
                            for (int i = 0; i < 6; i++) {
                                BlockPos bp = cb.add(Fx.random().nextInt(r * 2 + 1) - r, Fx.random().nextInt(r * 2 + 1) - r, Fx.random().nextInt(r * 2 + 1) - r);
                                if (bp.getSquaredDistance(cb) > eat * eat) continue;
                                BlockState st = c.w().getBlockState(bp);
                                if (World2.wreck(c, bp, 10f, false)) {
                                    Vec3d bv = Vec3d.ofCenter(bp);
                                    Fx.vel(c.w(), Fx.block(st), bv, center.subtract(bv).normalize(), 0.6);
                                }
                            }
                        }
                        // implosion
                        if (age == dur) {
                            Fx.sphereVel(c.w(), Fx.dust(voidc, 3.0f), center, 0.5, 250, 1.4);
                            Fx.sphereVel(c.w(), ParticleTypes.END_ROD, center, 0.5, 200, 1.0);
                            Fx.p(c.w(), ParticleTypes.EXPLOSION_EMITTER, center, 3, 1.5, 0);
                            Fx.p(c.w(), ParticleTypes.SONIC_BOOM, center, 1, 0, 0);
                            Fx.sound(c.w(), center, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 3f, 0.5f);
                            for (LivingEntity e : Targets.enemies(c, center, 7)) Targets.hit(c, e, c.dmg(25));
                            c.w().createExplosion(c.p(), center.x, center.y, center.z, 4.0f + c.level(), World.ExplosionSourceType.TNT);
                        }
                    });
                    return true;
                })
                .secondary("Void Step", "Phase through walls: teleport up to 48 blocks ahead.", 160, c -> {
                    Vec3d dest = null;
                    for (double d = c.r(48); d >= 2; d -= 0.5) {
                        Vec3d spot = Targets.safeSpot(c, c.eye().add(c.look().multiply(d)).subtract(0, 1.2, 0));
                        if (spot != null) {
                            dest = spot;
                            break;
                        }
                    }
                    if (dest == null) return false;
                    Vec3d from = c.pos();
                    Fx.p(c.w(), ParticleTypes.REVERSE_PORTAL, from.add(0, 1, 0), 150, 0.4, 0.3);
                    Fx.sphereVel(c.w(), Fx.dust(voidc, 1.6f), from.add(0, 1, 0), 1.5, 60, -0.3);
                    Fx.line(c.w(), Fx.dust(0x1A0026, 1.2f), from.add(0, 1, 0), dest.add(0, 1, 0), 0.3, 1, 0.05);
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 20, 4, false, false, false));
                    Targets.teleport(c, dest, c.p().getYaw(), c.p().getPitch());
                    Fx.p(c.w(), ParticleTypes.REVERSE_PORTAL, dest.add(0, 1, 0), 150, 0.4, 0.3);
                    Fx.sphereVel(c.w(), Fx.dust(voidc, 1.6f), dest.add(0, 1, 0), 0.2, 60, 0.4);
                    Fx.sound(c.w(), from, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 1f, 0.5f);
                    Fx.sound(c.w(), dest, SoundEvents.BLOCK_RESPAWN_ANCHOR_DEPLETE, 1f, 1.5f);
                    return true;
                });

        // ------------------------------------------------------------- SOLAR
        int solar = 0xFFE45C;
        Powers.add(new Power("solar", "Solar", solar, Tier.LEGENDARY, "The burning light of the sun. Melts blocks!"))
                .primary("Solar Beam", "Charge up, then fire a huge laser that follows your aim and melts through blocks.", 500, c -> {
                    int charge = 20;
                    int fire = c.dur(40);
                    double length = c.r(48);
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, charge + fire, 1, false, false, false));
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_BEACON_ACTIVATE, 1.5f, 0.6f);
                    Scheduler.repeat(c.p(), charge + fire, age -> {
                        Vec3d eye = c.p().getEyePos();
                        Vec3d look = c.p().getRotationVector();
                        Vec3d hand = eye.add(look.multiply(0.9)).add(0, -0.25, 0);
                        if (age < charge) {
                            Fx.sphereVel(c.w(), ParticleTypes.END_ROD, hand, 2.2 - age * 0.08, 14, -0.12);
                            Fx.sphere(c.w(), Fx.dust(solar, 1.2f), hand, 0.15 + age * 0.02, 20);
                            if (age % 5 == 0) Fx.sound(c.w(), hand, SoundEvents.BLOCK_BEACON_POWER_SELECT, 0.8f, 0.8f + age * 0.06f);
                            return;
                        }
                        int beamAge = age - charge;
                        // melt along the path until something too tough
                        Vec3d end = eye.add(look.multiply(length));
                        int melted = 0;
                        for (double t = 1.2; t <= length; t += 0.5) {
                            Vec3d pt = eye.add(look.multiply(t));
                            BlockPos bp = BlockPos.ofFloored(pt);
                            BlockState st = c.w().getBlockState(bp);
                            if (st.isAir()) continue;
                            if (World2.protectedBlock(c, bp, st, 30f)) {
                                end = pt;
                                break;
                            }
                            if (melted < 14) {
                                World2.wreck(c, bp, 30f, false);
                                melted++;
                                if (Fx.random().nextFloat() < 0.15f) Fx.p(c.w(), ParticleTypes.LAVA, pt, 1, 0.1, 0);
                            } else {
                                end = pt;
                                break;
                            }
                        }
                        // the beam
                        Fx.line(c.w(), Fx.dust(0xFFFFF0, 2.6f), hand, end, 0.35, 1, 0.02);
                        Fx.line(c.w(), Fx.dust(solar, 3.2f), hand, end, 0.7, 1, 0.15);
                        Fx.helix(c.w(), Fx.dust(0xFF9A00, 1.3f), hand, end, 0.55, 0.35, beamAge * 0.6, 0.3);
                        Fx.helix(c.w(), ParticleTypes.END_ROD, hand, end, 0.55, 0.35, beamAge * 0.6 + Math.PI, 0.6);
                        Fx.p(c.w(), ParticleTypes.FLAME, end, 15, 0.4, 0.08);
                        Fx.p(c.w(), ParticleTypes.END_ROD, end, 6, 0.3, 0.2);
                        if (beamAge % 8 == 0) Fx.sound(c.w(), eye, SoundEvents.ENTITY_GUARDIAN_ATTACK, 1.2f, 1.6f);
                        if (beamAge % 4 == 0) {
                            Box sweep = new Box(hand, end).expand(2);
                            final Vec3d a = hand, b = end;
                            for (LivingEntity e : c.w().getEntitiesByClass(LivingEntity.class, sweep, x -> Targets.isValid(x, c.p()))) {
                                if (distToSegment(e.getEntityPos().add(0, e.getHeight() / 2, 0), a, b) <= 1.6 + e.getWidth() / 2) {
                                    Targets.hit(c, e, c.dmg(6));
                                    e.setOnFireFor(5);
                                }
                            }
                        }
                    });
                    return true;
                })
                .secondary("Sunflare", "A blinding flash: enemies are blinded and marked, undead burst into flames.", 400, c -> {
                    Vec3d at = c.chest();
                    double r = c.r(24);
                    Fx.sphereVel(c.w(), ParticleTypes.END_ROD, at, 0.5, 300, 1.2);
                    Fx.sphereVel(c.w(), Fx.dust(solar, 3.0f), at, 0.5, 200, 1.0);
                    Fx.shockwave(c.p(), c.w(), Fx.dust(0xFFFFFF, 3.0f), c.pos().add(0, 0.3, 0), r, 12, 120);
                    Fx.sound(c.w(), at, SoundEvents.BLOCK_BEACON_ACTIVATE, 2f, 2f);
                    Fx.sound(c.w(), at, SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 2f, 0.7f);
                    for (LivingEntity e : Targets.enemies(c, at, r)) {
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, c.dur(120), 0));
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, c.dur(300), 0));
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, c.dur(200), 1));
                        if (e.getType().isIn(EntityTypeTags.UNDEAD)) {
                            Targets.hit(c, e, c.dmg(12));
                            e.setOnFireFor(10);
                            Fx.column(c.w(), ParticleTypes.FLAME, e.getEntityPos(), 2.5, 0.5, 30);
                        } else {
                            Targets.hit(c, e, c.dmg(4));
                        }
                    }
                    return true;
                });

        // ------------------------------------------------------------- PHOENIX
        int phoenix = 0xFF6A00;
        Powers.add(new Power("phoenix", "Phoenix", phoenix, Tier.LEGENDARY, "Wings of fire and life after death."))
                .primary("Wings of Fire", "Grow burning wings and fly freely for a while.", 900, c -> {
                    int dur = c.dur(400);
                    PowerManager.effectLasts(dur);
                    PowerManager.startFlight(c.p(), dur);
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, dur + 200, 0));
                    Targets.setVel(c.p(), new Vec3d(0, 0.8, 0));
                    Fx.sphereVel(c.w(), ParticleTypes.FLAME, c.chest(), 0.3, 150, 0.5);
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_BLAZE_SHOOT, 1.5f, 0.5f);
                    Fx.sound(c.w(), c.pos(), SoundEvents.ITEM_ELYTRA_FLYING, 0.6f, 1.2f);
                    Scheduler.run(c.p(), age -> {
                        if (!PowerManager.isFlying(c.p())) return true;
                        if (age % 2 == 0) {
                            double flap = Math.sin(age * 0.35) * 0.5;
                            Fx.wings(c.w(), ParticleTypes.FLAME, c.p(), 2.2, flap);
                            Fx.wings(c.w(), Fx.fade(0xFFD000, 0xFF2200, 1.2f), c.p(), 2.0, flap);
                        }
                        Fx.p(c.w(), ParticleTypes.FLAME, c.p().getEntityPos(), 2, 0.15, 0.01);
                        return age > 20 * 120;
                    });
                    return true;
                })
                .secondary("Rebirth", "For a minute, if you would die you burst back to life in a fire nova.", 1800, c -> {
                    int dur = c.dur(1200);
                    PowerManager.effectLasts(dur);
                    PowerManager.startRebirth(c.p(), dur);
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE, 1.5f, 0.8f);
                    Fx.p(c.w(), ParticleTypes.TOTEM_OF_UNDYING, c.chest(), 60, 0.4, 0.5);
                    Scheduler.run(c.p(), age -> {
                        if (!PowerManager.hasRebirth(c.p())) return true;
                        Vec3d at = c.p().getEntityPos().add(0, 1, 0);
                        double a = age * 0.25;
                        for (int i = 0; i < 3; i++) {
                            double ang = a + i * Math.PI * 2 / 3;
                            Fx.p(c.w(), ParticleTypes.FLAME, at.add(Math.cos(ang) * 0.9, Math.sin(age * 0.1 + i) * 0.5, Math.sin(ang) * 0.9), 1, 0, 0);
                        }
                        if (age < 30) Fx.spiral(c.w(), Fx.dust(phoenix, 1.4f), c.p().getEntityPos(), 1.2, 2.5, 2, 30, age * 0.4);
                        return false;
                    });
                    c.p().sendMessage(net.minecraft.text.Text.literal("Rebirth is ready. Death will not hold you.").withColor(phoenix), false);
                    return true;
                });

        // ------------------------------------------------------------- CHRONOS
        int chronos = 0x48F0C8;
        Powers.add(new Power("chronos", "Chronos", chronos, Tier.LEGENDARY, "Master of time."))
                .primary("Time Stop", "Freeze every enemy and arrow around you in time.", 700, c -> {
                    double r = c.r(20);
                    int dur = c.dur(120);
                    PowerManager.effectLasts(dur);
                    List<LivingEntity> foes = Targets.enemies(c, c.pos(), r);
                    List<ProjectileEntity> shots = c.w().getEntitiesByClass(ProjectileEntity.class, Box.of(c.pos(), r * 2, r * 2, r * 2),
                            pr -> pr.getOwner() != c.p());
                    Map<Entity, Vec3d> pin = new HashMap<>();
                    Map<ProjectileEntity, Vec3d> savedVel = new HashMap<>();
                    for (LivingEntity e : foes) {
                        pin.put(e, e.getEntityPos());
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, dur, 9, false, false, true));
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, dur, 9, false, false, true));
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, dur, 4, false, false, true));
                    }
                    for (ProjectileEntity pr : shots) {
                        pin.put(pr, pr.getEntityPos());
                        savedVel.put(pr, pr.getVelocity());
                        pr.setNoGravity(true);
                    }
                    Vec3d at = c.chest();
                    Fx.sphereVel(c.w(), Fx.dust(chronos, 2.0f), at, 0.5, 200, 1.0);
                    Fx.shockwave(c.p(), c.w(), Fx.dust(0xFFD86B, 2.0f), c.pos().add(0, 0.5, 0), r, 10, 100);
                    Fx.sound(c.w(), at, SoundEvents.BLOCK_BELL_USE, 2f, 0.5f);
                    Fx.sound(c.w(), at, SoundEvents.BLOCK_BEACON_DEACTIVATE, 2f, 0.5f);
                    Scheduler.repeat(c.p(), dur, age -> {
                        for (Map.Entry<Entity, Vec3d> en : pin.entrySet()) {
                            Entity e = en.getKey();
                            if (!e.isAlive()) continue;
                            e.setVelocity(Vec3d.ZERO);
                            e.setPosition(en.getValue());
                            e.velocityDirty = true;
                            if (e instanceof MobEntity m) m.getNavigation().stop();
                            if (e instanceof CreeperEntity cr) cr.setFuseSpeed(-1);
                            if (age % 3 == 0) {
                                Vec3d mid = e.getEntityPos().add(0, e.getHeight() / 2, 0);
                                double rad = Math.max(0.6, e.getWidth());
                                Fx.ring(c.w(), Fx.dust(0xFFD86B, 0.9f), mid, rad, 16, age * 0.05);
                                // clock hand
                                double ang = age * 0.1;
                                Fx.line(c.w(), Fx.dust(chronos, 0.7f), mid, mid.add(Math.cos(ang) * rad, 0, Math.sin(ang) * rad), 0.2, 1, 0);
                            }
                        }
                        if (age % 10 == 0) Fx.sound(c.w(), c.p().getEntityPos(), SoundEvents.BLOCK_COMPARATOR_CLICK, 1f, 0.5f);
                        if (age == dur - 1) {
                            for (Map.Entry<ProjectileEntity, Vec3d> sv : savedVel.entrySet()) {
                                ProjectileEntity pr = sv.getKey();
                                if (!pr.isAlive()) continue;
                                pr.setNoGravity(false);
                                pr.setVelocity(sv.getValue());
                                pr.velocityDirty = true;
                            }
                            Fx.sound(c.w(), c.p().getEntityPos(), SoundEvents.BLOCK_BELL_RESONATE, 1.5f, 1.2f);
                        }
                    });
                    c.p().sendMessage(net.minecraft.text.Text.literal("Time stops. (" + foes.size() + " frozen)").withColor(chronos), true);
                    return true;
                })
                .secondary("Haste of Ages", "Move, mine and fight at unnatural speed.", 900, c -> {
                    int dur = c.dur(400);
                    PowerManager.effectLasts(dur);
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, dur, 2));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, dur, 2));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, dur, 1));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, dur, 1));
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_BELL_USE, 1.2f, 2f);
                    Scheduler.repeat(c.p(), 40, age -> {
                        Vec3d p0 = c.p().getEntityPos();
                        Fx.spiral(c.w(), Fx.dust(chronos, 1.3f), p0, 1.0, 2.4, 3, 30, age * 0.6);
                        Fx.spiral(c.w(), Fx.dust(0xFFD86B, 1.0f), p0, 1.0, 2.4, 3, 30, -age * 0.6);
                    });
                    Scheduler.repeat(c.p(), dur, age -> {
                        if (age % 2 == 0) Fx.p(c.w(), Fx.dust(chronos, 0.8f), c.p().getEntityPos().add(0, 0.2, 0), 2, 0.2, 0);
                    });
                    return true;
                });

        // ------------------------------------------------------------- TITAN
        int titan = 0xD4A017;
        Powers.add(new Power("titan", "Titan", titan, Tier.LEGENDARY, "Grow into a giant."))
                .primary("Titan Form", "Grow huge: more hearts, more damage, longer reach, climb blocks.", 1200, c -> {
                    if (PowerManager.isTitan(c.p())) return false;
                    int dur = c.dur(500);
                    PowerManager.effectLasts(dur);
                    PowerManager.startTitan(c.p(), dur, 1.5 + 0.15 * (c.level() - 1));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, dur, 0));
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_RAVAGER_ROAR, 1.5f, 0.5f);
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_ANVIL_LAND, 1f, 0.3f);
                    Scheduler.repeat(c.p(), 30, age -> {
                        Vec3d at = c.p().getEntityPos();
                        Fx.spiral(c.w(), Fx.dust(titan, 2.0f), at, 1.5 + age * 0.05, 2 + age * 0.15, 2, 40, age * 0.3);
                        Fx.ring(c.w(), Fx.dust(0xFFF1B0, 1.5f), at.add(0, 0.1, 0), 1 + age * 0.15, 30, 0);
                    });
                    Scheduler.run(c.p(), age -> {
                        if (!PowerManager.isTitan(c.p())) return true;
                        if (age % 10 == 0 && c.p().isOnGround() && c.p().getVelocity().horizontalLengthSquared() > 0.003) {
                            BlockState gs = c.w().getBlockState(c.p().getBlockPos().down());
                            if (!gs.isAir()) Fx.p(c.w(), Fx.block(gs), c.p().getEntityPos(), 20, 0.8, 0.05, 0.8, 0.1);
                        }
                        return age > 20 * 120;
                    });
                    return true;
                })
                .secondary("Titan Stomp", "Stomp with crushing force. Much stronger in Titan Form.", 200, c -> {
                    boolean big = PowerManager.isTitan(c.p());
                    double r = c.r(8) * (big ? 1.5 : 1.0);
                    float dmg = c.dmg(12) * (big ? 1.5f : 1.0f);
                    Vec3d at = c.pos();
                    BlockState gs = c.w().getBlockState(c.p().getBlockPos().down());
                    if (gs.isAir()) gs = Blocks.STONE.getDefaultState();
                    Fx.shockwave(c.p(), c.w(), Fx.block(gs), at.add(0, 0.2, 0), r, 8, 100);
                    Fx.shockwave(c.p(), c.w(), Fx.dust(titan, 2.2f), at.add(0, 0.5, 0), r, 8, 70);
                    Fx.ringOut(c.w(), ParticleTypes.EXPLOSION, at.add(0, 0.3, 0), 1.5, 10, 0.5);
                    Fx.p(c.w(), Fx.block(gs), at, 150, r * 0.3, 0.3, r * 0.3, 0.4);
                    Fx.sound(c.w(), at, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.2f, 0.5f);
                    Fx.sound(c.w(), at, SoundEvents.ENTITY_IRON_GOLEM_ATTACK, 1.5f, 0.4f);
                    for (LivingEntity e : Targets.enemies(c, at, r)) {
                        Targets.hit(c, e, dmg);
                        Targets.knockFrom(e, at, 1.2, 1.0);
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 2));
                    }
                    return true;
                });
    }
}
