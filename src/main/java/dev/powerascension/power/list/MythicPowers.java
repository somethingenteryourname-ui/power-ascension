package dev.powerascension.power.list;

import dev.powerascension.fx.Vfx;
import dev.powerascension.power.Ctx;
import dev.powerascension.power.Power;
import dev.powerascension.power.PowerManager;
import dev.powerascension.power.Powers;
import dev.powerascension.power.Tier;
import dev.powerascension.sound.ModSounds;
import dev.powerascension.util.Fx;
import dev.powerascension.util.Scheduler;
import dev.powerascension.util.Targets;
import dev.powerascension.util.World2;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.List;

/**
 * Tier 5: the ultimate powers. Insanely expensive, so they are insanely strong,
 * recharge fast, and use real 3D effects (glowing flares, shockwave rings, light pillars,
 * lightning, wings, flaming meteors) plus custom sounds.
 */
public final class MythicPowers {

    private MythicPowers() {
    }

    private static int rainbow(double hue) {
        return MathHelper.hsvToRgb((float) (hue - Math.floor(hue)), 0.85f, 1.0f);
    }

    // ------------------------------------------------------------------ shared effects

    /** Expanding horizontal shockwave ring (optionally tilted). */
    static DisplayEntity ringWave(Ctx c, Vec3d at, int color, float maxScale, int ticks, Quaternionf tilt) {
        DisplayEntity ring = Vfx.sprite(c.w(), at, Vfx.Sprite.RING, color, DisplayEntity.BillboardMode.FIXED, 0.5f, ticks + 8);
        Vfx.next(c.p(), () -> Vfx.scaleTo(ring, new Vector3f(maxScale), tilt, ticks));
        Scheduler.later(c.p(), 1 + ticks, () -> Vfx.scaleTo(ring, new Vector3f(maxScale * 1.08f), tilt, 6));
        return ring;
    }

    /** A camera-facing flash that blooms, holds, then fades. */
    static DisplayEntity flash(Ctx c, Vec3d at, Vfx.Sprite sprite, int color, float size, int grow, int hold, int shrink) {
        DisplayEntity d = Vfx.glow(c.w(), at, sprite, color, 0.2f, grow + hold + shrink + 4);
        Vfx.pulse(c.p(), d, size, grow, hold, shrink);
        return d;
    }

    /** A vertical beam of light standing on {@code ground}. */
    static DisplayEntity pillar(Ctx c, Vec3d ground, int color, float width, float height, int grow, int hold, int shrink) {
        DisplayEntity d = Vfx.sprite(c.w(), ground, Vfx.Sprite.PILLAR, color, DisplayEntity.BillboardMode.VERTICAL, 0.01f, grow + hold + shrink + 4);
        Vector3f up = new Vector3f(0, height / 2f, 0);
        Vfx.next(c.p(), () -> Vfx.set(d, up, new Quaternionf(), new Vector3f(width, height, width), grow));
        Scheduler.later(c.p(), 1 + grow + hold, () -> Vfx.set(d, up, new Quaternionf(), new Vector3f(0.01f, height, 0.01f), shrink));
        return d;
    }

    /** Chunks of ground that get thrown up, spin, and fall back. */
    static void debris(Ctx c, Vec3d at, int count, double power) {
        BlockState ground = c.w().getBlockState(BlockPos.ofFloored(at).down());
        if (ground.isAir() || !ground.getFluidState().isEmpty()) ground = Blocks.COBBLED_DEEPSLATE.getDefaultState();
        BlockState gs = ground;
        for (int i = 0; i < count; i++) {
            float size = (float) Fx.rand(0.35, 0.9);
            DisplayEntity chunk = Vfx.block(c.w(), at.add(0, 0.5, 0), gs, size, 40);
            Vec3d[] vel = {new Vec3d(Fx.rand(-1, 1) * power * 0.45, Fx.rand(0.6, 1.0) * power, Fx.rand(-1, 1) * power * 0.45)};
            Vec3d[] pos = {at.add(0, 0.5, 0)};
            float spinX = (float) Fx.rand(-0.5, 0.5), spinZ = (float) Fx.rand(-0.5, 0.5);
            Scheduler.repeat(c.p(), 36, age -> {
                if (chunk == null || chunk.isRemoved()) return;
                vel[0] = vel[0].add(0, -0.08, 0).multiply(0.98);
                pos[0] = pos[0].add(vel[0]);
                Vfx.moveTo(chunk, pos[0]);
                if (age % 2 == 0) {
                    Quaternionf rot = new Quaternionf().rotateXYZ(spinX * age, spinX * age * 0.5f, spinZ * age);
                    Vfx.blockTo(chunk, size * (age > 28 ? (36 - age) / 8f : 1f), rot, 2);
                }
            });
        }
    }

    private static Quaternionf tilt(double xDeg, double zDeg) {
        return new Quaternionf().rotateXYZ((float) Math.toRadians(xDeg), 0, (float) Math.toRadians(zDeg));
    }

