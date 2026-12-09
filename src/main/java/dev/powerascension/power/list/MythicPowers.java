package dev.powerascension.power.list;

import dev.powerascension.power.Ctx;
import dev.powerascension.power.Power;
import dev.powerascension.power.PowerManager;
import dev.powerascension.power.Powers;
import dev.powerascension.power.Tier;
import dev.powerascension.util.Fx;
import dev.powerascension.util.Scheduler;
import dev.powerascension.util.Targets;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Tier 5: the ultimate powers. Insanely expensive, insanely strong. */
public final class MythicPowers {

    private MythicPowers() {
    }

    /** Rainbow color from a 0..1 hue. */
    private static int rainbow(double hue) {
        return MathHelper.hsvToRgb((float) (hue - Math.floor(hue)), 0.85f, 1.0f);
    }

    public static void register() {
        // ------------------------------------------------------------- SUPERNOVA
        int nova = 0xFF2BD6;
        Powers.add(new Power("supernova", "Supernova", nova, Tier.MYTHIC, "Become a dying star. Extremely destructive!"))
                .primary("Supernova", "Gather the power of a star, then explode. You are shielded from the blast.", 2400, c -> {
                    int charge = 60;
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, charge + 60, 4, false, false, true));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, charge + 400, 0, false, false, true));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, charge, 3, false, false, false));
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_WARDEN_SONIC_CHARGE, 3f, 0.5f);
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_BEACON_ACTIVATE, 3f, 0.5f);
                    Vec3d[] center = {c.pos().add(0, 1, 0)};
                    double r = c.r(24);
                    Scheduler.repeat(c.p(), charge + 36, age -> {
                        if (age < charge) {
                            Vec3d at = c.p().getEntityPos().add(0, 1, 0);
                            center[0] = at;
                            double f = age / (double) charge;
                            Fx.sphereVel(c.w(), Fx.dust(rainbow(age * 0.03), 2.2f), at, 7 - 5.5 * f, 50, -0.45);
                            Fx.spiral(c.w(), ParticleTypes.END_ROD, c.p().getEntityPos(), 2.2 - 1.6 * f, 3, 3, 30, age * 0.5);
                            Fx.spiral(c.w(), Fx.dust(0xFFFFFF, 1.2f), c.p().getEntityPos(), 2.2 - 1.6 * f, 3, 3, 30, age * 0.5 + Math.PI);
                            Fx.p(c.w(), ParticleTypes.ELECTRIC_SPARK, at, 8, 0.6, 0.3);
                            Fx.sphere(c.w(), Fx.dust(0xFFFFFF, 2.5f), at, 0.2 + f * 0.8, 30);
                            if (age % 10 == 0) Fx.sound(c.w(), at, SoundEvents.BLOCK_BEACON_POWER_SELECT, 2f, 0.6f + (float) f);
                            return;
                        }
                        Vec3d at = center[0];
                        if (age == charge) {
                            Fx.p(c.w(), ParticleTypes.EXPLOSION_EMITTER, at, 10, 4, 0);
                            Fx.sphereVel(c.w(), ParticleTypes.END_ROD, at, 1, 400, 1.6);
                            Fx.sound(c.w(), at, SoundEvents.ENTITY_GENERIC_EXPLODE, 5f, 0.4f);
                            Fx.sound(c.w(), at, SoundEvents.ENTITY_WITHER_BREAK_BLOCK, 3f, 0.5f);
                            Fx.sound(c.w(), at, SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 4f, 0.5f);
                            for (LivingEntity e : Targets.enemies(c, at, r)) {
                                Targets.hit(c, e, c.dmg(60));
                                e.setOnFireFor(10);
                                Targets.knockFrom(e, at, 3.0, 1.2);
                            }
                            c.w().createExplosion(c.p(), at.x, at.y, at.z, 7.0f + c.level() * 1.4f, true, World.ExplosionSourceType.TNT);
                            return;
                        }
                        double shell = (age - charge) * 1.3;
                        Fx.sphere(c.w(), Fx.dust(rainbow((age - charge) * 0.06), 3.5f), at, shell, 160);
                        if ((age - charge) % 3 == 0) Fx.ring(c.w(), Fx.dust(0xFFFFFF, 3.0f), at, shell * 1.2, 100, 0);
                    });
                    return true;
                })
                .secondary("Star Shield", "Orbiting stars shield you, burn nearby enemies and destroy incoming arrows.", 900, c -> {
                    int dur = c.dur(240);
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, dur, 2));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, dur, 0));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, dur, 1));
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 2f, 0.5f);
                    Scheduler.repeat(c.p(), dur, age -> {
                        Vec3d at = c.p().getEntityPos().add(0, 1, 0);
                        for (int i = 0; i < 4; i++) {
                            double a = age * 0.18 + i * Math.PI / 2;
                            Vec3d star = at.add(Math.cos(a) * 1.8, Math.sin(age * 0.1 + i) * 0.6, Math.sin(a) * 1.8);
                            Fx.sphere(c.w(), Fx.dust(rainbow(i * 0.25 + age * 0.01), 1.2f), star, 0.25, 8);
                            Fx.p(c.w(), ParticleTypes.END_ROD, star, 1, 0.02, 0);
                        }
                        for (ProjectileEntity pr : c.w().getEntitiesByClass(ProjectileEntity.class, Box.of(at, 7, 7, 7), x -> x.getOwner() != c.p())) {
                            Fx.p(c.w(), ParticleTypes.POOF, pr.getEntityPos(), 6, 0.1, 0.02);
                            pr.discard();
                        }
                        if (age % 10 == 0) {
                            for (LivingEntity e : Targets.enemies(c, at, 4.5)) {
                                Targets.hit(c, e, c.dmg(6));
                                e.setOnFireFor(3);
                                Targets.knockFrom(e, at, 0.8, 0.3);
                                Fx.line(c.w(), Fx.dust(0xFFFFFF, 1.0f), at, e.getEntityPos().add(0, 1, 0), 0.3, 1, 0);
                            }
                        }
                    });
                    return true;
                });

        // ------------------------------------------------------------- CATACLYSM
        int cata = 0xFF2400;
        Powers.add(new Power("cataclysm", "Cataclysm", cata, Tier.MYTHIC, "Rain fire from the sky. Extremely destructive!"))
                .primary("Meteor Storm", "Call down a storm of exploding meteors where you aim.", 1800, c -> {
                    Vec3d target = Targets.lookPoint(c, c.r(64));
                    int meteors = 8 + 2 * c.level();
                    int span = 160;
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 2f, 0.5f);
                    for (int i = 0; i < meteors; i++) {
                        int delay = (int) (i * (span / (double) meteors)) + Fx.random().nextInt(6);
                        double a = Fx.random().nextDouble() * Math.PI * 2;
                        double rr = Math.sqrt(Fx.random().nextDouble()) * c.r(12);
                        Vec3d impact = Targets.ground(c.w(), target.add(Math.cos(a) * rr, 0, Math.sin(a) * rr));
                        Vec3d start = impact.add(Fx.rand(-14, 14), 45, Fx.rand(-14, 14));
                        int fall = 22;
                        Scheduler.run(c.p(), age -> {
                            if (age < delay) return false;
                            int t = age - delay;
                            if (t == 0) Fx.sound(c.w(), start, SoundEvents.ENTITY_BLAZE_SHOOT, 3f, 0.4f);
                            Vec3d pos = start.lerp(impact, Math.min(1.0, t / (double) fall));
                            Vec3d prev = start.lerp(impact, Math.max(0, (t - 1) / (double) fall));
                            Fx.sphere(c.w(), Fx.dust(0xFF5A00, 3.5f), pos, 1.3, 26);
                            Fx.sphere(c.w(), Fx.dust(0xFFE070, 2.0f), pos, 0.7, 14);
                            Fx.line(c.w(), ParticleTypes.FLAME, prev, pos, 0.4, 3, 0.4);
                            Fx.line(c.w(), ParticleTypes.LARGE_SMOKE, prev, pos, 0.8, 1, 0.5);
                            Fx.p(c.w(), ParticleTypes.LAVA, pos, 2, 0.4, 0);
                            if (t >= fall) {
                                Fx.p(c.w(), ParticleTypes.EXPLOSION_EMITTER, impact, 1, 0, 0);
                                Fx.p(c.w(), ParticleTypes.LAVA, impact, 30, 1.5, 0.5);
                                Fx.ringOut(c.w(), ParticleTypes.FLAME, impact.add(0, 0.3, 0), 1, 40, 0.5);
                                for (LivingEntity e : Targets.enemies(c, impact, 4)) Targets.hit(c, e, c.dmg(14));
                                c.w().createExplosion(c.p(), impact.x, impact.y, impact.z, 3.5f + c.level() * 0.4f, true, World.ExplosionSourceType.TNT);
                                return true;
                            }
                            return false;
                        });
                    }
                    return true;
                })
                .secondary("Earth Rend", "Split the ground: a line of explosions races forward.", 900, c -> {
                    Vec3d flat = new Vec3d(c.look().x, 0, c.look().z);
                    if (flat.lengthSquared() < 1e-4) flat = new Vec3d(0, 0, 1);
                    Vec3d d = flat.normalize();
                    Vec3d start = c.pos();
                    int blasts = 12 + 2 * c.level();
                    Fx.sound(c.w(), start, SoundEvents.ENTITY_RAVAGER_ROAR, 2f, 0.4f);
                    Scheduler.repeat(c.p(), blasts * 2, age -> {
                        Vec3d probe = start.add(d.multiply(5 + (age / 2) * 2.5));
                        Vec3d at = Targets.ground(c.w(), probe);
                        if (age % 2 == 1) {
                            Fx.column(c.w(), ParticleTypes.FLAME, at, 4, 1.0, 30);
                            Fx.column(c.w(), Fx.dust(cata, 2.5f), at, 5, 1.2, 20);
                            return;
                        }
                        Fx.p(c.w(), ParticleTypes.LAVA, at, 12, 0.8, 0.3);
                        for (LivingEntity e : Targets.enemies(c, at, 3.5)) Targets.hit(c, e, c.dmg(10));
                        c.w().createExplosion(c.p(), at.x, at.y, at.z, 3.0f, World.ExplosionSourceType.TNT);
                    });
                    return true;
                });

        // ------------------------------------------------------------- ASCENDANT
        int asc = 0xFFE9A0;
        Powers.add(new Power("ascendant", "Ascendant", asc, Tier.MYTHIC, "Become a god for a little while."))
                .primary("Ascension", "Descend in a pillar of light: fly, and gain godlike strength and protection.", 3600, c -> {
                    int dur = c.dur(600);
                    PowerManager.startFlight(c.p(), dur);
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, dur, 2));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, dur, 2));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, dur, 2));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, dur, 1));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, dur, 0));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, dur, 1));
                    c.p().setHealth(c.p().getMaxHealth());
                    Vec3d base = c.pos();
                    Fx.sound(c.w(), base, SoundEvents.BLOCK_BEACON_ACTIVATE, 3f, 0.8f);
                    Fx.sound(c.w(), base, SoundEvents.ITEM_TOTEM_USE, 2f, 0.6f);
                    Scheduler.repeat(c.p(), 30, age -> {
                        double top = 40 - age * 1.3;
                        Fx.column(c.w(), ParticleTypes.END_ROD, base.add(0, Math.max(0, top), 0), 40 - Math.max(0, top), 1.0, 40);
                        Fx.column(c.w(), Fx.dust(asc, 3.0f), base, 30, 1.4, 40);
                        if (age == 20) {
                            Fx.p(c.w(), ParticleTypes.TOTEM_OF_UNDYING, base.add(0, 1, 0), 300, 1.0, 1.0);
                            Fx.sphereVel(c.w(), Fx.dust(0xFFFFFF, 3.0f), base.add(0, 1, 0), 0.5, 200, 1.0);
                        }
                    });
                    Scheduler.run(c.p(), age -> {
                        if (!PowerManager.isFlying(c.p())) return true;
                        Vec3d head = c.p().getEntityPos().add(0, c.p().getHeight() + 0.35, 0);
                        Fx.ring(c.w(), Fx.dust(0xFFD700, 0.8f), head, 0.4, 14, age * 0.2);
                        if (age % 2 == 0) {
                            double flap = Math.sin(age * 0.25) * 0.4;
                            Fx.wings(c.w(), Fx.dust(0xFFFFFF, 1.3f), c.p(), 2.6, flap);
                            Fx.wings(c.w(), Fx.dust(asc, 1.0f), c.p(), 2.4, flap);
                        }
                        if (age % 6 == 0) Fx.p(c.w(), ParticleTypes.END_ROD, c.p().getEntityPos().add(0, 1, 0), 2, 0.5, 0.02);
                        return age > 20 * 300;
                    });
                    return true;
                })
                .secondary("Judgment", "Smite every monster for a huge distance around you.", 1200, c -> {
                    List<LivingEntity> foes = new ArrayList<>(Targets.enemies(c, c.pos(), c.r(48)));
                    if (foes.isEmpty()) {
                        c.p().sendMessage(net.minecraft.text.Text.literal("No monsters to judge."), true);
                        return false;
                    }
                    foes.sort(Comparator.comparingDouble(e -> e.squaredDistanceTo(c.p())));
                    List<LivingEntity> targets = foes.subList(0, Math.min(40, foes.size()));
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_BELL_USE, 2f, 0.4f);
                    Fx.sphereVel(c.w(), Fx.dust(asc, 2.5f), c.chest(), 0.5, 150, 1.0);
                    List<LivingEntity> list = new ArrayList<>(targets);
                    Scheduler.repeat(c.p(), list.size() * 3 + 1, age -> {
                        if (age % 3 != 0) return;
                        int idx = age / 3;
                        if (idx >= list.size()) return;
                        LivingEntity e = list.get(idx);
                        if (!e.isAlive()) return;
                        Vec3d at = e.getEntityPos();
                        dev.powerascension.util.World2.lightning(c, at, true);
                        Fx.column(c.w(), Fx.dust(0xFFD700, 2.5f), at, 10, 0.6, 60);
                        Fx.column(c.w(), ParticleTypes.END_ROD, at, 10, 0.4, 25);
                        Fx.p(c.w(), ParticleTypes.TOTEM_OF_UNDYING, at.add(0, 1, 0), 25, 0.4, 0.4);
                        Targets.hit(c, e, c.dmg(30));
                    });
                    c.p().sendMessage(net.minecraft.text.Text.literal("Judgment falls on " + list.size() + " monsters.").withColor(asc), true);
                    return true;
                });
    }
}
