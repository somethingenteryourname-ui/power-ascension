package dev.powerascension.power.list;

import dev.powerascension.fx.Vfx;
import dev.powerascension.power.Ctx;
import dev.powerascension.power.Power;
import dev.powerascension.power.PowerManager;
import dev.powerascension.power.Powers;
import dev.powerascension.util.Fx;
import dev.powerascension.util.Scheduler;
import dev.powerascension.util.Targets;
import dev.powerascension.util.World2;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.Fertilizable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Quaternionf;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The third ability (unlocks at level 2) and ultimate (level 4) for the original 24 powers. */
public final class ExtraAbilities {

    private ExtraAbilities() {
    }

    private static Power p(String id) {
        return Powers.get(id);
    }

    public static void register() {
        starters();
        adepts();
        masters();
        legendaries();
        mythics();
    }

    // ================================================================== STARTER
    private static void starters() {
        p("ember")
                .third("Flame Dash", "Dash forward in a burst of fire, burning anything you pass.", 120,
                        c -> {
                            Kit.dash(c, 1.6, 0xFF7A1F, ParticleTypes.FLAME, c.dmg(4), Kit.burn(5));
                            return true;
                        })
                .ultimate("Ember Storm", "Rain fire bolts down on every enemy around you.", 600, c -> {
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_BLAZE_AMBIENT, 1.2f, 0.6f);
                    Kit.barrage(c, c.r(12), c.n(12, 2), 60, at -> {
                        Vec3d top = at.add(Fx.rand(-2, 2), 12, Fx.rand(-2, 2));
                        Fx.line(c.w(), ParticleTypes.FLAME, top, at.add(0, 0.5, 0), 0.4, 2, 0.1);
                        Kit.pillarStrike(c, at, 0xFF7A1F, c.dmg(6), 2.2, ParticleTypes.FLAME, Kit.burn(5));
                        Fx.sound(c.w(), at, SoundEvents.ITEM_FIRECHARGE_USE, 0.7f, 1.1f);
                    });
                    return true;
                });

