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
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.Fertilizable;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Tier 3: strong, expensive powers. */
public final class MasterPowers {

    private MasterPowers() {
    }

    public static void register() {
        // ------------------------------------------------------------- INFERNO
        int inferno = 0xFF3B00;
        Powers.add(new Power("inferno", "Inferno", inferno, Tier.MASTER, "Living, roaring fire."))
                .primary("Fireball Barrage", "Launch a volley of exploding fireballs.", 100, c -> {
                    int count = 3 + c.level();
                    int power = c.level() >= 3 ? 2 : 1;
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_GHAST_WARN, 0.6f, 1.4f);
                    Scheduler.repeat(c.p(), count * 3, age -> {
                        if (age % 3 != 0) return;
                        Vec3d look = c.p().getRotationVector();
                        Vec3d dir = look.add(Fx.rand(-0.08, 0.08), Fx.rand(-0.05, 0.05), Fx.rand(-0.08, 0.08)).normalize();
                        Vec3d spawn = c.p().getEyePos().add(look.multiply(1.6));
                        FireballEntity fb = new FireballEntity(c.w(), c.p(), dir, power);
                        fb.setPosition(spawn);
                        c.w().spawnEntity(fb);
                        Fx.p(c.w(), ParticleTypes.FLAME, spawn, 20, 0.2, 0.08);
                        Fx.p(c.w(), Fx.dust(inferno, 1.8f), spawn, 8, 0.2, 0);
                        Fx.sound(c.w(), spawn, SoundEvents.ENTITY_GHAST_SHOOT, 0.8f, 0.9f + age * 0.02f);
                    });
                    return true;
                })
                .secondary("Flame Pillars", "Pillars of fire erupt under every enemy near you.", 240, c -> {
                    List<LivingEntity> targets = new ArrayList<>(Targets.enemies(c, c.pos(), c.r(14)));
                    if (targets.isEmpty()) {
                        c.p().sendMessage(net.minecraft.text.Text.literal("No enemies nearby."), true);
                        return false;
                    }
                    targets.sort(Comparator.comparingDouble(e -> e.squaredDistanceTo(c.p())));
                    int max = 6 + c.level() * 2;
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_BLAZE_AMBIENT, 1f, 0.5f);
                    for (int i = 0; i < Math.min(max, targets.size()); i++) {
                        LivingEntity e = targets.get(i);
                        Vec3d base = Targets.ground(c.w(), e.getEntityPos());
                        Scheduler.repeat(c.p(), 30, age -> {
                            if (age < 10) {
                                Fx.ring(c.w(), Fx.dust(inferno, 1.4f), base.add(0, 0.1, 0), 1.4 - age * 0.1, 20, age * 0.4);
                                Fx.p(c.w(), ParticleTypes.SMOKE, base, 4, 0.5, 0.02);
                                return;
                            }
                            if (age == 10) {
                                Fx.sound(c.w(), base, SoundEvents.ITEM_FIRECHARGE_USE, 1.2f, 0.6f);
                                if (e.isAlive()) {
                                    Targets.hit(c, e, c.dmg(8));
                                    e.setOnFireFor(8);
                                    Targets.push(e, new Vec3d(0, 0.9, 0));
                                }
                                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                                    BlockPos fp = BlockPos.ofFloored(base).add(dx, 0, dz);
                                    if (c.w().getBlockState(fp).isAir() && Blocks.FIRE.getDefaultState().canPlaceAt(c.w(), fp)
                                            && Fx.random().nextFloat() < 0.6f) {
                                        c.w().setBlockState(fp, Blocks.FIRE.getDefaultState());
                                    }
                                }
                            }
                            double h = Math.min(7, (age - 9) * 1.2);
                            Fx.column(c.w(), ParticleTypes.FLAME, base, h, 0.8, 30);
                            Fx.column(c.w(), Fx.dust(0xFFB000, 2.0f), base, h, 0.6, 10);
                            Fx.column(c.w(), ParticleTypes.LAVA, base, 1, 0.6, 2);
                            Fx.p(c.w(), ParticleTypes.LARGE_SMOKE, base.add(0, h, 0), 3, 0.4, 0.02);
                        });
                    }
                    return true;
                });

        // ------------------------------------------------------------- TEMPEST
        int tempest = 0x8A7CFF;
        Powers.add(new Power("tempest", "Tempest", tempest, Tier.MASTER, "The storm obeys you."))
                .primary("Call Lightning", "Bring a lightning bolt down where you aim.", 60, c -> {
                    Vec3d at = Targets.lookPoint(c, c.r(48));
                    Fx.zigzag(c.w(), ParticleTypes.ELECTRIC_SPARK, c.chest(), at.add(0, 1, 0), 8, 0.5);
                    World2.lightning(c, at, false);
                    for (LivingEntity e : Targets.enemies(c, at, 3.5)) Targets.hit(c, e, c.dmg(6));
                    Fx.p(c.w(), ParticleTypes.ELECTRIC_SPARK, at.add(0, 1, 0), 60, 1, 0.5);
                    return true;
                })
                .secondary("Thunderstorm", "Summon a storm that strikes every enemy around you.", 400, c -> {
                    double r = c.r(20);
                    int strikes = 8 + 2 * c.level();
                    Vec3d center = c.pos();
                    Fx.sound(c.w(), center, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 2f, 0.6f);
                    Scheduler.repeat(c.p(), 80, age -> {
                        Vec3d cloud = c.p().getEntityPos().add(0, 12, 0);
                        for (int i = 0; i < 25; i++) {
                            double a = Fx.random().nextDouble() * Math.PI * 2;
                            double rr = Math.sqrt(Fx.random().nextDouble()) * r * 0.8;
                            Vec3d pt = cloud.add(Math.cos(a) * rr, Fx.rand(-1, 1), Math.sin(a) * rr);
                            Fx.p(c.w(), Fx.dust(age % 10 < 2 ? 0xE0E0FF : 0x2A2A3A, 4.0f), pt, 1, 0.3, 0);
                        }
                        if (age % 20 == 0) Fx.p(c.w(), ParticleTypes.ELECTRIC_SPARK, cloud, 40, r * 0.4, 1, r * 0.4, 0.2);
                        int step = Math.max(1, 70 / strikes);
                        if (age >= 10 && (age - 10) % step == 0 && (age - 10) / step < strikes) {
                            List<LivingEntity> foes = Targets.enemies(c, c.p().getEntityPos(), r);
                            Vec3d at;
                            if (!foes.isEmpty()) {
                                at = foes.get(Fx.random().nextInt(foes.size())).getEntityPos();
                            } else {
                                double a = Fx.random().nextDouble() * Math.PI * 2;
                                double rr = 5 + Fx.random().nextDouble() * (r - 5);
                                at = Targets.ground(c.w(), c.p().getEntityPos().add(Math.cos(a) * rr, 0, Math.sin(a) * rr));
                            }
                            World2.lightning(c, at, true);
                            Fx.p(c.w(), ParticleTypes.ELECTRIC_SPARK, at.add(0, 1, 0), 40, 1, 0.4);
                            for (LivingEntity e : Targets.enemies(c, at, 3)) {
                                Targets.hit(c, e, c.dmg(10));
                                e.setOnFireFor(4);
                            }
                        }
                    });
                    return true;
                });

        // ------------------------------------------------------------- QUAKE
        int quake = 0xB5651D;
        Powers.add(new Power("quake", "Quake", quake, Tier.MASTER, "Shake the earth itself. Breaks blocks!"))
                .primary("Earthshatter", "A shockwave tears forward through the ground, launching enemies.", 120, c -> {
                    Vec3d flat = new Vec3d(c.look().x, 0, c.look().z);
                    if (flat.lengthSquared() < 1e-4) flat = new Vec3d(0, 0, 1);
                    Vec3d d = flat.normalize();
                    Vec3d start = c.pos();
                    int steps = (int) Math.round(c.r(16));
                    Set<LivingEntity> hit = new HashSet<>();
                    Fx.sound(c.w(), start, SoundEvents.ENTITY_RAVAGER_ROAR, 0.8f, 0.6f);
                    Scheduler.repeat(c.p(), steps, age -> {
                        Vec3d at = Targets.ground(c.w(), start.add(d.multiply(2 + age)));
                        BlockPos below = BlockPos.ofFloored(at).down();
                        BlockState gs = c.w().getBlockState(below);
                        if (gs.isAir()) gs = Blocks.DIRT.getDefaultState();
                        Fx.p(c.w(), Fx.block(gs), at, 50, 0.8, 0.3, 0.8, 0.3);
                        Fx.p(c.w(), ParticleTypes.EXPLOSION, at, 1, 0.2, 0);
                        Fx.p(c.w(), Fx.dust(quake, 2.0f), at.add(0, 0.5, 0), 12, 0.7, 0);
                        if (age % 2 == 0) Fx.sound(c.w(), at, SoundEvents.ENTITY_GENERIC_EXPLODE, 0.5f, 1.3f);
                        // tear a trench
                        for (int s = -1; s <= 1; s++) {
                            BlockPos bp = below.add((int) Math.round(-d.z * s), 0, (int) Math.round(d.x * s));
                            if (Fx.random().nextFloat() < 0.75f) World2.wreck(c, bp, 3.0f, false);
                        }
                        for (LivingEntity e : Targets.enemies(c, at, 2.5)) {
                            if (!hit.add(e)) continue;
                            Targets.hit(c, e, c.dmg(8));
                            Targets.push(e, new Vec3d(d.x * 0.4, 1.0, d.z * 0.4));
                        }
                    });
                    return true;
                })
                .secondary("Seismic Slam", "Leap up and crash down, blasting a crater around you.", 300, c -> {
                    Targets.setVel(c.p(), new Vec3d(c.look().x * 0.3, 1.3, c.look().z * 0.3));
                    Fx.p(c.w(), ParticleTypes.CLOUD, c.pos(), 30, 0.5, 0.1);
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_BREEZE_JUMP, 1f, 0.6f);
                    boolean[] slammed = {false};
                    Scheduler.run(c.p(), age -> {
                        c.p().fallDistance = 0;
                        Vec3d at = c.p().getEntityPos();
                        Fx.p(c.w(), Fx.dust(quake, 1.5f), at, 4, 0.3, 0);
                        if (age == 12) Targets.setVel(c.p(), new Vec3d(0, -2.5, 0));
                        if (age > 12 && (c.p().isOnGround() || age > 80) && !slammed[0]) {
                            slammed[0] = true;
                            double r = c.r(8);
                            int crater = 2 + c.level() / 2;
                            BlockPos center = c.p().getBlockPos();
                            for (BlockPos bp : BlockPos.iterate(center.add(-crater, -crater, -crater), center.add(crater, 0, crater))) {
                                if (bp.getSquaredDistance(center) <= crater * crater && Fx.random().nextFloat() < 0.85f) {
                                    World2.wreck(c, bp.toImmutable(), 3.0f, false);
                                }
                            }
                            BlockState gs = c.w().getBlockState(center.down(crater + 1));
                            if (gs.isAir()) gs = Blocks.STONE.getDefaultState();
                            Fx.shockwave(c.p(), c.w(), Fx.block(gs), at.add(0, 0.2, 0), r, 8, 80);
                            Fx.shockwave(c.p(), c.w(), ParticleTypes.EXPLOSION, at.add(0, 0.5, 0), r, 8, 16);
                            Fx.p(c.w(), ParticleTypes.EXPLOSION_EMITTER, at, 1, 0, 0);
                            Fx.p(c.w(), Fx.block(gs), at, 200, 2, 0.5, 2, 0.5);
                            Fx.sound(c.w(), at, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.5f, 0.6f);
                            Fx.sound(c.w(), at, SoundEvents.BLOCK_ANVIL_LAND, 1.0f, 0.4f);
                            for (LivingEntity e : Targets.enemies(c, at, r)) {
                                Targets.hit(c, e, c.dmg(14));
                                Targets.knockFrom(e, at, 1.6, 0.9);
                            }
                            c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 10, 4, false, false, false));
                            return true;
                        }
                        return age > 100;
                    });
                    return true;
                });

        // ------------------------------------------------------------- EXCAVATOR
        int excavator = 0xFFC93C;
        Powers.add(new Power("excavator", "Excavator", excavator, Tier.MASTER, "Tunnels and ores, instantly."))
                .primary("Bore", "Drill a big tunnel where you look. Drops go into your inventory.", 60, c -> {
                    Direction dir = Direction.getFacing(c.look());
                    int half = c.level() >= 4 ? 2 : 1;
                    int depth = 8 + 2 * c.level();
                    BlockPos feet = c.p().getBlockPos();
                    BlockPos origin = switch (dir) {
                        case DOWN -> feet.down();
                        case UP -> feet.up(2);
                        default -> feet.up().offset(dir);
                    };
                    Direction.Axis axis = dir.getAxis();
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_BEACON_ACTIVATE, 0.6f, 2f);
                    Scheduler.repeat(c.p(), depth, age -> {
                        BlockPos center = origin.offset(dir, age);
                        int mined = 0;
                        for (int a = -half; a <= half; a++) {
                            for (int b = -half; b <= half; b++) {
                                BlockPos bp = switch (axis) {
                                    case X -> center.add(0, a, b);
                                    case Z -> center.add(a, b, 0);
                                    default -> center.add(a, 0, b);
                                };
                                if (World2.mineToInventory(c, bp, 50f)) mined++;
                            }
                        }
                        Vec3d cv = Vec3d.ofCenter(center);
                        Fx.ring(c.w(), Fx.dust(excavator, 1.5f), cv, half + 0.6, 24, age * 0.5);
                        Fx.p(c.w(), ParticleTypes.ELECTRIC_SPARK, cv, 10, half * 0.6, 0.1);
                        if (mined > 0 && age % 2 == 0) Fx.sound(c.w(), cv, SoundEvents.BLOCK_STONE_BREAK, 1f, 0.8f);
                    });
                    return true;
                })
                .secondary("Ore Blast", "Rip every ore near you out of the ground and into your inventory.", 300, c -> {
                    int r = (int) Math.round(4 + c.level() * 1.5);
                    BlockPos center = c.p().getBlockPos();
                    List<BlockPos> ores = new ArrayList<>();
                    for (BlockPos bp : BlockPos.iterate(center.add(-r, -r, -r), center.add(r, r, r))) {
                        if (bp.getSquaredDistance(center) > r * r) continue;
                        if (c.w().getBlockState(bp).isIn(ConventionalBlockTags.ORES)) ores.add(bp.toImmutable());
                    }
                    Fx.shockwave(c.p(), c.w(), Fx.dust(excavator, 1.6f), c.pos().add(0, 0.2, 0), r, 10, 70);
                    Fx.sphereVel(c.w(), ParticleTypes.ELECTRIC_SPARK, c.chest(), r, 100, -0.8);
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_BEACON_POWER_SELECT, 1f, 0.6f);
                    if (ores.isEmpty()) {
                        c.p().sendMessage(net.minecraft.text.Text.literal("No ores within " + r + " blocks."), true);
                        return true;
                    }
                    ores.sort(Comparator.comparingDouble(bp -> bp.getSquaredDistance(center)));
                    int perTick = 6;
                    Scheduler.repeat(c.p(), (ores.size() + perTick - 1) / perTick, age -> {
                        for (int i = age * perTick; i < Math.min(ores.size(), (age + 1) * perTick); i++) {
                            BlockPos bp = ores.get(i);
                            Vec3d ov = Vec3d.ofCenter(bp);
                            Fx.line(c.w(), Fx.fade(excavator, 0xFFFFFF, 0.8f), ov, c.p().getEntityPos().add(0, 1, 0), 0.5, 1, 0);
                            World2.mineToInventory(c, bp, 50f);
                        }
                        if (age % 2 == 0) Fx.sound(c.w(), c.p().getEntityPos(), SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f, 1.2f + Fx.random().nextFloat() * 0.5f);
                    });
                    c.p().sendMessage(net.minecraft.text.Text.literal("Ore Blast: " + ores.size() + " ores!").withColor(excavator), true);
                    return true;
                });

        // ------------------------------------------------------------- LIFE BLOOM
        int bloom = 0xFF8AD8;
        Powers.add(new Power("lifebloom", "Life Bloom", bloom, Tier.MASTER, "Overflowing life force."))
                .primary("Rejuvenate", "Fully heal, cleanse bad effects, fill hunger and gain extra hearts.", 400, c -> {
                    c.p().setHealth(c.p().getMaxHealth());
                    PowerManager.effectLasts(c.dur(200));
                    for (StatusEffectInstance inst : new ArrayList<>(c.p().getStatusEffects())) {
                        if (inst.getEffectType().value().getCategory() == StatusEffectCategory.HARMFUL) {
                            c.p().removeStatusEffect(inst.getEffectType());
                        }
                    }
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, c.dur(200), 1));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, c.dur(2400), Math.min(4, c.level())));
                    c.p().getHungerManager().setFoodLevel(20);
                    c.p().getHungerManager().setSaturationLevel(10f);
                    c.p().extinguish();
                    Scheduler.repeat(c.p(), 40, age -> {
                        Vec3d at = c.p().getEntityPos();
                        Fx.spiral(c.w(), Fx.dust(bloom, 1.4f), at, 1.4 - age * 0.02, 2.8, 2.5, 36, age * 0.3);
                        Fx.spiral(c.w(), Fx.dust(0xFFFFFF, 0.9f), at, 1.1 - age * 0.02, 2.8, 2.5, 18, age * 0.3 + Math.PI);
                        if (age % 4 == 0) Fx.p(c.w(), ParticleTypes.HEART, at.add(0, 2.2, 0), 2, 0.5, 0);
                    });
                    Fx.p(c.w(), ParticleTypes.TOTEM_OF_UNDYING, c.chest(), 100, 0.5, 0.6);
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_BEACON_ACTIVATE, 1f, 1.6f);
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_PLAYER_LEVELUP, 0.7f, 1.6f);
                    return true;
                })
                .secondary("Sanctuary", "Create a holy garden: heals you, burns monsters, grows crops.", 600, c -> {
                    Vec3d center = c.pos();
                    double r = c.r(8);
                    int dur = c.dur(200);
                    PowerManager.effectLasts(dur);
                    Fx.sound(c.w(), center, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 1.5f, 0.8f);
                    Scheduler.repeat(c.p(), dur, age -> {
                        Fx.ring(c.w(), Fx.dust(bloom, 1.6f), center.add(0, 0.15, 0), r, 64, age * 0.05);
                        Fx.ring(c.w(), Fx.dust(0x9CFF9C, 1.2f), center.add(0, 0.15, 0), r - 0.5, 48, -age * 0.05);
                        Fx.column(c.w(), ParticleTypes.HAPPY_VILLAGER, center, 3, r, 6);
                        Fx.column(c.w(), Fx.dust(0xFFF0FA, 0.7f), center, 4, r, 10);
                        if (age % 20 == 0) {
                            if (c.p().getEntityPos().squaredDistanceTo(center) <= r * r) {
                                c.p().heal(c.dmg(2));
                                Fx.p(c.w(), ParticleTypes.HEART, c.p().getEntityPos().add(0, 2, 0), 2, 0.3, 0);
                            }
                            for (LivingEntity e : Targets.enemies(c, center, r)) {
                                Targets.hit(c, e, c.dmg(e.getType().isIn(EntityTypeTags.UNDEAD) ? 5 : 3));
                                Fx.p(c.w(), ParticleTypes.END_ROD, e.getEntityPos().add(0, 1, 0), 10, 0.3, 0.05);
                            }
                            BlockPos bc = BlockPos.ofFloored(center);
                            int rr = (int) r;
                            for (int i = 0; i < 25; i++) {
                                BlockPos bp = bc.add(Fx.random().nextInt(rr * 2 + 1) - rr, Fx.random().nextInt(5) - 2, Fx.random().nextInt(rr * 2 + 1) - rr);
                                BlockState st = c.w().getBlockState(bp);
                                if (st.isOf(Blocks.GRASS_BLOCK) || st.isOf(Blocks.MOSS_BLOCK)) continue;
                                if (st.getBlock() instanceof Fertilizable f && f.isFertilizable(c.w(), bp, st)) {
                                    f.grow(c.w(), c.w().getRandom(), bp, st);
                                    Fx.p(c.w(), ParticleTypes.HAPPY_VILLAGER, Vec3d.ofCenter(bp), 5, 0.3, 0);
                                }
                            }
                        }
                    });
                    return true;
                });

        // ------------------------------------------------------------- GRAVITY
        int gravity = 0x7A5CFF;
        Powers.add(new Power("gravity", "Gravity", gravity, Tier.MASTER, "Up and down are yours to decide."))
                .primary("Gravity Well", "Lift every enemy into the air... then slam them down.", 160, c -> {
                    List<LivingEntity> foes = Targets.enemies(c, c.pos(), c.r(12));
                    if (foes.isEmpty()) {
                        c.p().sendMessage(net.minecraft.text.Text.literal("No enemies nearby."), true);
                        return false;
                    }
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_SHULKER_SHOOT, 1f, 0.5f);
                    for (LivingEntity e : foes) {
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 40, 3));
                    }
                    Scheduler.repeat(c.p(), 56, age -> {
                        for (LivingEntity e : foes) {
                            if (!e.isAlive()) continue;
                            Vec3d at = e.getEntityPos().add(0, e.getHeight() / 2, 0);
                            if (age < 44) {
                                Fx.ring(c.w(), Fx.dust(gravity, 1.2f), at, 0.9, 12, age * 0.4);
                                Fx.p(c.w(), ParticleTypes.REVERSE_PORTAL, at, 3, 0.3, 0.02);
                            } else if (age == 44) {
                                e.removeStatusEffect(StatusEffects.LEVITATION);
                                Targets.setVel(e, new Vec3d(0, -3.2, 0));
                                Fx.line(c.w(), Fx.dust(gravity, 1.6f), at, at.add(0, -6, 0), 0.3, 1, 0.1);
                            } else if (age == 50) {
                                Targets.hit(c, e, c.dmg(10));
                                Fx.p(c.w(), ParticleTypes.EXPLOSION, e.getEntityPos(), 1, 0, 0);
                                Fx.ring(c.w(), Fx.dust(gravity, 1.8f), e.getEntityPos().add(0, 0.2, 0), 1.5, 20, 0);
                            }
                        }
                        if (age == 44) Fx.sound(c.w(), c.p().getEntityPos(), SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 0.5f, 1.4f);
                    });
                    return true;
                })
                .secondary("Anti-Gravity", "Launch upward. Float, leap huge distances and never take fall damage.", 300, c -> {
                    int dur = c.dur(400);
                    PowerManager.effectLasts(dur);
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, dur, 3));
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, dur, 0));
                    Targets.setVel(c.p(), new Vec3d(c.look().x * 0.5, 1.2, c.look().z * 0.5));
                    Fx.sphereVel(c.w(), Fx.dust(gravity, 1.5f), c.pos().add(0, 0.5, 0), 0.3, 80, 0.5);
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_SHULKER_BULLET_HIT, 1f, 0.6f);
                    Scheduler.repeat(c.p(), dur, age -> {
                        if (age % 2 == 0) {
                            Vec3d at = c.p().getEntityPos();
                            Fx.ring(c.w(), Fx.dust(gravity, 0.9f), at.add(0, 0.05, 0), 0.6, 10, age * 0.3);
                            Fx.p(c.w(), ParticleTypes.REVERSE_PORTAL, at, 1, 0.3, 0.01);
                        }
                    });
                    return true;
                });
    }
}