    private static Vec3d flatDir(Ctx c) {
        Vec3d f = new Vec3d(c.look().x, 0, c.look().z);
        if (f.lengthSquared() < 1e-4) f = new Vec3d(0, 0, 1);
        return f.normalize();
    }

    // ================================================================== registration

    public static void register() {
        registerSupernova();
        registerCataclysm();
        registerAscendant();
    }

    // ------------------------------------------------------------------ SUPERNOVA
    private static void registerSupernova() {
        int nova = 0xFF2BD6;
        Powers.add(new Power("supernova", "Supernova", nova, Tier.MYTHIC, "Become a dying star. Wipes out everything around you!"))
                .primary("Supernova", "Rise up, charge the power of a star and detonate. Enormous blast, you take no damage.", 600, c -> {
                    int charge = 50;
                    double r = c.r(40);
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, charge + 100, 4, false, false, true));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 1200, 0, false, false, true));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, charge, 0, false, false, false));
                    PowerManager.grantBlastImmunity(c.p(), charge + 200);
                    Fx.sound(c.w(), c.pos(), ModSounds.POWER_CHARGE, 4f, 0.8f);
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_BEACON_ACTIVATE, 3f, 0.5f);

                    // charging star: white core, magenta corona, three spinning orbit rings
                    DisplayEntity core = Vfx.glow(c.w(), c.chest(), Vfx.Sprite.FLARE, 0xFFFFFF, 0.5f, charge + 2);
                    DisplayEntity corona = Vfx.glow(c.w(), c.chest(), Vfx.Sprite.SHELL, nova, 0.5f, charge + 2);
                    DisplayEntity[] rings = {
                            Vfx.sprite(c.w(), c.chest(), Vfx.Sprite.RING, 0x40E0FF, DisplayEntity.BillboardMode.FIXED, 7f, charge + 2),
                            Vfx.sprite(c.w(), c.chest(), Vfx.Sprite.RING, nova, DisplayEntity.BillboardMode.FIXED, 7f, charge + 2),
                            Vfx.sprite(c.w(), c.chest(), Vfx.Sprite.RING, 0xFFD24A, DisplayEntity.BillboardMode.FIXED, 7f, charge + 2)};
                    Vfx.next(c.p(), () -> {
                        Vfx.scaleTo(core, 6f, charge);
                        Vfx.scaleTo(corona, 9f, charge);
                    });
                    Vec3d[] center = {c.chest()};

                    Scheduler.repeat(c.p(), charge + 110, age -> {
                        if (age < charge) {
                            double f = age / (double) charge;
                            Vec3d at = c.p().getEntityPos().add(0, 1.0, 0);
                            center[0] = at;
                            Vfx.moveTo(core, at);
                            Vfx.moveTo(corona, at);
                            for (int i = 0; i < 3; i++) {
                                Vfx.moveTo(rings[i], at);
                                if (age % 2 == 0) {
                                    float spin = (float) (age * 0.22 * (i % 2 == 0 ? 1 : -1));
                                    Quaternionf q = new Quaternionf().rotateXYZ((float) Math.toRadians(25 + i * 55), spin, (float) Math.toRadians(i * 40));
                                    Vfx.scaleTo(rings[i], new Vector3f((float) (7 - 4 * f)), q, 2);
                                }
                            }
                            Fx.sphereVel(c.w(), Fx.dust(rainbow(age * 0.03), 2.4f), at, 9 - 7 * f, 40, -0.55);
                            Fx.sphereVel(c.w(), ParticleTypes.END_ROD, at, 7 - 5 * f, 16, -0.4);
                            Fx.p(c.w(), ParticleTypes.ELECTRIC_SPARK, at, 10, 0.8, 0.3);
                            if (age % 10 == 0) Fx.sound(c.w(), at, SoundEvents.BLOCK_BEACON_POWER_SELECT, 3f, 0.6f + (float) f);
                            return;
                        }
                        Vec3d at = center[0];
                        int t = age - charge;
                        if (t == 0) {
                            Vfx.kill(core);
                            Vfx.kill(corona);
                            for (DisplayEntity ring : rings) Vfx.kill(ring);
                            // light
                            flash(c, at, Vfx.Sprite.FLARE, 0xFFFFFF, 70f, 4, 4, 24);
                            flash(c, at, Vfx.Sprite.SHELL, nova, 85f, 22, 4, 14);
                            Scheduler.later(c.p(), 4, () -> flash(c, at, Vfx.Sprite.SHELL, 0x40E0FF, 65f, 20, 3, 12));
                            Scheduler.later(c.p(), 8, () -> flash(c, at, Vfx.Sprite.SHELL, 0xFFD24A, 45f, 18, 3, 10));
                            ringWave(c, at, 0xFFFFFF, 150f, 30, new Quaternionf());
                            ringWave(c, at, nova, 110f, 26, tilt(35, 10));
                            ringWave(c, at, 0x40E0FF, 110f, 26, tilt(-35, -10));
                            Fx.p(c.w(), ParticleTypes.EXPLOSION_EMITTER, at, 14, 5, 0);
                            Fx.sphereVel(c.w(), ParticleTypes.END_ROD, at, 1, 500, 2.2);
                            Fx.sphereVel(c.w(), ParticleTypes.FLAME, at, 1, 300, 1.6);
                            Fx.sound(c.w(), at, ModSounds.SUPERNOVA_BLAST, 10f, 0.9f);
                            Fx.sound(c.w(), at, SoundEvents.ENTITY_GENERIC_EXPLODE, 8f, 0.4f);
                            Fx.sound(c.w(), at, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 8f, 0.5f);
                            // damage
                            for (LivingEntity e : Targets.enemies(c, at, r)) {
                                Targets.hit(c, e, c.dmg(150));
                                e.setOnFireFor(15);
                                Targets.knockFrom(e, at, 4.0, 1.6);
                            }
                            c.w().createExplosion(c.p(), at.x, at.y, at.z, 10.0f + c.level() * 1.5f, true, World.ExplosionSourceType.TNT);
                            c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 240, 0, false, false, true));
                        }
                        if (t <= 4) {
                            Targets.setVel(c.p(), Vec3d.ZERO);
                            c.p().fallDistance = 0;
                        }
                        // ring of secondary blasts carves a crater
                        if (t >= 3 && t <= 14) {
                            double a = t * (Math.PI * 2 / 12);
                            double rr = 13 + c.level() * 1.5;
                            Vec3d b = at.add(Math.cos(a) * rr, -2, Math.sin(a) * rr);
                            c.w().createExplosion(c.p(), b.x, b.y, b.z, 6.0f, true, World.ExplosionSourceType.TNT);
                        }
                        // stellar remnant keeps burning the area
                        if (t == 20) {
                            flash(c, at, Vfx.Sprite.FLARE, 0xFFC44A, 10f, 10, 70, 15);
                            flash(c, at, Vfx.Sprite.STAR, 0xFFFFFF, 16f, 10, 70, 15);
                        }
                        if (t > 20 && t % 10 == 0 && t < 105) {
                            for (LivingEntity e : Targets.enemies(c, at, c.r(16))) {
                                Targets.hit(c, e, c.dmg(25));
                                e.setOnFireFor(6);
                                Fx.line(c.w(), Fx.dust(0xFFD24A, 1.5f), at, e.getEntityPos().add(0, 1, 0), 0.4, 1, 0.05);
                            }
                            if (t % 20 == 0) ringWave(c, at, 0xFFC44A, 30f, 12, new Quaternionf());
                            Fx.sound(c.w(), at, SoundEvents.BLOCK_BEACON_AMBIENT, 3f, 0.5f);
                        }
                    });
                    return true;
                })
                .secondary("Star Aegis", "A star-shield bubble: massive protection, orbiting stars fire beams and reflect arrows.", 400, c -> {
                    int dur = c.dur(400);
                    PowerManager.effectLasts(dur);
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, dur, 3));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, dur, 2));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, dur, 0));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, dur, 4));
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 3f, 0.5f);
                    Fx.sound(c.w(), c.pos(), ModSounds.POWER_CHARGE, 1.5f, 1.6f);
                    DisplayEntity bubble = Vfx.glow(c.w(), c.chest(), Vfx.Sprite.SHELL, 0x7FE8FF, 0.3f, dur + 6);
                    Vfx.next(c.p(), () -> Vfx.scaleTo(bubble, 5.5f, 8));
                    int count = 6;
                    DisplayEntity[] stars = new DisplayEntity[count];
                    for (int i = 0; i < count; i++) {
                        stars[i] = Vfx.glow(c.w(), c.chest(), Vfx.Sprite.STAR, rainbow(i / (double) count), 1.4f, dur + 6);
                    }
                    Scheduler.repeat(c.p(), dur, age -> {
                        Vec3d at = c.p().getEntityPos().add(0, 1, 0);
                        Vfx.moveTo(bubble, at);
                        for (int i = 0; i < count; i++) {
                            double a = age * 0.16 + i * Math.PI * 2 / count;
                            double incl = Math.toRadians(-30 + 60 * (i % 3) / 2.0);
                            Vec3d off = new Vec3d(Math.cos(a) * 3.2, Math.sin(a) * Math.sin(incl) * 3.2, Math.sin(a) * Math.cos(incl) * 3.2);
                            Vfx.moveTo(stars[i], at.add(off));
                        }
                        // reflect incoming projectiles
                        for (ProjectileEntity pr : c.w().getEntitiesByClass(ProjectileEntity.class, Box.of(at, 11, 11, 11), x -> x.getOwner() != c.p())) {
                            Vec3d v = pr.getVelocity();
                            if (v.dotProduct(at.subtract(pr.getEntityPos())) > 0) {
                                Targets.setVel(pr, v.multiply(-1.3));
                                Fx.p(c.w(), ParticleTypes.END_ROD, pr.getEntityPos(), 8, 0.1, 0.1);
                            }
                        }
                        // star beams
                        if (age % 8 == 0) {
                            List<LivingEntity> foes = new ArrayList<>(Targets.enemies(c, at, c.r(16)));
                            foes.sort(Comparator.comparingDouble(e -> e.squaredDistanceTo(c.p())));
                            for (int i = 0; i < Math.min(3, foes.size()); i++) {
                                LivingEntity e = foes.get(i);
                                Vec3d from = stars[(age / 8 + i) % count] != null ? stars[(age / 8 + i) % count].getEntityPos() : at;
                                Vec3d hitAt = e.getEntityPos().add(0, e.getHeight() / 2, 0);
                                Fx.line(c.w(), Fx.dust(0xFFFFFF, 1.2f), from, hitAt, 0.25, 1, 0.02);
                                Fx.line(c.w(), Fx.dust(rainbow(age * 0.02 + i * 0.3), 2.0f), from, hitAt, 0.5, 1, 0.08);
                                flash(c, hitAt, Vfx.Sprite.FLARE, 0x9FF3FF, 3f, 2, 1, 5);
                                Targets.hit(c, e, c.dmg(20));
                                e.setOnFireFor(5);
                                Targets.knockFrom(e, at, 0.6, 0.25);
                            }
                            if (!foes.isEmpty()) Fx.sound(c.w(), at, SoundEvents.ENTITY_GUARDIAN_ATTACK, 0.8f, 2f);
                        }
                        if (age % 10 == 0) {
                            for (LivingEntity e : Targets.enemies(c, at, 3.5)) Targets.knockFrom(e, at, 1.4, 0.4);
                        }
                        if (age == dur - 1) {
                            flash(c, at, Vfx.Sprite.FLARE, 0x7FE8FF, 9f, 2, 1, 8);
                            Fx.sound(c.w(), at, SoundEvents.BLOCK_AMETHYST_BLOCK_BREAK, 2f, 0.6f);
                        }
                    });
                    return true;
                });
    }

    // ------------------------------------------------------------------ CATACLYSM
    private static void meteor(Ctx c, Vec3d impact, float size, int delay, boolean extinction) {
        double az = Fx.random().nextDouble() * Math.PI * 2;
        double height = extinction ? 90 : 60;
        Vec3d start = impact.add(Math.cos(az) * height * 0.5, height, Math.sin(az) * height * 0.5);
        int fall = extinction ? 50 : 28;
        BlockState rockState = extinction || Fx.random().nextBoolean() ? Blocks.MAGMA_BLOCK.getDefaultState() : Blocks.BLACKSTONE.getDefaultState();
        DisplayEntity[] parts = new DisplayEntity[3];
        Scheduler.run(c.p(), age -> {
            if (age < delay) return false;
            int t = age - delay;
            if (t == 0) {
                parts[0] = Vfx.block(c.w(), start, rockState, size, fall + 6);
                parts[1] = Vfx.glow(c.w(), start, Vfx.Sprite.FLARE, 0xFF5A12, size * 3.2f, fall + 6);
                parts[2] = Vfx.glow(c.w(), start, Vfx.Sprite.FLARE, 0xFFE08A, size * 1.5f, fall + 6);
                Fx.sound(c.w(), impact.add(0, 20, 0), ModSounds.METEOR_WHOOSH, extinction ? 8f : 4f, extinction ? 0.6f : 0.9f + Fx.random().nextFloat() * 0.3f);
            }
            double f = Math.pow(Math.min(1.0, t / (double) fall), 1.35);
            double fPrev = Math.pow(Math.max(0, (t - 1) / (double) fall), 1.35);
            Vec3d pos = start.lerp(impact, f);
            Vec3d prev = start.lerp(impact, fPrev);
            for (DisplayEntity d : parts) Vfx.moveTo(d, pos);
            if (t % 2 == 0) {
                Quaternionf rot = new Quaternionf().rotateXYZ(t * 0.15f, t * 0.1f, t * 0.07f);
                Vfx.blockTo(parts[0], size, rot, 2);
            }
            if (t % 2 == 0) {
                DisplayEntity trail = Vfx.glow(c.w(), pos, Vfx.Sprite.FLARE, 0xFF7A1F, size * 2.4f, 14);
                Vfx.next(c.p(), () -> Vfx.scaleTo(trail, 0.05f, 12));
            }
            Fx.line(c.w(), ParticleTypes.FLAME, prev, pos, 0.4, 4, 0.5 * size / 3);
            Fx.line(c.w(), ParticleTypes.LARGE_SMOKE, prev, pos, 0.7, 2, 0.6 * size / 3);
            Fx.line(c.w(), ParticleTypes.CAMPFIRE_COSY_SMOKE, prev, pos, 2.0, 1, 0.4);
            Fx.p(c.w(), ParticleTypes.LAVA, pos, 3, size * 0.3, 0);
            if (t < fall) return false;

            // impact
            for (DisplayEntity d : parts) Vfx.kill(d);
            float boom = extinction ? 11.0f + c.level() : 5.0f + c.level() * 0.6f;
            double blast = extinction ? c.r(18) : c.r(7);
            flash(c, impact.add(0, 1, 0), Vfx.Sprite.FLARE, 0xFFFFFF, size * 5f, 2, 2, 12);
            flash(c, impact.add(0, 1, 0), Vfx.Sprite.SHELL, 0xFF6A00, size * 7f, 8, 2, 10);
            ringWave(c, impact.add(0, 0.3, 0), 0xFF8A2A, (float) blast * 4f, extinction ? 22 : 12, new Quaternionf());
            if (extinction) {
                ringWave(c, impact.add(0, 2, 0), 0xFFFFFF, (float) blast * 6f, 30, new Quaternionf());
                pillar(c, impact, 0xFF5A12, 14f, 70f, 4, 10, 20);
            }
            debris(c, impact, extinction ? 24 : 7, extinction ? 1.6 : 0.9);
            Fx.p(c.w(), ParticleTypes.EXPLOSION_EMITTER, impact, extinction ? 8 : 1, extinction ? 4 : 0.5, 0);
            Fx.p(c.w(), ParticleTypes.LAVA, impact, 40, 2, 0.6);
            Fx.ringOut(c.w(), ParticleTypes.FLAME, impact.add(0, 0.3, 0), 1, 60, 0.7);
            Fx.sound(c.w(), impact, ModSounds.METEOR_IMPACT, extinction ? 10f : 5f, extinction ? 0.6f : 0.9f + Fx.random().nextFloat() * 0.2f);
            for (LivingEntity e : Targets.enemies(c, impact, blast)) {
                Targets.hit(c, e, c.dmg(extinction ? 120 : 40));
                e.setOnFireFor(10);
                Targets.knockFrom(e, impact, extinction ? 3.0 : 1.2, 0.9);
            }
            c.w().createExplosion(c.p(), impact.x, impact.y, impact.z, boom, true, World.ExplosionSourceType.TNT);
            return true;
        });
    }

    private static void registerCataclysm() {
        int cata = 0xFF2400;
        Powers.add(new Power("cataclysm", "Cataclysm", cata, Tier.MYTHIC, "Rain fire from the sky. Wrecks the land!"))
                .primary("Meteor Storm", "Darken the sky and rain flaming meteors on your target, ending with one giant extinction meteor.", 500, c -> {
                    Vec3d target = Targets.lookPoint(c, c.r(96));
                    int meteors = 16 + 4 * c.level();
                    int window = 120;
                    PowerManager.grantBlastImmunity(c.p(), window + 140);
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, window + 400, 0, false, false, true));
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 3f, 0.5f);
                    Fx.sound(c.w(), target, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 6f, 0.5f);
                    // burning red sky over the target
                    Vec3d sky = target.add(0, 55, 0);
                    flash(c, sky, Vfx.Sprite.FLARE, 0xFF2A00, 70f, 30, window + 20, 30);
                    flash(c, sky, Vfx.Sprite.SHELL, 0x5A0A00, 90f, 30, window + 20, 30);
                    Scheduler.repeat(c.p(), window + 60, age -> {
                        if (age % 2 != 0) return;
                        for (int i = 0; i < 25; i++) {
                            double a = Fx.random().nextDouble() * Math.PI * 2;
                            double rr = Math.sqrt(Fx.random().nextDouble()) * 40;
                            Fx.p(c.w(), Fx.dust(Fx.random().nextFloat() < 0.15f ? 0xFF4A10 : 0x1E1214, 4.0f),
                                    sky.add(Math.cos(a) * rr, Fx.rand(-3, 3) - 10, Math.sin(a) * rr), 1, 1.0, 0);
                        }
                    });
                    double spread = c.r(18);
                    for (int i = 0; i < meteors; i++) {
                        int delay = 10 + (int) (i * (window / (double) meteors)) + Fx.random().nextInt(5);
                        double a = Fx.random().nextDouble() * Math.PI * 2;
                        double rr = Math.sqrt(Fx.random().nextDouble()) * spread;
                        Vec3d impact = Targets.ground(c.w(), target.add(Math.cos(a) * rr, 0, Math.sin(a) * rr));
                        meteor(c, impact, (float) Fx.rand(2.2, 4.2), delay, false);
                    }
                    meteor(c, Targets.ground(c.w(), target), 12f, window + 10, true);
                    return true;
                })
                .secondary("Earth Rend", "Split the earth: a glowing fissure races forward, erupting in explosions and pillars of fire.", 240, c -> {
                    Vec3d d = flatDir(c);
                    Vec3d start = c.pos();
                    double length = c.r(60);
                    int steps = (int) (length / 2);
                    float yawRad = (float) Math.atan2(-d.z, d.x);
                    PowerManager.grantBlastImmunity(c.p(), steps + 60);
                    Fx.sound(c.w(), start, ModSounds.EARTH_REND, 5f, 0.8f);
                    Fx.sound(c.w(), start, SoundEvents.ENTITY_RAVAGER_ROAR, 2f, 0.4f);
                    List<LivingEntity> hitOnce = new ArrayList<>();
                    Scheduler.repeat(c.p(), steps + 1, age -> {
                        Vec3d at = Targets.ground(c.w(), start.add(d.multiply(4 + age * 2)));
                        // glowing crack in the ground
                        DisplayEntity crack = Vfx.sprite(c.w(), at.add(0, 0.06, 0), Vfx.Sprite.FISSURE, 0xFF5A10,
                                DisplayEntity.BillboardMode.FIXED, 0.1f, 140);
                        Quaternionf rot = new Quaternionf().rotateY(yawRad);
                        Vfx.next(c.p(), () -> Vfx.scaleTo(crack, new Vector3f(4.5f, 1f, 3.0f), rot, 4));
                        Scheduler.later(c.p(), 110, () -> Vfx.scaleTo(crack, new Vector3f(4.5f, 1f, 0.05f), rot, 28));
                        // magma scar along the center
                        BlockPos below = BlockPos.ofFloored(at).down();
                        if (Fx.random().nextFloat() < 0.6f && !World2.protectedBlock(c, below, c.w().getBlockState(below), 50f)) {
                            c.w().setBlockState(below, Blocks.MAGMA_BLOCK.getDefaultState());
                        }
                        debris(c, at, 3, 0.8);
                        Fx.p(c.w(), ParticleTypes.LAVA, at, 6, 0.6, 0.3);
                        Fx.p(c.w(), ParticleTypes.LARGE_SMOKE, at, 6, 0.6, 0.05);
                        if (age % 2 == 0) {
                            pillar(c, at, age % 4 == 0 ? 0xFF3A00 : 0xFFA030, 3.5f, 16f, 3, 6, 10);
                            c.w().createExplosion(c.p(), at.x, at.y, at.z, 4.5f, true, World.ExplosionSourceType.TNT);
                        }
                        if (age % 6 == 0) Fx.sound(c.w(), at, ModSounds.EARTH_REND, 3f, 0.9f + Fx.random().nextFloat() * 0.3f);
                        for (LivingEntity e : Targets.enemies(c, at, 5)) {
                            if (hitOnce.contains(e)) continue;
                            hitOnce.add(e);
                            Targets.hit(c, e, c.dmg(45));
                            e.setOnFireFor(8);
                            Targets.push(e, new Vec3d(d.x * 0.4, 1.6, d.z * 0.4));
                        }
                        if (age == steps) {
                            pillar(c, at, 0xFF3A00, 9f, 40f, 4, 12, 16);
                            flash(c, at.add(0, 2, 0), Vfx.Sprite.SHELL, 0xFF5A10, 22f, 8, 3, 12);
                            ringWave(c, at.add(0, 0.3, 0), 0xFF8A2A, 40f, 14, new Quaternionf());
                            debris(c, at, 16, 1.4);
                            c.w().createExplosion(c.p(), at.x, at.y, at.z, 8.0f, true, World.ExplosionSourceType.TNT);
                            Fx.sound(c.w(), at, ModSounds.METEOR_IMPACT, 6f, 0.6f);
                        }
                    });
                    return true;
                });
    }

    // ------------------------------------------------------------------ ASCENDANT
    private static void registerAscendant() {
        int asc = 0xFFE9A0;
        int gold = 0xFFC83A;
        Powers.add(new Power("ascendant", "Ascendant", asc, Tier.MYTHIC, "Become a god for a while."))
                .primary("Ascension", "Descend in a pillar of light: golden wings, a halo, flight and godlike strength. Smites monsters near you.", 900, c -> {
                    int dur = c.dur(1200);
                    PowerManager.effectLasts(dur);
                    PowerManager.startFlight(c.p(), dur);
                    PowerManager.grantBlastImmunity(c.p(), dur);
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, dur, 4));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, dur, 3));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, dur, 3));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, dur, 2));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, dur, 2));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, dur, 0));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, dur, 4));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, dur, 0, false, false, true));
                    c.p().setHealth(c.p().getMaxHealth());
                    Vec3d base = c.pos();
                    Fx.sound(c.w(), base, ModSounds.HOLY_CHOIR, 4f, 1f);
                    Fx.sound(c.w(), base, SoundEvents.BLOCK_BEACON_ACTIVATE, 3f, 0.8f);
                    // pillar of light from the heavens
                    pillar(c, base, gold, 9f, 140f, 6, 26, 18);
                    pillar(c, base, 0xFFFFFF, 3f, 140f, 6, 26, 18);
                    ringWave(c, base.add(0, 0.2, 0), gold, 30f, 16, new Quaternionf());
                    Scheduler.later(c.p(), 12, () -> {
                        flash(c, c.chest(), Vfx.Sprite.FLARE, 0xFFFFFF, 14f, 3, 2, 14);
                        Fx.p(c.w(), ParticleTypes.TOTEM_OF_UNDYING, c.chest(), 300, 1.0, 1.0);
                    });

                    // halo and wings that follow you
                    DisplayEntity halo = Vfx.sprite(c.w(), c.pos(), Vfx.Sprite.RING, gold, DisplayEntity.BillboardMode.FIXED, 0.01f, dur + 10);
                    DisplayEntity haloGlow = Vfx.glow(c.w(), c.pos(), Vfx.Sprite.FLARE, gold, 0.01f, dur + 10);
                    DisplayEntity[] wings = {
                            Vfx.sprite(c.w(), c.pos(), Vfx.Sprite.WING, 0xFFF3C8, DisplayEntity.BillboardMode.FIXED, 0.01f, dur + 10),
                            Vfx.sprite(c.w(), c.pos(), Vfx.Sprite.WING, 0xFFF3C8, DisplayEntity.BillboardMode.FIXED, 0.01f, dur + 10)};
                    for (DisplayEntity d : wings) ((dev.powerascension.mixin.DisplayEntityInvoker) d).pa$setTeleportDuration(1);
                    ((dev.powerascension.mixin.DisplayEntityInvoker) halo).pa$setTeleportDuration(1);
                    ((dev.powerascension.mixin.DisplayEntityInvoker) haloGlow).pa$setTeleportDuration(1);

                    Scheduler.run(c.p(), age -> {
                        boolean active = PowerManager.isFlying(c.p()) && age < dur;
                        if (!active) {
                            Vfx.kill(halo);
                            Vfx.kill(haloGlow);
                            for (DisplayEntity d : wings) Vfx.kill(d);
                            flash(c, c.chest(), Vfx.Sprite.FLARE, gold, 6f, 2, 1, 10);
                            return true;
                        }
                        Vec3d p = c.p().getEntityPos();
                        float h = c.p().getHeight();
                        double yaw = Math.toRadians(c.p().getBodyYaw());
                        Vec3d fwd = new Vec3d(-Math.sin(yaw), 0, Math.cos(yaw));
                        Vec3d shoulders = p.add(0, h * 0.75, 0).subtract(fwd.multiply(0.3));
                        Vfx.moveTo(halo, p.add(0, h + 0.35, 0));
                        Vfx.moveTo(haloGlow, p.add(0, h + 0.35, 0));
                        for (DisplayEntity d : wings) Vfx.moveTo(d, shoulders);
                        if (age % 2 == 0) {
                            Vfx.scaleTo(halo, new Vector3f(0.75f, 1, 0.75f), new Quaternionf().rotateY(age * 0.05f), 2);
                            Vfx.scaleTo(haloGlow, 1.1f, 2);
                            boolean flying = !c.p().isOnGround();
                            float flap = (float) (Math.sin(age * (flying ? 0.32 : 0.12)) * (flying ? 0.45 : 0.12) + 0.15);
                            float span = 2.6f;
                            Quaternionf right = new Quaternionf().rotateY((float) (Math.PI - yaw)).rotateY((float) Math.toRadians(-28)).rotateZ(flap);
                            Quaternionf left = new Quaternionf().rotateY((float) -yaw).rotateY((float) Math.toRadians(28)).rotateZ(flap);
                            Vfx.scaleTo(wings[0], new Vector3f(span), right, 2);
                            Vfx.scaleTo(wings[1], new Vector3f(span), left, 2);
                        }
                        if (age % 3 == 0) Fx.p(c.w(), ParticleTypes.END_ROD, shoulders, 2, 0.8, 0.02);
                        // holy aura: smite monsters that come close
                        if (age % 20 == 0) {
                            for (LivingEntity e : Targets.enemies(c, p, c.r(14))) {
                                Targets.hit(c, e, c.dmg(15));
                                e.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 60, 0));
                                Vec3d ep = e.getEntityPos();
                                pillar(c, ep, gold, 1.6f, 12f, 2, 2, 6);
                                Fx.p(c.w(), ParticleTypes.END_ROD, ep.add(0, 1, 0), 12, 0.3, 0.15);
                            }
                        }
                        if (age % 100 == 0 && age > 0) Fx.sound(c.w(), p, ModSounds.HOLY_CHOIR, 0.6f, 1.2f);
                        return false;
                    });
                    return true;
                })
                .secondary("Judgment", "Pillars of holy light smite every monster in a huge area. Kills drop Looting V loot, piled at your feet.", 300, c -> {
                    List<LivingEntity> foes = new ArrayList<>(Targets.enemies(c, c.pos(), c.r(96)));
                    if (foes.isEmpty()) {
                        c.p().sendMessage(net.minecraft.text.Text.literal("No monsters to judge."), true);
                        return false;
                    }
                    foes.sort(Comparator.comparingDouble(e -> e.squaredDistanceTo(c.p())));
                    List<LivingEntity> list = new ArrayList<>(foes.subList(0, Math.min(80, foes.size())));
                    PowerManager.grantBlastImmunity(c.p(), 120);
                    Vec3d above = c.pos().add(0, 40, 0);
                    flash(c, above, Vfx.Sprite.FLARE, gold, 45f, 10, 30, 20);
                    flash(c, above, Vfx.Sprite.STAR, 0xFFFFFF, 60f, 10, 30, 20);
                    ringWave(c, above, gold, 80f, 20, new Quaternionf());
                    Fx.sound(c.w(), c.pos(), ModSounds.HOLY_CHOIR, 4f, 0.8f);
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_BELL_USE, 3f, 0.4f);
                    int perTick = 2;
                    Scheduler.repeat(c.p(), 10 + (list.size() + perTick - 1) / perTick + 1, age -> {
                        if (age < 10) return;
                        int start = (age - 10) * perTick;
                        for (int i = start; i < Math.min(list.size(), start + perTick); i++) {
                            LivingEntity e = list.get(i);
                            if (!e.isAlive()) continue;
                            Vec3d at = e.getEntityPos();
                            smite(c, at, gold);
                            boolean undead = e.getType().isIn(EntityTypeTags.UNDEAD);
                            e.setOnFireFor(8);
                            lootingHit(c, e, c.dmg(undead ? 180 : 120));
                        }
                    });
                    c.p().sendMessage(net.minecraft.text.Text.literal("Judgment falls on " + list.size() + " monsters.").withColor(asc), true);
                    return true;
                });
    }

    /**
     * Hits as if you held a Looting V weapon, and if it dies, everything it drops
     * (items and XP) is pulled into a pile right where you are standing.
     */
    private static void lootingHit(Ctx c, LivingEntity e, float dmg) {
        ServerPlayerEntity p = c.p();
        Box near = e.getBoundingBox().expand(3.0);
        Set<Entity> before = new HashSet<>(c.w().getEntitiesByClass(Entity.class, near,
                x -> x instanceof ItemEntity || x instanceof ExperienceOrbEntity));
        ItemStack held = p.getMainHandStack();
        ItemStack blade = new ItemStack(Items.NETHERITE_SWORD);
        try {
            RegistryEntry<Enchantment> looting = c.w().getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT).getOrThrow(Enchantments.LOOTING);
            blade.addEnchantment(looting, 5);
        } catch (Throwable ignored) {
        }
        p.setStackInHand(Hand.MAIN_HAND, blade);
        try {
            Targets.hit(c, e, dmg);
        } finally {
            p.setStackInHand(Hand.MAIN_HAND, held);
        }
        if (e.isAlive()) return;
        Vec3d corpse = e.getEntityPos();
        // gather now (item drops) and again later (XP orbs drop when the death animation ends)
        for (int delay : new int[]{1, 22}) {
            Scheduler.later(p, delay, () -> {
                Box area = Box.of(corpse, 6, 6, 6);
                List<Entity> drops = c.w().getEntitiesByClass(Entity.class, area,
                        x -> (x instanceof ItemEntity || x instanceof ExperienceOrbEntity) && !before.contains(x));
                Vec3d pile = p.getEntityPos();
                for (Entity drop : drops) {
                    before.add(drop);
                    Vec3d from = drop.getEntityPos();
                    Vec3d to = pile.add(Fx.rand(-1.2, 1.2), 0.3, Fx.rand(-1.2, 1.2));
                    Fx.line(c.w(), Fx.dust(0xFFD24A, 0.9f), from.add(0, 0.3, 0), to, 0.6, 1, 0.02);
                    drop.setVelocity(Vec3d.ZERO);
                    drop.refreshPositionAfterTeleport(to);
                    if (drop instanceof ItemEntity item) item.setPickupDelay(10);
                }
                if (!drops.isEmpty()) {
                    Fx.p(c.w(), ParticleTypes.TOTEM_OF_UNDYING, pile.add(0, 0.5, 0), 10, 0.6, 0.1);
                    Fx.sound(c.w(), pile, SoundEvents.ENTITY_ITEM_PICKUP, 0.5f, 1.4f);
                }
            });
        }
    }

    private static void smite(Ctx c, Vec3d at, int gold) {
        ServerWorld w = c.w();
        pillar(c, at, gold, 4.5f, 70f, 2, 6, 10);
        pillar(c, at, 0xFFFFFF, 1.4f, 70f, 2, 6, 10);
        DisplayEntity bolt = Vfx.sprite(w, at, Vfx.Sprite.BOLT, 0xCFE8FF, DisplayEntity.BillboardMode.VERTICAL, 0.01f, 12);
        boolean flip = Fx.random().nextBoolean();
        Vfx.next(c.p(), () -> Vfx.set(bolt, new Vector3f(0, 22, 0), new Quaternionf(),
                new Vector3f(flip ? -7f : 7f, 44f, 7f), 1));
        Scheduler.later(c.p(), 7, () -> Vfx.set(bolt, new Vector3f(0, 22, 0), new Quaternionf(), new Vector3f(0.01f, 44f, 0.01f), 4));
        ringWave(c, at.add(0, 0.2, 0), gold, 12f, 8, new Quaternionf());
        flash(c, at.add(0, 1, 0), Vfx.Sprite.FLARE, 0xFFFFFF, 6f, 1, 2, 8);
        World2.lightning(c, at, true);
        Fx.p(w, ParticleTypes.TOTEM_OF_UNDYING, at.add(0, 1, 0), 30, 0.5, 0.5);
        Fx.p(w, ParticleTypes.END_ROD, at.add(0, 1, 0), 20, 0.4, 0.3);
        Fx.sound(w, at, ModSounds.SMITE, 2.5f, 0.9f + Fx.random().nextFloat() * 0.3f);
    }
}
