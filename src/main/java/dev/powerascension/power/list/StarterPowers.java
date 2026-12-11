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
import net.minecraft.block.Fertilizable;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** The weak powers you pick from when you first join. */
public final class StarterPowers {

    private StarterPowers() {
    }

    public static void register() {
        // ------------------------------------------------------------- EMBER
        int ember = 0xFF7A1F;
        Powers.add(new Power("ember", "Ember", ember, Tier.STARTER, "A small spark of fire."))
                .primary("Fire Bolt", "Shoot a blazing bolt that sets targets on fire.", 30, c -> {
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_BLAZE_SHOOT, 1f, 1.2f);
                    Bolt.fire(c, c.eye().add(c.look().multiply(0.8)), c.look(), 1.6, 20, 0.3,
                            at -> {
                                Fx.p(c.w(), ParticleTypes.FLAME, at, 3, 0.08, 0.01);
                                Fx.p(c.w(), Fx.dust(ember, 1.2f), at, 1, 0.05, 0);
                            },
                            (at, target) -> {
                                Fx.p(c.w(), ParticleTypes.FLAME, at, 40, 0.3, 0.12);
                                Fx.p(c.w(), ParticleTypes.LAVA, at, 6, 0.2, 0);
                                Fx.sound(c.w(), at, SoundEvents.ITEM_FIRECHARGE_USE, 1f, 1.1f);
                                if (target != null) {
                                    Targets.hit(c, target, c.dmg(5));
                                    target.setOnFireFor(4);
                                }
                            });
                    return true;
                })
                .secondary("Heat Wave", "Release a ring of fire that burns nearby enemies.", 120, c -> {
                    Vec3d at = c.pos().add(0, 0.3, 0);
                    double r = c.r(4.5);
                    Fx.shockwave(c.p(), c.w(), ParticleTypes.FLAME, at, r, 8, 60);
                    Fx.shockwave(c.p(), c.w(), Fx.dust(0xFFB347, 1.5f), at.add(0, 0.3, 0), r, 8, 40);
                    Fx.ringOut(c.w(), ParticleTypes.FLAME, at, 0.5, 40, 0.35);
                    Fx.sound(c.w(), at, SoundEvents.ENTITY_BLAZE_SHOOT, 1f, 0.6f);
                    for (LivingEntity e : Targets.enemies(c, at, r)) {
                        Targets.hit(c, e, c.dmg(3));
                        e.setOnFireFor(5);
                        Targets.knockFrom(e, at, 0.6, 0.25);
                    }
                    return true;
                });