        p("gale")
                .third("Updraft", "Launch yourself and nearby enemies into the sky. You float down safely.", 160, c -> {
                    Targets.setVel(c.p(), new Vec3d(0, 1.6, 0));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 120, 0));
                    for (LivingEntity e : Targets.enemies(c, c.pos(), c.r(6))) Targets.push(e, new Vec3d(0, 1.3, 0));
                    Fx.column(c.w(), ParticleTypes.CLOUD, c.pos(), 6, 2, 80);
                    Fx.p(c.w(), ParticleTypes.GUST, c.pos(), 3, 1, 0);
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_BREEZE_WIND_BURST, 1.2f, 0.8f);
                    return true;
                })
                .ultimate("Cyclone", "Summon a tornado where you aim that sucks enemies in and flings them.", 600, c -> {
                    Vec3d at = Targets.ground(c.w(), Targets.lookPoint(c, c.r(24)));
                    int dur = c.dur(100);
                    Scheduler.repeat(c.p(), dur, age -> {
                        for (int k = 0; k < 8; k++) {
                            double h = k * 1.2;
                            Fx.ring(c.w(), ParticleTypes.CLOUD, at.add(0, h, 0), 0.6 + h * 0.4, 12, age * 0.5 + k);
                        }
                        if (age % 2 == 0) Fx.ring(c.w(), Fx.dust(0xB8F0FF, 1.3f), at.add(0, 4, 0), 3, 20, -age * 0.4);
                        for (LivingEntity e : Targets.enemies(c, at, c.r(10))) {
                            Vec3d to = at.subtract(e.getEntityPos());
                            Vec3d swirl = new Vec3d(-to.z, 0, to.x).normalize().multiply(0.25);
                            Targets.push(e, to.normalize().multiply(0.18).add(swirl).add(0, 0.12, 0));
                            if (age % 10 == 0) Targets.hit(c, e, c.dmg(2));
                        }
                    });
                    Scheduler.later(c.p(), dur, () -> {
                        for (LivingEntity e : Targets.enemies(c, at.add(0, 4, 0), c.r(10))) Targets.knockFrom(e, at, 2.2, 1.0);
                        Fx.sound(c.w(), at, SoundEvents.ENTITY_BREEZE_WIND_BURST, 1.5f, 0.5f);
                    });
                    Fx.sound(c.w(), at, SoundEvents.ENTITY_BREEZE_WHIRL, 2f, 0.6f);
                    return true;
                });

        p("stoneskin")
                .third("Boulder Toss", "Hurl a heavy boulder that smashes and knocks enemies back.", 100, c -> {
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_IRON_GOLEM_ATTACK, 1f, 0.6f);
                    Kit.bolt(c, c.look(), 1.2, 30, 0x9C8B7A, Fx.block(Blocks.STONE.getDefaultState()), c.dmg(8), 2.0,
                            e -> Targets.knockFrom(e, c.pos(), 1.4, 0.4), at -> Fx.sound(c.w(), at, SoundEvents.BLOCK_STONE_BREAK, 1.2f, 0.6f));
                    return true;
                })
                .ultimate("Golem Form", "Become a stone golem: huge protection and strength, and you stomp as you walk.", 900, c -> {
                    int dur = c.dur(300);
                    Kit.buff(c, dur, 0x9C8B7A,
                            Kit.fx(StatusEffects.RESISTANCE, dur, 2), Kit.fx(StatusEffects.STRENGTH, dur, 1),
                            Kit.fx(StatusEffects.SLOWNESS, dur, 0), Kit.fx(StatusEffects.ABSORPTION, dur, 2));
                    Scheduler.repeat(c.p(), dur, age -> {
                        if (age % 40 == 0 && c.p().isOnGround()) {
                            Kit.nova(c, c.p().getEntityPos(), c.r(4), c.dmg(4), 0x9C8B7A, Fx.block(Blocks.STONE.getDefaultState()), 0.6, Kit.none());
                            Fx.sound(c.w(), c.p().getEntityPos(), SoundEvents.BLOCK_ANVIL_LAND, 0.4f, 0.5f);
                        }
                    });
                    return true;
                });

        p("spark")
                .third("Ball Lightning", "A slow orb of lightning that zaps every enemy near its path.", 160, c -> {
                    Vec3d dir = c.look();
                    Vec3d[] pos = {c.eye().add(dir)};
                    Scheduler.repeat(c.p(), c.dur(60), age -> {
                        pos[0] = pos[0].add(dir.multiply(0.4));
                        Fx.sphere(c.w(), ParticleTypes.ELECTRIC_SPARK, pos[0], 0.5, 12);
                        Fx.p(c.w(), Fx.dust(0x7DF9FF, 1.5f), pos[0], 4, 0.2, 0);
                        if (age % 8 == 0) {
                            for (LivingEntity e : Targets.enemies(c, pos[0], c.r(5))) {
                                Fx.zigzag(c.w(), ParticleTypes.ELECTRIC_SPARK, pos[0], e.getEntityPos().add(0, e.getHeight() / 2, 0), 5, 0.3);
                                Targets.hit(c, e, c.dmg(3));
                            }
                            Fx.sound(c.w(), pos[0], SoundEvents.BLOCK_BEEHIVE_WORK, 0.6f, 2f);
                        }
                    });
                    return true;
                })
                .ultimate("Overcharge", "For a while, lightning jumps from you to nearby enemies again and again.", 900, c -> {
                    int dur = c.dur(200);
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, dur, 1));
                    PowerManager.effectLasts(dur);
                    Scheduler.repeat(c.p(), dur, age -> {
                        Fx.p(c.w(), ParticleTypes.ELECTRIC_SPARK, c.p().getEntityPos().add(0, 1, 0), 6, 0.5, 0.1);
                        if (age % 12 == 0) {
                            List<LivingEntity> foes = Targets.enemies(c, c.p().getEntityPos(), c.r(10));
                            if (!foes.isEmpty()) Kit.chain(c, foes.get(Fx.random().nextInt(foes.size())), 2, 6, c.dmg(4), 0x7DF9FF, Kit.none());
                        }
                    });
                    return true;
                });

        p("verdant")
                .third("Thorn Snare", "Roots burst from the ground where you aim, trapping and hurting enemies.", 200, c -> {
                    Vec3d at = Targets.lookPoint(c, c.r(20));
                    Kit.zone(c, at, c.r(4), c.dur(100), 10, 0x5BE36B, ParticleTypes.HAPPY_VILLAGER, e -> {
                        Targets.hit(c, e, c.dmg(1.5));
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 30, 5));
                    });
                    Fx.sound(c.w(), at, SoundEvents.BLOCK_ROOTS_BREAK, 1.5f, 0.6f);
                    return true;
                })
                .ultimate("Bloom Field", "A field of flowers heals you, grows crops and hurts monsters inside.", 900, c -> {
                    Vec3d at = c.pos();
                    int dur = c.dur(240);
                    PowerManager.effectLasts(dur);
                    Kit.zone(c, at, c.r(8), dur, 20, 0x5BE36B, ParticleTypes.HAPPY_VILLAGER, e -> Targets.hit(c, e, c.dmg(3)));
                    Scheduler.repeat(c.p(), dur, age -> {
                        if (age % 20 != 0) return;
                        if (c.p().getEntityPos().squaredDistanceTo(at) < c.r(8) * c.r(8)) c.p().heal(c.dmg(1.5));
                        growAround(c, BlockPos.ofFloored(at), (int) c.r(8), 15);
                    });
                    Fx.sound(c.w(), at, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.5f, 1.2f);
                    return true;
                });
    }

    static Vec3d flat(Ctx c) {
        Vec3d f = new Vec3d(c.look().x, 0, c.look().z);
        return f.lengthSquared() < 1e-4 ? new Vec3d(0, 0, 1) : f.normalize();
    }

    static void growAround(Ctx c, BlockPos center, int r, int tries) {
        for (int i = 0; i < tries; i++) {
            BlockPos bp = center.add(Fx.random().nextInt(r * 2 + 1) - r, Fx.random().nextInt(5) - 2, Fx.random().nextInt(r * 2 + 1) - r);
            BlockState st = c.w().getBlockState(bp);
            if (st.isOf(Blocks.GRASS_BLOCK) || st.isOf(Blocks.MOSS_BLOCK)) continue;
            if (st.getBlock() instanceof Fertilizable f && f.isFertilizable(c.w(), bp, st)) {
                f.grow(c.w(), c.w().getRandom(), bp, st);
                Fx.p(c.w(), ParticleTypes.HAPPY_VILLAGER, Vec3d.ofCenter(bp), 4, 0.3, 0);
            }
        }
    }

    // ================================================================== ADEPT
    private static void adepts() {
        p("blink")
                .third("Blink Strike", "Blink from enemy to enemy, striking up to three of them.", 160, c -> {
                    List<LivingEntity> foes = new ArrayList<>(Targets.enemies(c, c.pos(), c.r(14)));
                    if (foes.isEmpty()) return false;
                    foes.sort(Comparator.comparingDouble(e -> e.squaredDistanceTo(c.p())));
                    int hits = Math.min(3, foes.size());
                    for (int i = 0; i < hits; i++) {
                        LivingEntity e = foes.get(i);
                        Scheduler.later(c.p(), i * 5, () -> blinkHit(c, e, c.dmg(8), 0xC77DFF));
                    }
                    return true;
                })
                .ultimate("Phase Storm", "Flicker between every enemy nearby, hitting each one, then return.", 700, c -> {
                    List<LivingEntity> foes = new ArrayList<>(Targets.enemies(c, c.pos(), c.r(18)));
                    if (foes.isEmpty()) return false;
                    Vec3d home = c.pos();
                    float yaw = c.p().getYaw(), pitch = c.p().getPitch();
                    int n = Math.min(10, foes.size() * 2);
                    for (int i = 0; i < n; i++) {
                        LivingEntity e = foes.get(i % foes.size());
                        Scheduler.later(c.p(), i * 3, () -> blinkHit(c, e, c.dmg(10), 0xC77DFF));
                    }
                    Scheduler.later(c.p(), n * 3 + 3, () -> {
                        Targets.teleport(c, home, yaw, pitch);
                        Fx.p(c.w(), ParticleTypes.REVERSE_PORTAL, home.add(0, 1, 0), 80, 0.4, 0.3);
                    });
                    return true;
                });

        p("magnet")
                .third("Iron Maiden", "Yank every enemy into one spot in front of you and crush them together.", 240, c -> {
                    Vec3d spot = c.eye().add(c.look().multiply(5));
                    List<LivingEntity> foes = Targets.enemies(c, c.pos(), c.r(14));
                    if (foes.isEmpty()) return false;
                    for (LivingEntity e : foes) {
                        Vec3d to = spot.subtract(e.getEntityPos());
                        Targets.setVel(e, to.multiply(0.28).add(0, 0.3, 0));
                        Fx.line(c.w(), Fx.dust(0xFF4D6D, 1.0f), e.getEntityPos().add(0, 1, 0), spot, 0.5, 1, 0);
                    }
                    Scheduler.later(c.p(), 12, () -> {
                        for (LivingEntity e : Targets.enemies(c, spot, 4)) Targets.hit(c, e, c.dmg(9));
                        Fx.p(c.w(), ParticleTypes.CRIT, spot, 40, 1, 0.3);
                        Fx.sound(c.w(), spot, SoundEvents.ENTITY_IRON_GOLEM_HURT, 1.5f, 0.5f);
                    });
                    return true;
                })
                .ultimate("Polarity", "A magnetic field: arrows bounce away, enemies are pushed back, items fly to you.", 900, c -> {
                    int dur = c.dur(240);
                    PowerManager.effectLasts(dur);
                    Scheduler.repeat(c.p(), dur, age -> {
                        Vec3d at = c.p().getEntityPos().add(0, 1, 0);
                        Fx.ring(c.w(), Fx.dust(age % 20 < 10 ? 0xFF4D6D : 0x4D7DFF, 1.2f), at, 3, 24, age * 0.3);
                        for (ProjectileEntity pr : c.w().getEntitiesByClass(ProjectileEntity.class, Box.of(at, 10, 10, 10), x -> x.getOwner() != c.p())) {
                            Targets.setVel(pr, pr.getVelocity().multiply(-1.0));
                        }
                        for (LivingEntity e : Targets.enemies(c, at, c.r(6))) Targets.knockFrom(e, at, 0.35, 0.05);
                        for (ItemEntity it : c.w().getEntitiesByClass(ItemEntity.class, Box.of(at, 30, 30, 30), x -> true)) {
                            Targets.setVel(it, at.subtract(it.getEntityPos()).normalize().multiply(0.6));
                        }
                    });
                    return true;
                });

        p("frost")
                .third("Ice Wall", "Raise a wall of ice in front of you. It melts after a while.", 300, c -> {
                    Vec3d flat = flat(c);
                    Vec3d side = new Vec3d(-flat.z, 0, flat.x);
                    Vec3d base = Targets.ground(c.w(), c.pos().add(flat.multiply(4)));
                    List<BlockPos> spots = new ArrayList<>();
                    int half = 3 + c.level() / 2;
                    for (int s = -half; s <= half; s++) {
                        for (int y = 0; y < 4; y++) spots.add(BlockPos.ofFloored(base.add(side.multiply(s)).add(0, y, 0)));
                    }
                    Kit.tempBlocks(c, spots, Kit.ice(), c.dur(200));
                    Fx.p(c.w(), ParticleTypes.SNOWFLAKE, base.add(0, 2, 0), 80, 2, 0.1);
                    Fx.sound(c.w(), base, SoundEvents.BLOCK_GLASS_PLACE, 1.5f, 0.6f);
                    return true;
                })
                .ultimate("Blizzard", "A raging blizzard freezes, slows and hurts every enemy around you.", 900, c -> {
                    int dur = c.dur(240);
                    PowerManager.effectLasts(dur);
                    Vec3d at = c.pos();
                    Kit.zone(c, at, c.r(12), dur, 10, 0x9FE8FF, ParticleTypes.SNOWFLAKE, e -> {
                        Targets.hit(c, e, c.dmg(2));
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 30, 3));
                        Kit.freeze(60).accept(e);
                    });
                    Scheduler.repeat(c.p(), dur, age -> Fx.p(c.w(), ParticleTypes.SNOWFLAKE, at.add(0, 6, 0), 30, c.r(12) * 0.6, 2, c.r(12) * 0.6, 0.05));
                    Fx.sound(c.w(), at, SoundEvents.ENTITY_PLAYER_HURT_FREEZE, 2f, 0.5f);
                    return true;
                });

        p("shadow")
                .third("Smoke Bomb", "A cloud of darkness blinds enemies while you turn invisible.", 240, c -> {
                    Vec3d at = c.pos();
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 120, 0, false, false, true));
                    Kit.zone(c, at, c.r(6), c.dur(120), 10, 0x2A1A40, ParticleTypes.SQUID_INK, e -> {
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 40, 0));
                        if (e instanceof net.minecraft.entity.mob.MobEntity m && m.getTarget() == c.p()) m.setTarget(null);
                    });
                    Fx.p(c.w(), ParticleTypes.LARGE_SMOKE, at.add(0, 1, 0), 120, 2, 0.05);
                    Fx.sound(c.w(), at, SoundEvents.ENTITY_GENERIC_EXTINGUISH_FIRE, 1.5f, 0.5f);
                    return true;
                })
                .ultimate("Thousand Cuts", "Shadow blades slash random enemies around you over and over.", 800, c -> {
                    Kit.barrage(c, c.r(12), 20, 80, at -> {
                        for (LivingEntity e : Targets.enemies(c, at, 1.5)) {
                            Targets.hit(c, e, c.dmg(5));
                            Vec3d mid = e.getEntityPos().add(0, 1, 0);
                            Fx.p(c.w(), ParticleTypes.SWEEP_ATTACK, mid, 2, 0.3, 0);
                            Fx.line(c.w(), Fx.dust(0x6B3FA0, 1.3f), mid.add(Fx.rand(-1.5, 1.5), 1, Fx.rand(-1.5, 1.5)), mid, 0.2, 1, 0);
                        }
                        Fx.sound(c.w(), at, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 0.8f, 1.2f);
                    });
                    return true;
                });

        p("tide")
                .third("Water Jet", "Blast a high-pressure jet of water that pushes enemies away.", 160, c -> {
                    Kit.stream(c, c.dur(30), c.r(12), 8, 0x2E86FF, ParticleTypes.SPLASH, c.dmg(1.5), 4,
                            e -> {
                                Targets.push(e, c.look().multiply(0.6));
                                e.extinguish();
                            });
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 1.2f, 1.2f);
                    return true;
                })
                .ultimate("Maelstrom", "A swirling whirlpool drags enemies in and batters them.", 900, c -> {
                    Vec3d at = Targets.ground(c.w(), Targets.lookPoint(c, c.r(20)));
                    int dur = c.dur(140);
                    Kit.vortex(c, at.add(0, 0.5, 0), c.r(10), dur, 0.12, 0x2E86FF, ParticleTypes.SPLASH, c.dmg(3), Kit.none());
                    Scheduler.repeat(c.p(), dur, age -> Fx.p(c.w(), ParticleTypes.BUBBLE_POP, at.add(0, 0.5, 0), 10, 2, 0.1));
                    Fx.sound(c.w(), at, SoundEvents.BLOCK_CONDUIT_ACTIVATE, 2f, 0.6f);
                    return true;
                });
    }

    static void blinkHit(Ctx c, LivingEntity e, float dmg, int color) {
        if (!e.isAlive()) return;
        Vec3d from = c.p().getEntityPos();
        Vec3d dir = e.getEntityPos().subtract(from);
        dir = new Vec3d(dir.x, 0, dir.z);
        if (dir.lengthSquared() < 1e-4) dir = new Vec3d(1, 0, 0);
        dir = dir.normalize();
        Vec3d behind = Targets.safeSpot(c, e.getEntityPos().add(dir.multiply(e.getWidth() / 2 + 1)));
        if (behind == null) behind = e.getEntityPos();
        Fx.line(c.w(), Fx.dust(color, 1.2f), from.add(0, 1, 0), behind.add(0, 1, 0), 0.4, 1, 0.05);
        Fx.p(c.w(), ParticleTypes.PORTAL, from.add(0, 1, 0), 30, 0.3, 0.4);
        Vec3d face = e.getEntityPos().subtract(behind);
        float yaw = (float) (Math.toDegrees(Math.atan2(face.z, face.x)) - 90.0);
        Targets.teleport(c, behind, yaw, 15f);
        Targets.hit(c, e, dmg);
        Fx.p(c.w(), ParticleTypes.SWEEP_ATTACK, e.getEntityPos().add(0, 1, 0), 2, 0.2, 0);
        Fx.p(c.w(), ParticleTypes.CRIT, e.getEntityPos().add(0, 1, 0), 15, 0.3, 0.3);
        Fx.sound(c.w(), behind, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 0.7f, 1.4f);
        Fx.sound(c.w(), behind, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 0.8f, 1f);
    }

    // ================================================================== MASTER
    private static void masters() {
        p("inferno")
                .third("Fire Tornado", "A spinning tornado of flame rolls forward, burning everything.", 300, c -> {
                    Vec3d flat = flat(c);
                    Vec3d[] at = {Targets.ground(c.w(), c.pos().add(flat.multiply(2)))};
                    Scheduler.repeat(c.p(), c.dur(80), age -> {
                        at[0] = Targets.ground(c.w(), at[0].add(flat.multiply(0.35)));
                        for (int k = 0; k < 7; k++) Fx.ring(c.w(), ParticleTypes.FLAME, at[0].add(0, k * 0.9, 0), 0.4 + k * 0.35, 10, age * 0.6 + k);
                        Fx.ring(c.w(), Fx.dust(0xFF3B00, 1.5f), at[0].add(0, 3, 0), 2, 14, -age * 0.5);
                        if (age % 5 == 0) {
                            for (LivingEntity e : Targets.enemies(c, at[0], 3.5)) {
                                Targets.hit(c, e, c.dmg(4));
                                e.setOnFireFor(6);
                                Targets.push(e, new Vec3d(0, 0.35, 0));
                            }
                        }
                    });
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_BLAZE_SHOOT, 1.5f, 0.5f);
                    return true;
                })
                .ultimate("Hellfire", "Fireballs rain from the sky onto the area you aim at.", 900, c -> {
                    Vec3d target = Targets.lookPoint(c, c.r(40));
                    Kit.rain(c, target, c.r(10), c.n(16, 3), 80, at -> {
                        FireballEntity fb = new FireballEntity(c.w(), c.p(), new Vec3d(0, -1, 0), 1);
                        fb.setPosition(at.add(Fx.rand(-3, 3), 25, Fx.rand(-3, 3)));
                        c.w().spawnEntity(fb);
                    });
                    PowerManager.grantBlastImmunity(c.p(), 200);
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_GHAST_SCREAM, 1.2f, 0.6f);
                    return true;
                });

        p("tempest")
                .third("Chain Lightning", "Lightning that jumps between up to six enemies.", 160, c -> {
                    LivingEntity t = Targets.lookEntity(c, c.r(24));
                    if (t == null) {
                        List<LivingEntity> foes = Targets.enemies(c, c.pos(), c.r(16));
                        if (foes.isEmpty()) return false;
                        t = foes.get(0);
                    }
                    Kit.chain(c, t, c.n(5, 1), 8, c.dmg(9), 0x8A7CFF, Kit.none());
                    return true;
                })
                .ultimate("Eye of the Storm", "Stand in the eye of a storm: lightning strikes enemies near you every second.", 1000, c -> {
                    int dur = c.dur(240);
                    PowerManager.effectLasts(dur);
                    Scheduler.repeat(c.p(), dur, age -> {
                        Vec3d at = c.p().getEntityPos();
                        Fx.ring(c.w(), Fx.dust(0x2A2A3A, 3.0f), at.add(0, 10, 0), 8, 30, age * 0.05);
                        if (age % 20 == 0) {
                            for (LivingEntity e : Targets.enemies(c, at, c.r(16))) {
                                World2.lightning(c, e.getEntityPos(), true);
                                Targets.hit(c, e, c.dmg(8));
                            }
                        }
                    });
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 2f, 0.7f);
                    return true;
                });

        p("quake")
                .third("Stone Spikes", "Spikes of rock erupt in a line, launching enemies.", 200, c -> {
                    Kit.spikeLine(c, Blocks.POINTED_DRIPSTONE.getDefaultState(), 10, 1.6, 3f, c.dmg(10), 0xB5651D, Kit.none());
                    return true;
                })
                .ultimate("Tectonic Shift", "Rings of explosions ripple outward, shattering the ground around you.", 1000, c -> {
                    Vec3d at = c.pos();
                    PowerManager.grantBlastImmunity(c.p(), 120);
                    for (int ring = 1; ring <= 4; ring++) {
                        int rr = ring;
                        Scheduler.later(c.p(), ring * 6, () -> {
                            double rad = rr * c.r(4.5);
                            int n = 4 + rr * 3;
                            for (int i = 0; i < n; i++) {
                                double a = i * Math.PI * 2 / n;
                                Vec3d b = Targets.ground(c.w(), at.add(Math.cos(a) * rad, 0, Math.sin(a) * rad));
                                c.w().createExplosion(c.p(), b.x, b.y, b.z, 2.5f, World.ExplosionSourceType.TNT);
                            }
                            for (LivingEntity e : Targets.enemies(c, at, rad + 2)) {
                                if (e.getEntityPos().distanceTo(at) > rad - 3) {
                                    Targets.hit(c, e, c.dmg(10));
                                    Targets.push(e, new Vec3d(0, 0.8, 0));
                                }
                            }
                            Fx.shockwave(c.p(), c.w(), Fx.block(Blocks.DIRT.getDefaultState()), at.add(0, 0.3, 0), rad, 4, 60);
                        });
                    }
                    Fx.sound(c.w(), at, SoundEvents.ENTITY_RAVAGER_ROAR, 2f, 0.4f);
                    return true;
                });

        p("excavator")
                .third("Vein Miner", "Mine the whole vein of the block you look at (up to 96 blocks), straight to your inventory.", 100, c -> {
                    BlockHitResult hit = Targets.lookBlock(c, 6);
                    if (hit.getType() == HitResult.Type.MISS) return false;
                    BlockPos start = hit.getBlockPos();
                    BlockState target = c.w().getBlockState(start);
                    if (World2.protectedBlock(c, start, target, 50f)) return false;
                    List<BlockPos> vein = new ArrayList<>();
                    Set<BlockPos> seen = new HashSet<>();
                    ArrayDeque<BlockPos> queue = new ArrayDeque<>();
                    queue.add(start);
                    seen.add(start);
                    while (!queue.isEmpty() && vein.size() < 96) {
                        BlockPos cur = queue.poll();
                        vein.add(cur);
                        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                            BlockPos nb = cur.add(dx, dy, dz);
                            if (seen.add(nb) && c.w().getBlockState(nb).getBlock() == target.getBlock()) queue.add(nb);
                        }
                    }
                    Scheduler.repeat(c.p(), (vein.size() + 7) / 8, age -> {
                        for (int i = age * 8; i < Math.min(vein.size(), age * 8 + 8); i++) World2.mineToInventory(c, vein.get(i), 50f);
                        Fx.sound(c.w(), c.p().getEntityPos(), SoundEvents.BLOCK_STONE_BREAK, 0.8f, 1.2f);
                    });
                    c.p().sendMessage(net.minecraft.text.Text.literal("Vein Miner: " + vein.size() + " blocks").withColor(0xFFC93C), true);
                    return true;
                })
                .ultimate("Quarry", "Dig out a huge pit under where you look, layer by layer. Everything goes to your inventory.", 1200, c -> {
                    BlockHitResult hit = Targets.lookBlock(c, 24);
                    BlockPos center = hit.getType() == HitResult.Type.MISS ? c.p().getBlockPos().down() : hit.getBlockPos();
                    int half = 4;
                    int depth = c.n(6, 1);
                    Scheduler.repeat(c.p(), depth * 2, age -> {
                        if (age % 2 != 0) return;
                        int layer = age / 2;
                        for (int x = -half; x <= half; x++) for (int z = -half; z <= half; z++) {
                            World2.mineToInventory(c, center.add(x, -layer, z), 50f);
                        }
                        Vec3d cv = Vec3d.ofCenter(center.down(layer));
                        Fx.ring(c.w(), Fx.dust(0xFFC93C, 1.6f), cv, half + 0.5, 40, age);
                        Fx.sound(c.w(), cv, SoundEvents.BLOCK_STONE_BREAK, 1.2f, 0.7f);
                    });
                    return true;
                });

        p("lifebloom")
                .third("Purify Pulse", "A wave of life: heals and cleanses you, and burns undead around you.", 300, c -> {
                    c.p().heal(c.dmg(8));
                    for (StatusEffectInstance inst : new ArrayList<>(c.p().getStatusEffects())) {
                        if (inst.getEffectType().value().getCategory() == StatusEffectCategory.HARMFUL) c.p().removeStatusEffect(inst.getEffectType());
                    }
                    Kit.nova(c, c.pos(), c.r(10), c.dmg(3), 0xFF8AD8, ParticleTypes.HEART, 0.5, e -> {
                        if (e.getType().isIn(EntityTypeTags.UNDEAD)) {
                            Targets.hit(c, e, c.dmg(8));
                            e.setOnFireFor(6);
                        }
                    });
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 1.5f, 1.4f);
                    return true;
                })
                .ultimate("Resurrection Garden", "A huge healing garden: big regeneration and protection, monsters inside wither away.", 1200, c -> {
                    int dur = c.dur(300);
                    PowerManager.effectLasts(dur);
                    Vec3d at = c.pos();
                    Kit.zone(c, at, c.r(12), dur, 20, 0xFF8AD8, ParticleTypes.HEART, e -> Targets.hit(c, e, c.dmg(4)));
                    Scheduler.repeat(c.p(), dur, age -> {
                        if (age % 20 != 0) return;
                        if (c.p().getEntityPos().squaredDistanceTo(at) < c.r(12) * c.r(12)) {
                            c.p().heal(c.dmg(2));
                            c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 30, 1));
                        }
                        growAround(c, BlockPos.ofFloored(at), (int) c.r(12), 20);
                    });
                    Fx.sound(c.w(), at, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.5f, 1.5f);
                    return true;
                });

        p("gravity")
                .third("Singularity Orb", "A slow orb that drags enemies toward it, then collapses.", 240, c -> {
                    Vec3d dir = c.look();
                    Vec3d[] pos = {c.eye().add(dir)};
                    int life = c.dur(60);
                    Scheduler.repeat(c.p(), life, age -> {
                        pos[0] = pos[0].add(dir.multiply(0.35));
                        Fx.sphere(c.w(), Fx.dust(0x2A1A60, 1.6f), pos[0], 0.4, 12);
                        Fx.sphereVel(c.w(), ParticleTypes.REVERSE_PORTAL, pos[0], 3, 6, -0.2);
                        for (LivingEntity e : Targets.enemies(c, pos[0], c.r(7))) {
                            Targets.push(e, pos[0].subtract(e.getEntityPos()).normalize().multiply(0.15));
                        }
                        if (age == life - 1) {
                            for (LivingEntity e : Targets.enemies(c, pos[0], c.r(5))) Targets.hit(c, e, c.dmg(14));
                            Fx.sphereVel(c.w(), Fx.dust(0x7A5CFF, 2f), pos[0], 0.3, 80, 0.6);
                            Fx.sound(c.w(), pos[0], SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 0.6f, 1.6f);
                        }
                    });
                    return true;
                })
                .ultimate("Zero-G", "Every enemy around you floats high into the air... and then falls.", 1000, c -> {
                    List<LivingEntity> foes = Targets.enemies(c, c.pos(), c.r(20));
                    if (foes.isEmpty()) return false;
                    for (LivingEntity e : foes) e.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 80, 5));
                    Scheduler.later(c.p(), 82, () -> {
                        for (LivingEntity e : foes) {
                            if (!e.isAlive()) continue;
                            Targets.setVel(e, new Vec3d(0, -4, 0));
                            Targets.hit(c, e, c.dmg(10));
                        }
                    });
                    Scheduler.repeat(c.p(), 80, age -> {
                        for (LivingEntity e : foes) if (e.isAlive() && age % 4 == 0) Fx.p(c.w(), ParticleTypes.REVERSE_PORTAL, e.getEntityPos(), 4, 0.3, 0.02);
                    });
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_SHULKER_SHOOT, 2f, 0.4f);
                    return true;
                });
    }

    // ================================================================== LEGENDARY
    private static void legendaries() {
        p("void")
                .third("Void Lance", "A lance of nothing that pierces through walls and every enemy in a line.", 200, c -> {
                    Kit.line(c, c.r(40), 1.2, c.dmg(20), 0x9D4EDD, ParticleTypes.REVERSE_PORTAL, Kit.none());
                    Vec3d a = c.eye();
                    MythicPowers.flash(c, a.add(c.look().multiply(2)), Vfx.Sprite.FLARE, 0x9D4EDD, 3f, 2, 1, 8);
                    Fx.sound(c.w(), a, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 1f, 0.8f);
                    return true;
                })
                .ultimate("Dimensional Collapse", "Three rifts tear open around your target, pulling everything in, then implode.", 1400, c -> {
                    Vec3d target = Targets.lookPoint(c, c.r(32));
                    PowerManager.grantBlastImmunity(c.p(), 200);
                    for (int i = 0; i < 3; i++) {
                        double a = i * Math.PI * 2 / 3;
                        Vec3d at = target.add(Math.cos(a) * 6, 2, Math.sin(a) * 6);
                        DisplayHolder.rift(c, at, c.dur(80), i * 8);
                    }
                    Fx.sound(c.w(), target, SoundEvents.BLOCK_END_PORTAL_SPAWN, 2f, 0.5f);
                    return true;
                });

        p("solar")
                .third("Sunspot", "A spot of blazing sunlight scorches everything inside it.", 300, c -> {
                    Vec3d at = Targets.lookPoint(c, c.r(30));
                    Kit.zone(c, at, c.r(6), c.dur(120), 10, 0xFFE45C, ParticleTypes.FLAME, e -> {
                        Targets.hit(c, e, c.dmg(4));
                        e.setOnFireFor(4);
                    });
                    MythicPowers.pillar(c, Targets.ground(c.w(), at), 0xFFE45C, (float) c.r(10), 60f, 6, c.dur(120) - 10, 10);
                    return true;
                })
                .ultimate("Solar Barrage", "Beams of sunlight crash down from the sky on every enemy nearby.", 1200, c -> {
                    Kit.barrage(c, c.r(30), c.n(14, 3), 100, at -> {
                        MythicPowers.pillar(c, at, 0xFFE45C, 3.5f, 50f, 2, 4, 8);
                        Kit.pillarStrike(c, at, 0xFFE45C, c.dmg(18), 3, ParticleTypes.END_ROD, Kit.burn(6));
                        Fx.sound(c.w(), at, SoundEvents.ENTITY_GUARDIAN_ATTACK, 1f, 2f);
                    });
                    return true;
                });

        p("phoenix")
                .third("Phoenix Dive", "Leap up and dive down in flames, exploding where you land.", 240, c -> {
                    Targets.setVel(c.p(), new Vec3d(c.look().x * 0.6, 1.2, c.look().z * 0.6));
                    boolean[] done = {false};
                    Scheduler.run(c.p(), age -> {
                        c.p().fallDistance = 0;
                        Fx.p(c.w(), ParticleTypes.FLAME, c.p().getEntityPos(), 6, 0.3, 0.05);
                        if (age == 10) Targets.setVel(c.p(), c.p().getRotationVector().multiply(2.2).add(0, -1.5, 0));
                        if (age > 10 && (c.p().isOnGround() || age > 60) && !done[0]) {
                            done[0] = true;
                            Kit.nova(c, c.p().getEntityPos(), c.r(7), c.dmg(18), 0xFF6A00, ParticleTypes.FLAME, 1.4, Kit.burn(8));
                            Fx.sound(c.w(), c.p().getEntityPos(), SoundEvents.ENTITY_GENERIC_EXPLODE, 1f, 0.8f);
                            return true;
                        }
                        return age > 80;
                    });
                    return true;
                })
                .ultimate("Firebird", "Release a giant firebird that hunts enemies and explodes on each one it hits.", 1200, c -> {
                    DisplayHolder.firebird(c);
                    return true;
                });

        p("chronos")
                .third("Rewind", "Snap back to where you were 5 seconds ago, with the health you had then.", 400, c -> {
                    var snap = PowerManager.rewindPoint(c.p());
                    if (snap == null || snap.world() != c.w().getRegistryKey()) return false;
                    Vec3d from = c.pos();
                    Fx.line(c.w(), Fx.dust(0x48F0C8, 1.4f), from.add(0, 1, 0), snap.pos().add(0, 1, 0), 0.3, 1, 0.05);
                    Fx.p(c.w(), ParticleTypes.ENCHANT, from.add(0, 1, 0), 80, 0.5, 1);
                    Targets.teleport(c, snap.pos(), snap.yaw(), snap.pitch());
                    if (snap.health() > c.p().getHealth()) c.p().setHealth(Math.min(c.p().getMaxHealth(), snap.health()));
                    PowerManager.clearHistory(c.p());
                    Fx.sound(c.w(), snap.pos(), SoundEvents.BLOCK_BELL_RESONATE, 1.5f, 1.6f);
                    return true;
                })
                .ultimate("Time Fracture", "Freeze every enemy nearby. When time restarts, all the damage hits at once.", 1400, c -> {
                    List<LivingEntity> foes = Targets.enemies(c, c.pos(), c.r(28));
                    if (foes.isEmpty()) return false;
                    int dur = c.dur(140);
                    List<Vec3d> pins = new ArrayList<>();
                    for (LivingEntity e : foes) {
                        pins.add(e.getEntityPos());
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, dur, 9, false, false, true));
                    }
                    MythicPowers.flash(c, c.chest(), Vfx.Sprite.SHELL, 0x48F0C8, (float) c.r(28) * 2, 10, 4, 10);
                    Scheduler.repeat(c.p(), dur, age -> {
                        for (int i = 0; i < foes.size(); i++) {
                            LivingEntity e = foes.get(i);
                            if (!e.isAlive()) continue;
                            e.setVelocity(Vec3d.ZERO);
                            e.setPosition(pins.get(i));
                            if (age % 4 == 0) Fx.ring(c.w(), Fx.dust(0xFFD86B, 0.8f), e.getEntityPos().add(0, 1, 0), 0.8, 12, age * 0.1);
                        }
                        if (age == dur - 1) {
                            for (LivingEntity e : foes) {
                                if (!e.isAlive()) continue;
                                Targets.hit(c, e, c.dmg(45));
                                Fx.p(c.w(), ParticleTypes.EXPLOSION, e.getEntityPos().add(0, 1, 0), 1, 0, 0);
                            }
                            Fx.sound(c.w(), c.p().getEntityPos(), SoundEvents.BLOCK_BELL_USE, 2f, 0.5f);
                        }
                    });
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_BEACON_DEACTIVATE, 2f, 0.5f);
                    return true;
                });

        p("titan")
                .third("Earth Grab", "Tear a boulder out of the ground and throw it.", 240, c -> {
                    DisplayHolder.boulder(c);
                    return true;
                })
                .ultimate("Colossus", "Grow into a true colossus: far bigger and stronger than Titan Form, crushing the ground as you walk.", 1800, c -> {
                    if (PowerManager.isTitan(c.p())) return false;
                    int dur = c.dur(400);
                    PowerManager.effectLasts(dur);
                    PowerManager.startTitan(c.p(), dur, 3.0 + 0.2 * (c.level() - 1));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, dur, 2));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, dur, 3));
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_WITHER_SPAWN, 1f, 0.5f);
                    Scheduler.repeat(c.p(), dur, age -> {
                        if (age % 30 == 0 && c.p().isOnGround()) {
                            Kit.nova(c, c.p().getEntityPos(), c.r(7), c.dmg(10), 0xD4A017, Fx.block(Blocks.STONE.getDefaultState()), 1.2, Kit.none());
                        }
                    });
                    return true;
                });
    }

    // ================================================================== MYTHIC (originals)
    private static void mythics() {
        p("supernova")
                .third("Solar Wind", "A storm of stellar fire blasts out in front of you.", 200, c -> {
                    Kit.cone(c, c.r(18), 30, c.dmg(40), 0xFF2BD6, ParticleTypes.FLAME, 1.8, Kit.burn(8));
                    for (int i = 1; i <= 4; i++) {
                        Vec3d at = c.eye().add(c.look().multiply(i * 3.5));
                        int ii = i;
                        Scheduler.later(c.p(), i, () -> MythicPowers.flash(c, at, Vfx.Sprite.FLARE, ii % 2 == 0 ? 0xFF2BD6 : 0xFFB020, 3f + ii, 2, 1, 6));
                    }
                    Fx.sound(c.w(), c.pos(), dev.powerascension.sound.ModSounds.METEOR_WHOOSH, 2f, 1.3f);
                    return true;
                })
                .ultimate("Hypernova", "Three stars ignite around your target and detonate one after another.", 1200, c -> {
                    Vec3d target = Targets.lookPoint(c, c.r(48));
                    PowerManager.grantBlastImmunity(c.p(), 160);
                    for (int i = 0; i < 3; i++) {
                        double a = i * Math.PI * 2 / 3;
                        Vec3d at = target.add(Math.cos(a) * 9, 2, Math.sin(a) * 9);
                        int delay = 10 + i * 12;
                        net.minecraft.entity.decoration.DisplayEntity star = MythicPowers.flash(c, at, Vfx.Sprite.FLARE, 0xFFFFFF, 8f, delay, 2, 4);
                        Scheduler.later(c.p(), delay + 2, () -> {
                            MythicPowers.flash(c, at, Vfx.Sprite.SHELL, 0xFF2BD6, 40f, 12, 2, 10);
                            MythicPowers.ringWave(c, at, 0x40E0FF, 70f, 16, new Quaternionf());
                            for (LivingEntity e : Targets.enemies(c, at, c.r(16))) {
                                Targets.hit(c, e, c.dmg(90));
                                e.setOnFireFor(10);
                                Targets.knockFrom(e, at, 2.5, 1.0);
                            }
                            c.w().createExplosion(c.p(), at.x, at.y, at.z, 7f, true, World.ExplosionSourceType.TNT);
                            Fx.sound(c.w(), at, dev.powerascension.sound.ModSounds.SUPERNOVA_BLAST, 6f, 1.1f);
                        });
                    }
                    return true;
                });

        p("cataclysm")
                .third("Volcano", "Raise an erupting volcano that spews lava bombs for several seconds.", 600, c -> {
                    Vec3d at = Targets.ground(c.w(), Targets.lookPoint(c, c.r(40)));
                    int dur = c.dur(160);
                    PowerManager.grantBlastImmunity(c.p(), dur + 40);
                    for (int i = 0; i < 10; i++) Kit.spikes(c, at.add(Fx.rand(-3, 3), 0, Fx.rand(-3, 3)), Blocks.MAGMA_BLOCK.getDefaultState(), (float) Fx.rand(2, 5), dur);
                    MythicPowers.pillar(c, at, 0xFF3A00, 6f, 30f, 6, dur - 20, 14);
                    Scheduler.repeat(c.p(), dur, age -> {
                        Fx.p(c.w(), ParticleTypes.LAVA, at.add(0, 2, 0), 6, 1, 0.5);
                        Fx.p(c.w(), ParticleTypes.LARGE_SMOKE, at.add(0, 4, 0), 4, 1, 0.08);
                        if (age % 8 == 0) {
                            Vec3d land = Targets.ground(c.w(), at.add(Fx.rand(-14, 14), 0, Fx.rand(-14, 14)));
                            Fx.line(c.w(), ParticleTypes.FLAME, at.add(0, 6, 0), land, 0.6, 2, 0.2);
                            Kit.pillarStrike(c, land, 0xFF5A10, c.dmg(25), 3.5, ParticleTypes.FLAME, Kit.burn(8));
                            c.w().createExplosion(c.p(), land.x, land.y, land.z, 2.5f, true, World.ExplosionSourceType.TNT);
                        }
                        if (age % 20 == 0) Fx.sound(c.w(), at, dev.powerascension.sound.ModSounds.EARTH_REND, 2.5f, 0.6f);
                    });
                    return true;
                })
                .ultimate("Apocalypse", "Meteors fall all around you while the ground splits open in every direction.", 1800, c -> {
                    PowerManager.grantBlastImmunity(c.p(), 260);
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 600, 0));
                    int count = 20 + 4 * c.level();
                    for (int i = 0; i < count; i++) {
                        double a = Fx.random().nextDouble() * Math.PI * 2;
                        double rr = 10 + Fx.random().nextDouble() * c.r(35);
                        Vec3d impact = Targets.ground(c.w(), c.pos().add(Math.cos(a) * rr, 0, Math.sin(a) * rr));
                        MythicPowers.meteor(c, impact, (float) Fx.rand(2.5, 5), 10 + i * 5, false);
                    }
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 3f, 0.4f);
                    return true;
                });

        p("ascendant")
                .third("Divine Shield", "A golden shield gives you huge extra health and protection.", 600, c -> {
                    int dur = c.dur(300);
                    Kit.buff(c, dur, 0xFFC83A, Kit.fx(StatusEffects.ABSORPTION, dur, 9), Kit.fx(StatusEffects.RESISTANCE, dur, 2),
                            Kit.fx(StatusEffects.REGENERATION, dur, 1));
                    net.minecraft.entity.decoration.DisplayEntity bubble = Vfx.glow(c.w(), c.chest(), Vfx.Sprite.SHELL, 0xFFC83A, 0.3f, dur + 4);
                    Vfx.next(c.p(), () -> Vfx.scaleTo(bubble, 4.5f, 8));
                    Scheduler.repeat(c.p(), dur, age -> Vfx.moveTo(bubble, c.p().getEntityPos().add(0, 1, 0)));
                    return true;
                })
                .ultimate("Heaven's Gate", "A gate of light opens in the sky and holy pillars strike every monster for a long time.", 1800, c -> {
                    Vec3d gate = c.pos().add(0, 30, 0);
                    int dur = c.dur(160);
                    PowerManager.effectLasts(dur);
                    MythicPowers.flash(c, gate, Vfx.Sprite.FLARE, 0xFFE9A0, 40f, 15, dur, 20);
                    MythicPowers.ringWave(c, gate, 0xFFC83A, 60f, 20, new Quaternionf());
                    Fx.sound(c.w(), c.pos(), dev.powerascension.sound.ModSounds.HOLY_CHOIR, 5f, 0.7f);
                    c.p().setHealth(c.p().getMaxHealth());
                    Scheduler.repeat(c.p(), dur, age -> {
                        if (age < 15 || age % 6 != 0) return;
                        List<LivingEntity> foes = Targets.enemies(c, c.p().getEntityPos(), c.r(64));
                        for (int i = 0; i < Math.min(3, foes.size()); i++) {
                            LivingEntity e = foes.get(Fx.random().nextInt(foes.size()));
                            MythicPowers.smite(c, e.getEntityPos(), 0xFFC83A);
                            MythicPowers.lootingHit(c, e, c.dmg(60));
                        }
                    });
                    return true;
                });
    }
}
