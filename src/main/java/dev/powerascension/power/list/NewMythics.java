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
import net.minecraft.block.LeavesBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.particle.ParticleTypes;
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
import java.util.List;

/** Nine more Mythic powers, each with four abilities. */
public final class NewMythics {

    private NewMythics() {
    }

    private static Power mythic(String id, String name, int color, String blurb) {
        return Powers.add(new Power(id, name, color, Tier.MYTHIC, blurb));
    }

    private static int rainbow(double hue) {
        return MathHelper.hsvToRgb((float) (hue - Math.floor(hue)), 0.85f, 1.0f);
    }

    public static void register() {
        blackSun();
        leviathan();
        stormlord();
        dragonheart();
        absoluteZero();
        nebula();
        reaper();
        genesis();
        reality();
    }

    // ------------------------------------------------------------------ BLACK SUN
    private static void blackSun() {
        int col = 0xB04DFF;
        mythic("blacksun", "Black Sun", col, "The light of a dead star.")
                .primary("Eclipse Beam", "A beam of black sunlight that burns through blocks and withers enemies.", 200, c -> {
                    MythicPowers.flash(c, c.eye().add(c.look()), Vfx.Sprite.FLARE, col, 3f, 3, 40, 6);
                    Kit.beam(c, c.dur(50), c.r(56), col, ParticleTypes.REVERSE_PORTAL, c.dmg(14), 4, 20f,
                            Kit.effect(StatusEffects.WITHER, 60, 2));
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_BEACON_ACTIVATE, 2f, 0.4f);
                    return true;
                })
                .secondary("Corona Burst", "The black sun's corona explodes out from you.", 300, c -> {
                    MythicPowers.flash(c, c.chest(), Vfx.Sprite.SHELL, 0x100018, (float) c.r(18) * 1.6f, 6, 3, 10);
                    MythicPowers.flash(c, c.chest(), Vfx.Sprite.FLARE, col, (float) c.r(18) * 1.2f, 4, 2, 12);
                    Kit.nova(c, c.pos(), c.r(18), c.dmg(55), col, ParticleTypes.REVERSE_PORTAL, 2.2, Kit.effect(StatusEffects.WITHER, 80, 1));
                    Fx.sound(c.w(), c.pos(), ModSounds.SUPERNOVA_BLAST, 3f, 1.4f);
                    return true;
                })
                .third("Eclipse", "A black sun rises over you: monsters nearby are weakened, marked and burned every second.", 900, c -> {
                    int dur = c.dur(300);
                    PowerManager.effectLasts(dur);
                    Vec3d sky = c.pos().add(0, 26, 0);
                    MythicPowers.flash(c, sky, Vfx.Sprite.FLARE, col, 34f, 20, dur - 30, 20);
                    MythicPowers.flash(c, sky, Vfx.Sprite.SHELL, 0x050008, 16f, 20, dur - 30, 20);
                    Kit.zone(c, c.pos(), c.r(30), dur, 20, col, ParticleTypes.REVERSE_PORTAL, e -> {
                        Targets.hit(c, e, c.dmg(8));
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 40, 1));
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 0));
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 40, 0));
                    });
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_BEACON_DEACTIVATE, 3f, 0.4f);
                    return true;
                })
                .ultimate("Black Sun Collapse", "A dark star forms where you aim, swallows everything near it, then detonates.", 1200, c -> {
                    Vec3d at = Targets.lookPoint(c, c.r(48)).add(0, 3, 0);
                    PowerManager.grantBlastImmunity(c.p(), 160);
                    DisplayEntity core = Vfx.glow(c.w(), at, Vfx.Sprite.SHELL, 0x050008, 0.5f, 70);
                    DisplayEntity glow = Vfx.glow(c.w(), at, Vfx.Sprite.FLARE, col, 0.5f, 70);
                    Vfx.next(c.p(), () -> {
                        Vfx.scaleTo(core, 16f, 60);
                        Vfx.scaleTo(glow, 30f, 60);
                    });
                    Kit.vortex(c, at, c.r(26), 60, 0.16, col, ParticleTypes.REVERSE_PORTAL, c.dmg(6), Kit.none());
                    Fx.sound(c.w(), at, ModSounds.POWER_CHARGE, 4f, 0.5f);
                    Scheduler.later(c.p(), 62, () -> {
                        Vfx.kill(core);
                        Vfx.kill(glow);
                        MythicPowers.flash(c, at, Vfx.Sprite.FLARE, 0xFFFFFF, 60f, 3, 3, 20);
                        MythicPowers.flash(c, at, Vfx.Sprite.SHELL, col, 70f, 18, 3, 12);
                        MythicPowers.ringWave(c, at, 0xFFFFFF, 120f, 26, new Quaternionf());
                        for (LivingEntity e : Targets.enemies(c, at, c.r(26))) {
                            Targets.hit(c, e, c.dmg(200));
                            Targets.knockFrom(e, at, 3, 1.2);
                        }
                        c.w().createExplosion(c.p(), at.x, at.y, at.z, 10f + c.level(), World.ExplosionSourceType.TNT);
                        Fx.sound(c.w(), at, ModSounds.SUPERNOVA_BLAST, 8f, 0.7f);
                    });
                    return true;
                });
    }

    // ------------------------------------------------------------------ LEVIATHAN
    private static void leviathan() {
        int col = 0x1E90FF;
        mythic("leviathan", "Leviathan", col, "The fury of the deep ocean.")
                .primary("Tidal Lance", "A lance of crushing water that pierces every enemy in a line.", 60, c -> {
                    Kit.line(c, c.r(30), 1.6, c.dmg(35), col, ParticleTypes.SPLASH, e -> Targets.push(e, c.look().multiply(1.2).add(0, 0.3, 0)));
                    MythicPowers.flash(c, c.eye().add(c.look().multiply(3)), Vfx.Sprite.FLARE, col, 3f, 2, 1, 6);
                    Fx.sound(c.w(), c.pos(), SoundEvents.ITEM_TRIDENT_RIPTIDE_3, 1.5f, 0.8f);
                    return true;
                })
                .secondary("Maelstrom", "A colossal whirlpool drags enemies in and crushes them.", 400, c -> {
                    Vec3d at = Targets.ground(c.w(), Targets.lookPoint(c, c.r(32))).add(0, 0.5, 0);
                    int dur = c.dur(140);
                    Kit.zone(c, at, c.r(16), dur, 1000, col, ParticleTypes.SPLASH, Kit.none());
                    Kit.vortex(c, at, c.r(16), dur, 0.2, col, ParticleTypes.BUBBLE_POP, c.dmg(12), Kit.none());
                    Fx.sound(c.w(), at, SoundEvents.BLOCK_CONDUIT_ACTIVATE, 3f, 0.5f);
                    return true;
                })
                .third("Tsunami", "A towering wall of water crashes forward over everything.", 500, c -> {
                    Vec3d d = ExtraAbilities.flat(c);
                    Vec3d side = new Vec3d(-d.z, 0, d.x);
                    Vec3d start = c.pos();
                    double length = c.r(40);
                    int ticks = 24;
                    java.util.Set<LivingEntity> hit = new java.util.HashSet<>();
                    Fx.sound(c.w(), start, SoundEvents.ENTITY_GENERIC_SPLASH, 4f, 0.4f);
                    Scheduler.repeat(c.p(), ticks, age -> {
                        Vec3d front = start.add(d.multiply(2 + length * age / ticks));
                        if (age % 3 == 0) {
                            for (int s = -3; s <= 3; s++) {
                                Vec3d base = Targets.ground(c.w(), front.add(side.multiply(s * 2.4)));
                                MythicPowers.pillar(c, base, s % 2 == 0 ? col : 0x9FE8FF, 3.2f, 7f, 1, 2, 4);
                            }
                        }
                        for (double s = -8; s <= 8; s += 1) {
                            Vec3d base = Targets.ground(c.w(), front.add(side.multiply(s)));
                            Fx.p(c.w(), ParticleTypes.SPLASH, base.add(0, 6, 0), 4, 0.4, 0);
                            Fx.p(c.w(), Fx.dust(0xDFF6FF, 2.0f), base.add(0, 6.5, 0), 1, 0.3, 0);
                        }
                        for (LivingEntity e : Targets.living(c, front, 9)) {
                            e.extinguish();
                            if (!(e instanceof MobEntity)) continue;
                            Targets.push(e, d.multiply(1.1).add(0, 0.35, 0));
                            if (Targets.isEnemy(e, c.p()) && hit.add(e)) Targets.hit(c, e, c.dmg(40));
                        }
                        if (age % 6 == 0) Fx.sound(c.w(), front, SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 2f, 0.5f);
                    });
                    return true;
                })
                .ultimate("Wrath of the Deep", "Pillars of seawater and lightning erupt under every enemy for miles.", 1400, c -> {
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, 2f, 0.6f);
                    Kit.barrage(c, c.r(40), c.n(20, 4), 100, at -> {
                        MythicPowers.pillar(c, at, col, 5f, 40f, 2, 6, 10);
                        MythicPowers.ringWave(c, at.add(0, 0.2, 0), 0x9FE8FF, 12f, 8, new Quaternionf());
                        World2.lightning(c, at, true);
                        Fx.column(c.w(), ParticleTypes.SPLASH, at, 10, 1.5, 60);
                        for (LivingEntity e : Targets.enemies(c, at, 4)) {
                            Targets.hit(c, e, c.dmg(70));
                            Targets.push(e, new Vec3d(0, 1.5, 0));
                        }
                        Fx.sound(c.w(), at, SoundEvents.ENTITY_GENERIC_SPLASH, 2f, 0.6f);
                    });
                    return true;
                });
    }

    // ------------------------------------------------------------------ STORMLORD
    private static void stormlord() {
        int col = 0x9AD7FF;
        mythic("stormlord", "Stormlord", col, "Command thunder like a god.")
                .primary("Thunder Hammer", "Hurl a hammer of lightning. It strikes where it lands and chains to more enemies.", 80, c -> {
                    Kit.bolt(c, c.look(), 2.2, 30, col, ParticleTypes.ELECTRIC_SPARK, c.dmg(30), 4.0, Kit.none(), at -> {
                        World2.lightning(c, at, true);
                        List<LivingEntity> near = Targets.enemies(c, at, 10);
                        if (!near.isEmpty()) Kit.chain(c, near.get(0), 4, 8, c.dmg(15), col, Kit.none());
                    });
                    Fx.sound(c.w(), c.pos(), SoundEvents.ITEM_TRIDENT_THROW, 1.5f, 0.6f);
                    return true;
                })
                .secondary("Storm Cage", "A cage of lightning: anything inside is shocked over and over.", 400, c -> {
                    Vec3d at = c.pos();
                    int dur = c.dur(200);
                    Kit.zone(c, at, c.r(12), dur, 10, col, ParticleTypes.ELECTRIC_SPARK, e -> {
                        Vec3d edge = at.add(e.getEntityPos().subtract(at).normalize().multiply(c.r(12))).add(0, 3, 0);
                        Fx.zigzag(c.w(), ParticleTypes.ELECTRIC_SPARK, edge, e.getEntityPos().add(0, 1, 0), 6, 0.5);
                        Targets.hit(c, e, c.dmg(8));
                    });
                    Fx.sound(c.w(), at, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 2f, 1.2f);
                    return true;
                })
                .third("Thunderclap Leap", "Leap high and crash down in a storm of lightning.", 300, c -> {
                    Targets.setVel(c.p(), new Vec3d(c.look().x * 0.8, 1.5, c.look().z * 0.8));
                    PowerManager.grantBlastImmunity(c.p(), 120);
                    boolean[] done = {false};
                    Scheduler.run(c.p(), age -> {
                        c.p().fallDistance = 0;
                        Fx.p(c.w(), ParticleTypes.ELECTRIC_SPARK, c.p().getEntityPos(), 8, 0.4, 0.1);
                        if (age == 14) Targets.setVel(c.p(), new Vec3d(0, -2.6, 0));
                        if (age > 14 && (c.p().isOnGround() || age > 80) && !done[0]) {
                            done[0] = true;
                            Vec3d at = c.p().getEntityPos();
                            Kit.nova(c, at, c.r(10), c.dmg(50), col, ParticleTypes.ELECTRIC_SPARK, 2.0, Kit.none());
                            for (int i = 0; i < 8; i++) {
                                double a = i * Math.PI / 4;
                                World2.lightning(c, Targets.ground(c.w(), at.add(Math.cos(a) * 6, 0, Math.sin(a) * 6)), true);
                            }
                            return true;
                        }
                        return age > 100;
                    });
                    return true;
                })
                .ultimate("Ragnarok", "The sky turns black and lightning hammers every enemy around you for a long time.", 1600, c -> {
                    int dur = c.dur(300);
                    PowerManager.effectLasts(dur);
                    PowerManager.grantBlastImmunity(c.p(), dur);
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 4f, 0.5f);
                    Scheduler.repeat(c.p(), dur, age -> {
                        Vec3d at = c.p().getEntityPos();
                        if (age % 2 == 0) {
                            for (int i = 0; i < 20; i++) {
                                double a = Fx.random().nextDouble() * Math.PI * 2;
                                double rr = Math.sqrt(Fx.random().nextDouble()) * 40;
                                Fx.p(c.w(), Fx.dust(age % 20 < 2 ? 0xE0E0FF : 0x1A1A28, 4f), at.add(Math.cos(a) * rr, 18 + Fx.rand(-2, 2), Math.sin(a) * rr), 1, 1, 0);
                            }
                        }
                        if (age % 4 == 0) {
                            List<LivingEntity> foes = Targets.enemies(c, at, c.r(48));
                            if (!foes.isEmpty()) {
                                LivingEntity e = foes.get(Fx.random().nextInt(foes.size()));
                                World2.lightning(c, e.getEntityPos(), true);
                                DisplayEntity bolt = Vfx.sprite(c.w(), e.getEntityPos(), Vfx.Sprite.BOLT, col, DisplayEntity.BillboardMode.VERTICAL, 0.01f, 10);
                                Vfx.next(c.p(), () -> Vfx.set(bolt, new Vector3f(0, 16, 0), new Quaternionf(), new Vector3f(5, 32, 5), 1));
                                Targets.hit(c, e, c.dmg(45));
                            }
                        }
                    });
                    return true;
                });
    }

    // ------------------------------------------------------------------ DRAGONHEART
    private static void dragonheart() {
        int col = 0xC0142C;
        mythic("dragonheart", "Dragonheart", col, "The heart and fire of a dragon.")
                .primary("Dragon Breath", "Breathe a torrent of dragonfire that melts anything in front of you.", 160, c -> {
                    Kit.stream(c, c.dur(40), c.r(16), 20, col, ParticleTypes.FLAME, c.dmg(10), 4, e -> e.setOnFireFor(8));
                    Scheduler.repeat(c.p(), c.dur(40), age -> {
                        if (age % 3 == 0) Fx.vel(c.w(), ParticleTypes.SOUL_FIRE_FLAME, c.p().getEyePos().add(c.p().getRotationVector()), Kit.jitter(c.p().getRotationVector(), 0.2), 1.2);
                    });
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_ENDER_DRAGON_SHOOT, 2f, 0.6f);
                    return true;
                })
                .secondary("Wing Gust", "Beat mighty wings: a storm of wind hurls everything away.", 240, c -> {
                    Kit.nova(c, c.pos(), c.r(12), c.dmg(30), col, ParticleTypes.GUST, 3.0, Kit.none());
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_ENDER_DRAGON_FLAP, 3f, 0.6f);
                    return true;
                })
                .third("Dragon Scales", "Grow dragon scales: huge protection, fire proof, and nearby enemies burn.", 900, c -> {
                    int dur = c.dur(600);
                    Kit.buff(c, dur, col, Kit.fx(StatusEffects.RESISTANCE, dur, 2), Kit.fx(StatusEffects.FIRE_RESISTANCE, dur, 0),
                            Kit.fx(StatusEffects.STRENGTH, dur, 1));
                    Kit.aura(c, dur, c.r(4), 20, col, ParticleTypes.FLAME, e -> {
                        Targets.hit(c, e, c.dmg(5));
                        e.setOnFireFor(4);
                    });
                    return true;
                })
                .ultimate("Dragon Form", "Become a dragon: fly on burning wings and rain fireballs on every enemy below.", 1600, c -> {
                    int dur = c.dur(400);
                    PowerManager.effectLasts(dur);
                    PowerManager.startFlight(c.p(), dur);
                    PowerManager.grantBlastImmunity(c.p(), dur);
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, dur, 0));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, dur, 2));
                    DisplayEntity[] wings = {
                            Vfx.sprite(c.w(), c.pos(), Vfx.Sprite.WING, col, DisplayEntity.BillboardMode.FIXED, 0.01f, dur + 10),
                            Vfx.sprite(c.w(), c.pos(), Vfx.Sprite.WING, col, DisplayEntity.BillboardMode.FIXED, 0.01f, dur + 10)};
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 3f, 0.8f);
                    Scheduler.repeat(c.p(), dur, age -> {
                        Vec3d p = c.p().getEntityPos();
                        double yaw = Math.toRadians(c.p().getBodyYaw());
                        Vec3d fwd = new Vec3d(-Math.sin(yaw), 0, Math.cos(yaw));
                        Vec3d sh = p.add(0, c.p().getHeight() * 0.75, 0).subtract(fwd.multiply(0.3));
                        for (DisplayEntity w : wings) Vfx.moveTo(w, sh);
                        if (age % 2 == 0) {
                            float flap = (float) (Math.sin(age * 0.3) * 0.5 + 0.1);
                            Vfx.scaleTo(wings[0], new Vector3f(3.2f), new Quaternionf().rotateY((float) (Math.PI - yaw)).rotateY((float) Math.toRadians(-25)).rotateZ(flap), 2);
                            Vfx.scaleTo(wings[1], new Vector3f(3.2f), new Quaternionf().rotateY((float) -yaw).rotateY((float) Math.toRadians(25)).rotateZ(flap), 2);
                        }
                        Fx.p(c.w(), ParticleTypes.FLAME, p, 3, 0.3, 0.02);
                        if (age % 20 == 0) {
                            List<LivingEntity> foes = Targets.enemies(c, p, c.r(36));
                            for (int i = 0; i < Math.min(3, foes.size()); i++) {
                                LivingEntity e = foes.get(i);
                                Vec3d from = c.p().getEyePos();
                                Vec3d dir = e.getEntityPos().add(0, 1, 0).subtract(from).normalize();
                                FireballEntity fb = new FireballEntity(c.w(), c.p(), dir, 2);
                                fb.setPosition(from.add(dir.multiply(2)));
                                c.w().spawnEntity(fb);
                            }
                            if (!foes.isEmpty()) Fx.sound(c.w(), p, SoundEvents.ENTITY_ENDER_DRAGON_SHOOT, 2f, 0.8f);
                        }
                        if (age == dur - 1) for (DisplayEntity w : wings) Vfx.kill(w);
                    });
                    return true;
                });
    }

    // ------------------------------------------------------------------ ABSOLUTE ZERO
    private static void absoluteZero() {
        int col = 0xBFEFFF;
        mythic("absolutezero", "Absolute Zero", col, "The coldest cold there is.")
                .primary("Glacial Spike", "Giant spikes of ice tear through the ground in a line.", 80, c -> {
                    Kit.spikeLine(c, Blocks.PACKED_ICE.getDefaultState(), 14, 1.8, 4f, c.dmg(35), col, e -> {
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 3));
                        Kit.freeze(140).accept(e);
                    });
                    return true;
                })
                .secondary("Ice Prison", "Lock every enemy near you inside a block of ice, then shatter it.", 400, c -> {
                    List<LivingEntity> foes = new ArrayList<>(Targets.enemies(c, c.pos(), c.r(12)));
                    if (foes.isEmpty()) return false;
                    foes.sort(Comparator.comparingDouble(e -> e.squaredDistanceTo(c.p())));
                    List<LivingEntity> jailed = foes.subList(0, Math.min(12, foes.size()));
                    for (LivingEntity e : jailed) {
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 9));
                        Kit.tempBlocks(c, Kit.shellAround(e), Blocks.ICE.getDefaultState(), 100);
                    }
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_GLASS_PLACE, 2f, 0.5f);
                    Scheduler.later(c.p(), 100, () -> {
                        for (LivingEntity e : jailed) {
                            if (!e.isAlive()) continue;
                            Targets.hit(c, e, c.dmg(50));
                            Fx.p(c.w(), Fx.block(Blocks.ICE.getDefaultState()), e.getEntityPos().add(0, 1, 0), 60, 0.8, 0.3);
                            Fx.sound(c.w(), e.getEntityPos(), SoundEvents.BLOCK_GLASS_BREAK, 1.5f, 0.6f);
                        }
                    });
                    return true;
                })
                .third("Blizzard", "A huge blizzard: enemies in it freeze, slow down and take damage.", 700, c -> {
                    int dur = c.dur(240);
                    PowerManager.effectLasts(dur);
                    Vec3d at = c.pos();
                    Kit.zone(c, at, c.r(25), dur, 20, col, ParticleTypes.SNOWFLAKE, e -> {
                        Targets.hit(c, e, c.dmg(8));
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 2));
                        Kit.freeze(80).accept(e);
                    });
                    Scheduler.repeat(c.p(), dur, age -> Fx.p(c.w(), ParticleTypes.SNOWFLAKE, at.add(0, 8, 0), 60, c.r(25) * 0.6, 3, c.r(25) * 0.6, 0.08));
                    Fx.sound(c.w(), at, SoundEvents.ENTITY_PLAYER_HURT_FREEZE, 3f, 0.4f);
                    return true;
                })
                .ultimate("Absolute Zero", "Everything around you freezes solid: water, ground and monsters. Then the monsters shatter.", 1600, c -> {
                    Vec3d at = c.chest();
                    double r = c.r(40);
                    MythicPowers.flash(c, at, Vfx.Sprite.SHELL, 0xEFFFFF, (float) r * 2, 20, 6, 14);
                    MythicPowers.ringWave(c, c.pos().add(0, 0.3, 0), col, (float) r * 2.2f, 24, new Quaternionf());
                    Fx.sound(c.w(), at, SoundEvents.BLOCK_GLASS_BREAK, 3f, 0.3f);
                    Fx.sound(c.w(), at, SoundEvents.ENTITY_PLAYER_HURT_FREEZE, 3f, 0.3f);
                    List<LivingEntity> frozen = new ArrayList<>(Targets.enemies(c, at, r));
                    for (LivingEntity e : frozen) {
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 9));
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 100, 9));
                        Kit.freeze(300).accept(e);
                        Fx.p(c.w(), Fx.block(Blocks.ICE.getDefaultState()), e.getEntityPos().add(0, 1, 0), 30, 0.4, 0.05);
                    }
                    int br = (int) Math.min(24, r);
                    BlockPos center = c.p().getBlockPos();
                    for (int x = -br; x <= br; x++) for (int z = -br; z <= br; z++) {
                        if (x * x + z * z > br * br) continue;
                        for (int dy = 3; dy >= -4; dy--) {
                            BlockPos bp = center.add(x, dy, z);
                            BlockState st = c.w().getBlockState(bp);
                            if (st.isAir()) continue;
                            FluidState fl = st.getFluidState();
                            if (st.isOf(Blocks.WATER) && fl.isStill()) c.w().setBlockState(bp, Blocks.ICE.getDefaultState());
                            else if (st.isOf(Blocks.LAVA)) c.w().setBlockState(bp, Blocks.OBSIDIAN.getDefaultState());
                            else if (c.w().getBlockState(bp.up()).isAir() && Blocks.SNOW.getDefaultState().canPlaceAt(c.w(), bp.up())) c.w().setBlockState(bp.up(), Blocks.SNOW.getDefaultState());
                            break;
                        }
                    }
                    Scheduler.later(c.p(), 100, () -> {
                        for (LivingEntity e : frozen) {
                            if (!e.isAlive()) continue;
                            Targets.hit(c, e, c.dmg(150));
                            Fx.p(c.w(), Fx.block(Blocks.PACKED_ICE.getDefaultState()), e.getEntityPos().add(0, 1, 0), 80, 0.8, 0.4);
                        }
                        Fx.sound(c.w(), c.p().getEntityPos(), SoundEvents.BLOCK_GLASS_BREAK, 3f, 0.5f);
                    });
                    return true;
                });
    }

    // ------------------------------------------------------------------ NEBULA
    private static void nebula() {
        int col = 0x7B5CFF;
        mythic("nebula", "Nebula", col, "The power of the cosmos.")
                .primary("Starfall", "Stars fall from the sky onto the spot you aim at.", 120, c -> {
                    Vec3d target = Targets.lookPoint(c, c.r(48));
                    Kit.rain(c, target, c.r(6), c.n(8, 2), 24, at -> {
                        int sc = rainbow(Fx.random().nextDouble());
                        Fx.line(c.w(), Fx.dust(sc, 1.5f), at.add(0, 20, 0), at, 0.5, 1, 0.05);
                        MythicPowers.flash(c, at.add(0, 1, 0), Vfx.Sprite.STAR, sc, 5f, 2, 2, 8);
                        Kit.pillarStrike(c, at, sc, c.dmg(20), 3, ParticleTypes.END_ROD, Kit.none());
                        Fx.sound(c.w(), at, SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 1.5f, 0.8f);
                    });
                    return true;
                })
                .secondary("Gravity Lens", "Bend space: enemies are dragged into a glowing nebula and crushed.", 300, c -> {
                    Vec3d at = Targets.lookPoint(c, c.r(32)).add(0, 1.5, 0);
                    MythicPowers.flash(c, at, Vfx.Sprite.SHELL, col, 10f, 8, 60, 10);
                    MythicPowers.flash(c, at, Vfx.Sprite.STAR, 0xFFFFFF, 6f, 8, 60, 10);
                    Kit.vortex(c, at, c.r(16), 80, 0.2, col, ParticleTypes.END_ROD, c.dmg(12), Kit.none());
                    Fx.sound(c.w(), at, SoundEvents.BLOCK_END_PORTAL_SPAWN, 2f, 1.2f);
                    return true;
                })
                .third("Wormhole", "Open a wormhole and step out far away (up to 80 blocks), blasting enemies at the exit.", 300, c -> {
                    Vec3d dest = null;
                    for (double d = c.r(80); d >= 3; d -= 1) {
                        Vec3d spot = Targets.safeSpot(c, c.eye().add(c.look().multiply(d)).subtract(0, 1.2, 0));
                        if (spot != null) {
                            dest = spot;
                            break;
                        }
                    }
                    if (dest == null) return false;
                    Vec3d from = c.chest();
                    MythicPowers.flash(c, from, Vfx.Sprite.RING, col, 5f, 4, 6, 8);
                    MythicPowers.flash(c, from, Vfx.Sprite.SHELL, 0x1A0040, 4f, 4, 6, 8);
                    Targets.teleport(c, dest, c.p().getYaw(), c.p().getPitch());
                    Vec3d exit = dest.add(0, 1, 0);
                    MythicPowers.flash(c, exit, Vfx.Sprite.SHELL, col, 6f, 3, 4, 10);
                    Kit.nova(c, dest, 6, c.dmg(30), col, ParticleTypes.END_ROD, 1.5, Kit.none());
                    Fx.sound(c.w(), exit, SoundEvents.BLOCK_PORTAL_TRAVEL, 0.4f, 1.6f);
                    return true;
                })
                .ultimate("Big Bang", "Pull every enemy around you into one point... then a new universe explodes out of it.", 1800, c -> {
                    Vec3d at = c.eye().add(c.look().multiply(10));
                    PowerManager.grantBlastImmunity(c.p(), 160);
                    List<LivingEntity> foes = Targets.enemies(c, c.pos(), c.r(40));
                    DisplayEntity seed = Vfx.glow(c.w(), at, Vfx.Sprite.STAR, 0xFFFFFF, 0.5f, 60);
                    Vfx.next(c.p(), () -> Vfx.scaleTo(seed, 8f, 40));
                    Fx.sound(c.w(), at, ModSounds.POWER_CHARGE, 4f, 0.6f);
                    Scheduler.repeat(c.p(), 40, age -> {
                        for (LivingEntity e : foes) {
                            if (!e.isAlive()) continue;
                            Targets.setVel(e, at.subtract(e.getEntityPos()).multiply(0.12));
                        }
                        Fx.sphereVel(c.w(), Fx.dust(rainbow(age * 0.03), 1.2f), at, 12, 20, -0.6);
                    });
                    Scheduler.later(c.p(), 42, () -> {
                        Vfx.kill(seed);
                        MythicPowers.flash(c, at, Vfx.Sprite.FLARE, 0xFFFFFF, 50f, 3, 3, 20);
                        for (int i = 0; i < 4; i++) {
                            int ii = i;
                            Scheduler.later(c.p(), i * 4, () -> MythicPowers.flash(c, at, Vfx.Sprite.SHELL, rainbow(ii * 0.25), 60f - ii * 10, 18, 2, 10));
                        }
                        MythicPowers.ringWave(c, at, 0xFFFFFF, 140f, 28, new Quaternionf());
                        MythicPowers.ringWave(c, at, col, 100f, 24, new Quaternionf().rotateX(0.7f));
                        for (LivingEntity e : Targets.enemies(c, at, c.r(22))) {
                            Targets.hit(c, e, c.dmg(250));
                            Targets.knockFrom(e, at, 3.5, 1.5);
                        }
                        c.w().createExplosion(c.p(), at.x, at.y, at.z, 9f, World.ExplosionSourceType.TNT);
                        Fx.sound(c.w(), at, ModSounds.SUPERNOVA_BLAST, 10f, 0.6f);
                    });
                    return true;
                });
    }

    // ------------------------------------------------------------------ REAPER
    private static void reaper() {
        int col = 0x3CFFB0;
        mythic("reaper", "Reaper", col, "Harvest the souls of your enemies.")
                .primary("Soul Scythe", "A huge sweep of the scythe cuts everything in front of you and feeds you their life.", 60, c -> {
                    Kit.cone(c, c.r(7), 70, c.dmg(40), col, ParticleTypes.SOUL, 1.0, Kit.lifesteal(c, c.dmg(2)));
                    Vec3d eye = c.eye();
                    for (int i = -3; i <= 3; i++) {
                        double a = Math.toRadians(c.p().getYaw() + i * 20);
                        Vec3d tip = eye.add(-Math.sin(a) * 5, -0.6, Math.cos(a) * 5);
                        Fx.p(c.w(), ParticleTypes.SWEEP_ATTACK, tip, 1, 0, 0);
                        Fx.p(c.w(), ParticleTypes.SOUL_FIRE_FLAME, tip, 4, 0.2, 0.02);
                    }
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.5f, 0.6f);
                    Fx.sound(c.w(), c.pos(), SoundEvents.PARTICLE_SOUL_ESCAPE, 2f, 0.8f);
                    return true;
                })
                .secondary("Soul Siphon", "Rip the souls out of every enemy nearby to heal yourself.", 240, c -> {
                    List<LivingEntity> foes = Targets.enemies(c, c.pos(), c.r(14));
                    if (foes.isEmpty()) return false;
                    float heal = 0;
                    for (LivingEntity e : foes) {
                        Targets.hit(c, e, c.dmg(15));
                        Fx.line(c.w(), ParticleTypes.SOUL, e.getEntityPos().add(0, 1, 0), c.chest(), 0.5, 1, 0.05);
                        heal += 3;
                    }
                    c.p().heal(Math.min(20, heal));
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_WARDEN_HEARTBEAT, 2f, 0.8f);
                    return true;
                })
                .third("Wraith Form", "Become a wraith: invisible, fast and deadly. Monsters lose track of you.", 900, c -> {
                    int dur = c.dur(240);
                    Kit.buff(c, dur, col, Kit.fx(StatusEffects.INVISIBILITY, dur, 0), Kit.fx(StatusEffects.SPEED, dur, 2),
                            Kit.fx(StatusEffects.STRENGTH, dur, 2));
                    for (MobEntity m : c.w().getEntitiesByClass(MobEntity.class, Box.of(c.pos(), 64, 32, 64), x -> x.getTarget() == c.p())) m.setTarget(null);
                    Scheduler.repeat(c.p(), dur, age -> {
                        if (age % 3 == 0) Fx.p(c.w(), ParticleTypes.SOUL, c.p().getEntityPos().add(0, 0.5, 0), 1, 0.3, 0.02);
                    });
                    return true;
                })
                .ultimate("Death's Door", "Every enemy around you that is below half health dies instantly. The rest are badly hurt.", 1400, c -> {
                    List<LivingEntity> foes = new ArrayList<>(Targets.enemies(c, c.pos(), c.r(40)));
                    if (foes.isEmpty()) return false;
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_WITHER_SPAWN, 1.5f, 0.5f);
                    MythicPowers.ringWave(c, c.pos().add(0, 0.2, 0), col, (float) c.r(40) * 2, 20, new Quaternionf());
                    Scheduler.repeat(c.p(), foes.size() / 2 + 2, age -> {
                        for (int i = age * 2; i < Math.min(foes.size(), age * 2 + 2); i++) {
                            LivingEntity e = foes.get(i);
                            if (!e.isAlive()) continue;
                            MythicPowers.pillar(c, e.getEntityPos(), col, 2.5f, 20f, 2, 4, 8);
                            Fx.p(c.w(), ParticleTypes.SCULK_SOUL, e.getEntityPos().add(0, 1, 0), 20, 0.4, 0.1);
                            boolean execute = e.getHealth() <= e.getMaxHealth() * 0.5f && e.getMaxHealth() < 300;
                            Targets.hit(c, e, execute ? e.getHealth() + 1000f : c.dmg(60));
                        }
                    });
                    return true;
                });
    }

    // ------------------------------------------------------------------ GENESIS
    private static void genesis() {
        int col = 0x4CFF6A;
        BlockState roots = Blocks.MANGROVE_ROOTS.getDefaultState();
        mythic("genesis", "Genesis", col, "The power that grows worlds.")
                .primary("Thorn Eruption", "Giant thorned roots burst out of the ground in a line.", 80, c -> {
                    Kit.spikeLine(c, roots, 12, 1.8, 4f, c.dmg(30), col, Kit.effect(StatusEffects.POISON, 100, 2));
                    return true;
                })
                .secondary("Verdant Surge", "Life surges through you: full heal, cleanse and strong regeneration.", 400, c -> {
                    c.p().setHealth(c.p().getMaxHealth());
                    for (StatusEffectInstance inst : new ArrayList<>(c.p().getStatusEffects())) {
                        if (inst.getEffectType().value().getCategory() == StatusEffectCategory.HARMFUL) c.p().removeStatusEffect(inst.getEffectType());
                    }
                    int dur = c.dur(300);
                    Kit.buff(c, dur, col, Kit.fx(StatusEffects.REGENERATION, dur, 2), Kit.fx(StatusEffects.ABSORPTION, dur, 3));
                    ExtraAbilities.growAround(c, c.p().getBlockPos(), (int) c.r(10), 60);
                    return true;
                })
                .third("Rooting Vines", "Vines trap every enemy in an area so they can't move, and poison them.", 400, c -> {
                    Vec3d at = Targets.lookPoint(c, c.r(30));
                    for (int i = 0; i < 8; i++) Kit.spikes(c, at.add(Fx.rand(-5, 5), 0, Fx.rand(-5, 5)), roots, (float) Fx.rand(1.5, 3), c.dur(120));
                    Kit.zone(c, at, c.r(8), c.dur(120), 10, col, ParticleTypes.HAPPY_VILLAGER, e -> {
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 20, 9));
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 40, 1));
                        Targets.hit(c, e, c.dmg(4));
                    });
                    Fx.sound(c.w(), at, SoundEvents.BLOCK_ROOTS_BREAK, 2f, 0.5f);
                    return true;
                })
                .ultimate("World Tree", "Grow a giant tree where you aim. Its roots impale every enemy around it.", 1800, c -> {
                    Vec3d at = Targets.ground(c.w(), Targets.lookPoint(c, c.r(32)));
                    BlockPos base = BlockPos.ofFloored(at);
                    BlockState log = Blocks.OAK_LOG.getDefaultState();
                    BlockState leaves = Blocks.OAK_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true);
                    int height = 16;
                    Fx.sound(c.w(), at, SoundEvents.BLOCK_ROOTS_PLACE, 3f, 0.4f);
                    Scheduler.repeat(c.p(), height + 8, age -> {
                        if (age < height) {
                            for (int x = 0; x <= 1; x++) for (int z = 0; z <= 1; z++) place(c, base.add(x, age, z), log);
                            Fx.p(c.w(), ParticleTypes.HAPPY_VILLAGER, Vec3d.ofCenter(base.up(age)), 10, 1, 0);
                            Fx.sound(c.w(), Vec3d.ofCenter(base.up(age)), SoundEvents.BLOCK_WOOD_PLACE, 1f, 0.6f);
                        } else {
                            int layer = age - height;
                            BlockPos top = base.up(height - 2);
                            int r = 7 - Math.abs(layer - 3);
                            for (int x = -r; x <= r + 1; x++) for (int z = -r; z <= r + 1; z++) {
                                double dx = x - 0.5, dz = z - 0.5;
                                if (dx * dx + dz * dz <= r * r) place(c, top.add(x, layer - 3, z), leaves);
                            }
                        }
                    });
                    Scheduler.later(c.p(), 10, () -> {
                        for (LivingEntity e : Targets.enemies(c, at, c.r(30))) {
                            Kit.spikes(c, e.getEntityPos(), roots, 4f, 40);
                            Targets.hit(c, e, c.dmg(120));
                            e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 9));
                            Targets.push(e, new Vec3d(0, 0.8, 0));
                        }
                        c.p().setHealth(c.p().getMaxHealth());
                    });
                    MythicPowers.ringWave(c, at.add(0, 0.2, 0), col, (float) c.r(30) * 2, 20, new Quaternionf());
                    return true;
                });
    }

    private static void place(Ctx c, BlockPos bp, BlockState state) {
        BlockState old = c.w().getBlockState(bp);
        if (old.isAir() || old.isReplaceable()) c.w().setBlockState(bp, state);
    }

    // ------------------------------------------------------------------ REALITY WARPER
    private static void reality() {
        int col = 0xFF4FD8;
        mythic("reality", "Reality Warper", col, "Rewrite the rules of the world.")
                .primary("Reality Slash", "Cut reality itself: a long slash that hits everything along it.", 80, c -> {
                    double len = c.r(32);
                    Vec3d look = c.look();
                    Vec3d mid = c.eye().add(look.multiply(len / 2)).add(0, -0.3, 0);
                    DisplayEntity cut = Vfx.sprite(c.w(), mid, Vfx.Sprite.PILLAR, col, DisplayEntity.BillboardMode.FIXED, 0.01f, 16);
                    Quaternionf q = new Quaternionf().rotationTo(new Vector3f(0, 1, 0), new Vector3f((float) look.x, (float) look.y, (float) look.z));
                    Vfx.next(c.p(), () -> Vfx.scaleTo(cut, new Vector3f(1.2f, (float) len, 1.2f), q, 2));
                    Scheduler.later(c.p(), 8, () -> Vfx.scaleTo(cut, new Vector3f(0.01f, (float) len, 0.01f), q, 6));
                    Kit.line(c, len, 1.8, c.dmg(50), col, ParticleTypes.END_ROD, Kit.none());
                    Fx.sound(c.w(), c.pos(), SoundEvents.ITEM_TRIDENT_THROW, 2f, 1.8f);
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_ILLUSIONER_MIRROR_MOVE, 1.5f, 0.6f);
                    return true;
                })
                .secondary("Glitch Step", "Glitch through space behind three enemies, striking each.", 200, c -> {
                    List<LivingEntity> foes = new ArrayList<>(Targets.enemies(c, c.pos(), c.r(18)));
                    if (foes.isEmpty()) return false;
                    for (int i = 0; i < Math.min(3, foes.size()); i++) {
                        LivingEntity e = foes.get(Fx.random().nextInt(foes.size()));
                        int ii = i;
                        Scheduler.later(c.p(), i * 4, () -> {
                            ExtraAbilities.blinkHit(c, e, c.dmg(30), ii % 2 == 0 ? col : 0x40FFF0);
                            Fx.p(c.w(), Fx.dust(ii % 2 == 0 ? 0x40FFF0 : col, 1.6f), e.getEntityPos().add(0, 1, 0), 30, 0.6, 0);
                        });
                    }
                    return true;
                })
                .third("Distortion Field", "Inside this field, gravity and direction go crazy for monsters.", 600, c -> {
                    Vec3d at = c.pos();
                    int dur = c.dur(160);
                    PowerManager.effectLasts(dur);
                    Kit.zone(c, at, c.r(12), dur, 20, col, ParticleTypes.REVERSE_PORTAL, e -> Targets.hit(c, e, c.dmg(6)));
                    Scheduler.repeat(c.p(), dur, age -> {
                        if (age % 4 != 0) return;
                        for (LivingEntity e : Targets.enemies(c, at, c.r(12))) {
                            Targets.setVel(e, new Vec3d(Fx.rand(-0.8, 0.8), Fx.rand(-0.2, 0.9), Fx.rand(-0.8, 0.8)));
                            Fx.p(c.w(), Fx.dust(age % 8 == 0 ? col : 0x40FFF0, 1.2f), e.getEntityPos().add(0, 1, 0), 6, 0.4, 0);
                        }
                    });
                    return true;
                })
                .ultimate("Erase", "Reality forgets every monster around you. Bosses still take a massive hit.", 1800, c -> {
                    Vec3d at = c.chest();
                    double r = c.r(32);
                    MythicPowers.flash(c, at, Vfx.Sprite.SHELL, 0xFFFFFF, (float) r * 2, 14, 6, 14);
                    MythicPowers.flash(c, at, Vfx.Sprite.FLARE, col, (float) r, 8, 6, 14);
                    MythicPowers.ringWave(c, c.pos().add(0, 0.3, 0), 0xFFFFFF, (float) r * 2.3f, 18, new Quaternionf());
                    Fx.sound(c.w(), at, SoundEvents.BLOCK_BEACON_DEACTIVATE, 4f, 2f);
                    Fx.sound(c.w(), at, ModSounds.SMITE, 4f, 0.5f);
                    Scheduler.later(c.p(), 14, () -> {
                        for (LivingEntity e : Targets.enemies(c, at, r)) {
                            boolean boss = e.getMaxHealth() >= 200;
                            Fx.p(c.w(), Fx.dust(0xFFFFFF, 2f), e.getEntityPos().add(0, 1, 0), 40, 0.5, 0.05);
                            Fx.p(c.w(), Fx.dust(col, 1.2f), e.getEntityPos().add(0, 1, 0), 20, 0.5, 0.05);
                            Targets.hit(c, e, boss ? c.dmg(300) : e.getHealth() + 2000f);
                        }
                    });
                    return true;
                });
    }
}