        // ------------------------------------------------------------- GALE
        int gale = 0xB8F0FF;
        Powers.add(new Power("gale", "Gale", gale, Tier.STARTER, "Command a light breeze."))
                .primary("Wind Dash", "Dash forward on a gust of wind. No fall damage.", 40, c -> {
                    Vec3d dir = c.look();
                    double power = 1.5 * (1 + 0.1 * (c.level() - 1));
                    Targets.setVel(c.p(), dir.multiply(power).add(0, 0.25, 0));
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_BREEZE_WIND_BURST, 1f, 1.3f);
                    Fx.p(c.w(), ParticleTypes.GUST, c.chest(), 1, 0, 0);
                    Scheduler.repeat(c.p(), 30, age -> {
                        c.p().fallDistance = 0;
                        if (age < 12) {
                            Fx.p(c.w(), ParticleTypes.CLOUD, c.p().getEntityPos().add(0, 0.5, 0), 4, 0.2, 0.02);
                            Fx.p(c.w(), Fx.dust(gale, 1.0f), c.p().getEntityPos().add(0, 1, 0), 3, 0.3, 0);
                        }
                    });
                    return true;
                })
                .secondary("Gust Burst", "Blast everything around you away.", 100, c -> {
                    Vec3d at = c.chest();
                    double r = c.r(6);
                    Fx.sphereVel(c.w(), ParticleTypes.CLOUD, at, 0.5, 80, 0.5);
                    Fx.shockwave(c.p(), c.w(), Fx.dust(gale, 1.4f), c.pos().add(0, 0.2, 0), r, 6, 50);
                    Fx.p(c.w(), ParticleTypes.GUST, at, 6, 1.2, 0);
                    Fx.sound(c.w(), at, SoundEvents.ENTITY_BREEZE_WIND_BURST, 1.2f, 0.8f);
                    for (LivingEntity e : Targets.living(c, at, r)) {
                        if (!Targets.isEnemy(e, c.p()) && !(e instanceof net.minecraft.entity.mob.MobEntity)) continue;
                        Targets.knockFrom(e, at, 1.6 * (1 + 0.15 * (c.level() - 1)), 0.5);
                        if (Targets.isEnemy(e, c.p())) Targets.hit(c, e, c.dmg(1.5));
                    }
                    return true;
                });

        // ------------------------------------------------------------- STONESKIN
        int stone = 0x9C8B7A;
        Powers.add(new Power("stoneskin", "Stoneskin", stone, Tier.STARTER, "Your skin hardens like rock."))
                .primary("Harden", "Turn your skin to stone: big damage resistance, a little slower.", 300, c -> {
                    int amp = c.level() >= 4 ? 2 : 1;
                    PowerManager.effectLasts(c.dur(200));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, c.dur(200), amp));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, c.dur(200), 0));
                    BlockState ground = c.w().getBlockState(c.p().getBlockPos().down());
                    if (ground.isAir()) ground = Blocks.STONE.getDefaultState();
                    BlockState g = ground;
                    Scheduler.repeat(c.p(), 20, age -> {
                        Vec3d at = c.p().getEntityPos();
                        Fx.spiral(c.w(), Fx.block(g), at, 0.9 - age * 0.03, 2.0, 1.5, 16, age * 0.4);
                        Fx.ring(c.w(), Fx.dust(stone, 1.3f), at.add(0, age * 0.1, 0), 0.7, 16, age * 0.2);
                    });
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_ANVIL_LAND, 0.7f, 0.6f);
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_STONE_PLACE, 1f, 0.5f);
                    return true;
                })
                .secondary("Tremor", "Stomp the ground, hurting and launching nearby enemies.", 120, c -> {
                    Vec3d at = c.pos();
                    double r = c.r(4);
                    BlockState ground = c.w().getBlockState(c.p().getBlockPos().down());
                    if (ground.isAir()) ground = Blocks.DIRT.getDefaultState();
                    Fx.shockwave(c.p(), c.w(), Fx.block(ground), at.add(0, 0.1, 0), r, 6, 50);
                    Fx.p(c.w(), Fx.block(ground), at, 60, r * 0.4, 0.1, r * 0.4, 0.2);
                    Fx.sound(c.w(), at, SoundEvents.ENTITY_GENERIC_EXPLODE, 0.5f, 1.4f);
                    Fx.sound(c.w(), at, SoundEvents.BLOCK_ANVIL_LAND, 0.6f, 0.5f);
                    for (LivingEntity e : Targets.enemies(c, at, r)) {
                        Targets.hit(c, e, c.dmg(4));
                        Targets.push(e, new Vec3d(0, 0.55, 0));
                    }
                    return true;
                });

        // ------------------------------------------------------------- SPARK
        int spark = 0x7DF9FF;
        Powers.add(new Power("spark", "Spark", spark, Tier.STARTER, "Crackling static electricity."))
                .primary("Zap", "Zap what you look at. The bolt can jump to nearby enemies.", 35, c -> {
                    LivingEntity target = Targets.lookEntity(c, c.r(16));
                    if (target == null) {
                        Vec3d end = Targets.lookPoint(c, c.r(16));
                        Fx.zigzag(c.w(), ParticleTypes.ELECTRIC_SPARK, c.eye().add(0, -0.3, 0), end, 6, 0.4);
                        Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_BEEHIVE_WORK, 0.1f, 2f);
                        return false;
                    }
                    Vec3d from = c.eye().add(0, -0.3, 0);
                    List<LivingEntity> chain = new ArrayList<>();
                    chain.add(target);
                    int jumps = 1 + (c.level() - 1) / 2;
                    LivingEntity cur = target;
                    for (int i = 0; i < jumps; i++) {
                        LivingEntity next = null;
                        double best = Double.MAX_VALUE;
                        for (LivingEntity e : Targets.enemies(c, cur.getEntityPos(), 6)) {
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
                    Vec3d prev = from;
                    float dmg = c.dmg(5);
                    for (LivingEntity e : chain) {
                        Vec3d mid = e.getEntityPos().add(0, e.getHeight() / 2, 0);
                        Fx.zigzag(c.w(), ParticleTypes.ELECTRIC_SPARK, prev, mid, 7, 0.45);
                        Fx.zigzag(c.w(), Fx.dust(spark, 0.8f), prev, mid, 5, 0.3);
                        Fx.p(c.w(), ParticleTypes.ELECTRIC_SPARK, mid, 25, 0.3, 0.3);
                        Targets.hit(c, e, dmg);
                        dmg *= 0.6f;
                        prev = mid;
                    }
                    Fx.sound(c.w(), target.getEntityPos(), SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, 0.6f, 1.8f);
                    return true;
                })
                .secondary("Static Charge", "Gain speed and zap enemies that get close.", 240, c -> {
                    int dur = c.dur(160);
                    PowerManager.effectLasts(dur);
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, dur, 1));
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_BEACON_POWER_SELECT, 0.6f, 2f);
                    Scheduler.repeat(c.p(), dur, age -> {
                        Vec3d at = c.p().getEntityPos();
                        Fx.p(c.w(), ParticleTypes.ELECTRIC_SPARK, at.add(0, 1, 0), 3, 0.4, 0.05);
                        if (age % 10 == 0) {
                            List<LivingEntity> near = Targets.enemies(c, at, c.r(5));
                            if (!near.isEmpty()) {
                                LivingEntity e = near.get(Fx.random().nextInt(near.size()));
                                Fx.zigzag(c.w(), ParticleTypes.ELECTRIC_SPARK, at.add(0, 1, 0), e.getEntityPos().add(0, e.getHeight() / 2, 0), 5, 0.35);
                                Targets.hit(c, e, c.dmg(2));
                                Fx.sound(c.w(), e.getEntityPos(), SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, 0.25f, 2f);
                            }
                        }
                    });
                    return true;
                });

        // ------------------------------------------------------------- VERDANT
        int verdant = 0x5BE36B;
        Powers.add(new Power("verdant", "Verdant", verdant, Tier.STARTER, "The quiet strength of nature."))
                .primary("Mend", "Heal yourself with nature's energy.", 200, c -> {
                    c.p().heal(c.dmg(6));
                    Scheduler.repeat(c.p(), 30, age -> {
                        Vec3d at = c.p().getEntityPos();
                        Fx.spiral(c.w(), Fx.dust(verdant, 1.2f), at, 0.8, 2.2, 2, 20, age * 0.4);
                        if (age % 5 == 0) Fx.p(c.w(), ParticleTypes.HEART, at.add(0, 2.1, 0), 1, 0.3, 0);
                    });
                    Fx.p(c.w(), ParticleTypes.HAPPY_VILLAGER, c.chest(), 30, 0.5, 0);
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.4f);
                    return true;
                })
                .secondary("Growth Pulse", "Make the crops and plants around you grow.", 160, c -> {
                    int r = (int) Math.round(c.r(5));
                    Fx.shockwave(c.p(), c.w(), Fx.dust(verdant, 1.4f), c.pos().add(0, 0.2, 0), r, 10, 60);
                    Fx.sound(c.w(), c.pos(), SoundEvents.ITEM_BONE_MEAL_USE, 1f, 0.8f);
                    BlockPos center = c.p().getBlockPos();
                    int grown = 0;
                    for (BlockPos pos : BlockPos.iterate(center.add(-r, -2, -r), center.add(r, 2, r))) {
                        BlockState state = c.w().getBlockState(pos);
                        if (state.isOf(Blocks.GRASS_BLOCK) || state.isOf(Blocks.MOSS_BLOCK)
                                || state.isOf(Blocks.CRIMSON_NYLIUM) || state.isOf(Blocks.WARPED_NYLIUM)) continue;
                        if (state.getBlock() instanceof Fertilizable f && f.isFertilizable(c.w(), pos, state)) {
                            BlockPos im = pos.toImmutable();
                            for (int i = 0; i < 2; i++) {
                                BlockState s2 = c.w().getBlockState(im);
                                if (s2.getBlock() instanceof Fertilizable f2 && f2.isFertilizable(c.w(), im, s2)) {
                                    f2.grow(c.w(), c.w().getRandom(), im, s2);
                                }
                            }
                            Fx.p(c.w(), ParticleTypes.HAPPY_VILLAGER, Vec3d.ofCenter(im), 6, 0.3, 0);
                            if (++grown > 120) break;
                        }
                    }
                    return true;
                });
    }
}
