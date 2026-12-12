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
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.passive.HorseEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Ten new powers: Mirage, Sandstorm (Adept), Architect, Beastmaster, Crystal (Master),
 * Necromancer, Puppeteer, Lunar, Forge (Legendary) and Constellation (Mythic).
 */
public final class ExpansionPowers {

    private ExpansionPowers() {
    }

    private static Vec3d flat(Ctx c) {
        Vec3d l = c.look();
        Vec3d f = new Vec3d(l.x, 0, l.z);
        return f.lengthSquared() < 1e-4 ? new Vec3d(0, 0, 1) : f.normalize();
    }

    private static Quaternionf aimRot(Vec3d dir) {
        return new Quaternionf().rotationTo(0, 1, 0, (float) dir.x, (float) dir.y, (float) dir.z);
    }

    public static void register() {
        mirage();
        sandstorm();
        architect();
        beastmaster();
        crystal();
        necromancer();
        puppeteer();
        lunar();
        forge();
        constellation();
    }

    // ================================================================== MIRAGE (Adept)
    private static void mirage() {
        int col = 0xFF9CF0;
        Powers.add(new Power("mirage", "Mirage", col, Tier.ADEPT, "Illusions and tricks."))
                .primary("Mirror Image", "Three glowing illusions of you appear. Monsters chase them, and they burst when touched.", 240, c -> {
                    int life = c.dur(200);
                    Vec3d f = flat(c);
                    for (int i = 0; i < 3; i++) {
                        double a = (i - 1) * 0.9;
                        Vec3d dir = new Vec3d(f.x * Math.cos(a) - f.z * Math.sin(a), 0, f.x * Math.sin(a) + f.z * Math.cos(a));
                        Vec3d at = Targets.ground(c.w(), c.pos().add(dir.multiply(4)));
                        decoy(c, at, life, col);
                    }
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_ILLUSIONER_MIRROR_MOVE, 1.5f, 1f);
                    return true;
                })
                .secondary("Vanish", "Turn invisible and fast. Every monster near you forgets where you are.", 400, c -> {
                    int dur = c.dur(160);
                    Kit.buff(c, dur, col, Kit.fx(StatusEffects.INVISIBILITY, dur, 0), Kit.fx(StatusEffects.SPEED, dur, 1));
                    for (MobEntity m : c.w().getEntitiesByClass(MobEntity.class, c.p().getBoundingBox().expand(c.r(16)), m -> m.getTarget() == c.p())) {
                        m.setTarget(null);
                        Fx.p(c.w(), ParticleTypes.WITCH, m.getEntityPos().add(0, m.getHeight() + 0.3, 0), 8, 0.3, 0.02);
                    }
                    Fx.p(c.w(), Fx.dust(col, 1.5f), c.chest(), 60, 0.6, 0.1);
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_ILLUSIONER_PREPARE_MIRROR, 1.5f, 1.2f);
                    return true;
                })
                .third("Phase Swap", "Swap places with the monster you look at. It is left dizzy and blind.", 160, c -> {
                    LivingEntity t = Targets.lookEntity(c, c.r(24));
                    if (t == null) return false;
                    Vec3d mine = c.pos();
                    Vec3d theirs = t.getEntityPos();
                    Fx.line(c.w(), Fx.dust(col, 1.2f), c.chest(), theirs.add(0, 1, 0), 0.4, 1, 0.05);
                    Targets.teleport(c, theirs, c.p().getYaw(), c.p().getPitch());
                    t.requestTeleport(mine.x, mine.y, mine.z);
                    t.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 80, 0));
                    t.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 3));
                    Targets.hit(c, t, c.dmg(6));
                    Fx.p(c.w(), ParticleTypes.REVERSE_PORTAL, mine.add(0, 1, 0), 30, 0.4, 0.1);
                    Fx.p(c.w(), ParticleTypes.REVERSE_PORTAL, theirs.add(0, 1, 0), 30, 0.4, 0.1);
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_ENDERMAN_TELEPORT, 1f, 1.4f);
                    return true;
                })
                .ultimate("Hall of Mirrors", "Eight mirrors surround the area. Monsters inside see enemies everywhere and attack each other, while the mirrors shoot them.", 1200, c -> {
                    int dur = c.dur(200);
                    double r = c.r(12);
                    Vec3d center = c.pos();
                    PowerManager.effectLasts(dur);
                    DisplayEntity[] mirrors = new DisplayEntity[8];
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4;
                        Vec3d at = center.add(Math.cos(a) * r, 2, Math.sin(a) * r);
                        mirrors[i] = Vfx.sprite(c.w(), at, Vfx.Sprite.SHELL, col, DisplayEntity.BillboardMode.CENTER, 0.3f, dur + 6);
                        DisplayEntity m = mirrors[i];
                        Vfx.next(c.p(), () -> Vfx.set(m, new Vector3f(), new Quaternionf(), new Vector3f(2.2f, 3.6f, 2.2f), 8));
                    }
                    MythicPowers.ringWave(c, center.add(0, 0.2, 0), col, (float) r * 2.2f, 14, new Quaternionf());
                    Fx.sound(c.w(), center, SoundEvents.ENTITY_ILLUSIONER_CAST_SPELL, 2f, 0.6f);
                    Scheduler.repeat(c.p(), dur, age -> {
                        List<LivingEntity> foes = Targets.enemies(c, center, r);
                        if (age % 20 == 0) {
                            for (LivingEntity e : foes) {
                                if (e instanceof MobEntity m && foes.size() > 1) {
                                    LivingEntity other = foes.get(Fx.random().nextInt(foes.size()));
                                    if (other != m) m.setTarget(other);
                                    Fx.p(c.w(), ParticleTypes.WITCH, m.getEntityPos().add(0, m.getHeight() + 0.2, 0), 5, 0.3, 0);
                                }
                            }
                        }
                        if (age % 10 == 0 && !foes.isEmpty()) {
                            int i = (age / 10) % 8;
                            LivingEntity t = foes.get(Fx.random().nextInt(foes.size()));
                            Vec3d from = center.add(Math.cos(i * Math.PI / 4) * r, 2, Math.sin(i * Math.PI / 4) * r);
                            Fx.line(c.w(), Fx.dust(col, 1.3f), from, t.getEntityPos().add(0, 1, 0), 0.3, 1, 0.02);
                            Fx.line(c.w(), ParticleTypes.END_ROD, from, t.getEntityPos().add(0, 1, 0), 0.8, 1, 0.01);
                            Targets.hit(c, t, c.dmg(7));
                            Fx.sound(c.w(), from, SoundEvents.BLOCK_AMETHYST_BLOCK_HIT, 1f, 1.6f);
                        }
                        if (age % 3 == 0) Fx.ring(c.w(), Fx.dust(col, 1.0f), center.add(0, 0.2, 0), r, 50, age * 0.05);
                    });
                    return true;
                });
    }

    /** An illusion: a glowing armor-stand copy that monsters chase; bursts when they reach it. */
    private static void decoy(Ctx c, Vec3d at, int life, int col) {
        ArmorStandEntity stand = EntityType.ARMOR_STAND.create(c.w(), SpawnReason.TRIGGERED);
        if (stand == null) return;
        stand.refreshPositionAndAngles(at.x, at.y, at.z, c.p().getYaw(), 0);
        stand.setInvulnerable(true);
        stand.setGlowing(true);
        stand.setShowArms(true);
        stand.setHideBasePlate(true);
        stand.addCommandTag("pa_decoy");
        stand.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.CARVED_PUMPKIN));
        stand.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
        c.w().spawnEntity(stand);
        Fx.p(c.w(), Fx.dust(col, 1.4f), at.add(0, 1, 0), 30, 0.4, 0.05);
        Scheduler.run(stand, age -> {
            Vec3d p = stand.getEntityPos();
            if (age % 3 == 0) Fx.p(c.w(), Fx.dust(col, 0.9f), p.add(0, Fx.random().nextDouble() * 1.9, 0), 2, 0.3, 0);
            boolean burst = age >= life;
            if (age % 5 == 0) {
                for (MobEntity m : c.w().getEntitiesByClass(MobEntity.class, stand.getBoundingBox().expand(14),
                        m -> m instanceof net.minecraft.entity.mob.Monster && !Minions.isAlly(m))) {
                    if (m.squaredDistanceTo(stand) < 2.2 * 2.2) burst = true;
                    if (m.getTarget() == c.p() || m.getTarget() == null) {
                        m.setTarget(null);
                        m.getNavigation().startMovingTo(p.x, p.y, p.z, 1.1);
                    }
                }
            }
            if (burst) {
                Fx.sphereVel(c.w(), Fx.dust(col, 1.5f), p.add(0, 1, 0), 0.3, 50, 0.4);
                Fx.sound(c.w(), p, SoundEvents.BLOCK_GLASS_BREAK, 1.2f, 1.3f);
                for (LivingEntity e : Targets.enemies(c, p, 3.5)) {
                    Targets.hit(c, e, c.dmg(8));
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 100, 0));
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 2));
                }
                stand.discard();
                return true;
            }
            return false;
        });
    }

    // ================================================================== SANDSTORM (Adept)
    private static void sandstorm() {
        int col = 0xE8C872;
        BlockState sand = Blocks.SAND.getDefaultState();
        Powers.add(new Power("sandstorm", "Sandstorm", col, Tier.ADEPT, "The fury of the desert."))
                .primary("Sand Blast", "A blast of sand in front of you that hurts and blinds monsters.", 60, c -> {
                    Kit.cone(c, c.r(9), 30, c.dmg(6), col, Fx.block(sand), 0.8, Kit.effect(StatusEffects.BLINDNESS, 60, 0));
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_SAND_BREAK, 1.5f, 0.6f);
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_BREEZE_WIND_BURST, 1f, 0.8f);
                    return true;
                })
                .secondary("Quicksand", "The ground where you aim turns into quicksand that swallows monsters.", 300, c -> {
                    Vec3d at = Targets.lookPoint(c, c.r(24));
                    int dur = c.dur(120);
                    Kit.zone(c, at, c.r(5), dur, 5, col, Fx.block(sand), e -> {
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 20, 5));
                        Targets.setVel(e, new Vec3d(e.getVelocity().x * 0.2, -0.25, e.getVelocity().z * 0.2));
                        Targets.hit(c, e, c.dmg(2));
                    });
                    Fx.sound(c.w(), at, SoundEvents.BLOCK_SAND_PLACE, 2f, 0.5f);
                    return true;
                })
                .aim(1, 5)
                .third("Dune Wave", "A wave of sand rolls forward and throws monsters into the air.", 200, c -> {
                    Kit.spikeLine(c, sand, c.n(12, 2), 1.3, 2.4f, c.dmg(8), col, Kit.launch(0.9));
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_SAND_BREAK, 2f, 0.5f);
                    return true;
                })
                .ultimate("Desert Storm", "A huge sandstorm swirls around you: monsters inside are blinded, slowed and scoured.", 1100, c -> {
                    int dur = c.dur(200);
                    double r = c.r(16);
                    Kit.buff(c, dur, col, Kit.fx(StatusEffects.SPEED, dur, 1));
                    Scheduler.repeat(c.p(), dur, age -> {
                        Vec3d at = c.p().getEntityPos();
                        for (int k = 0; k < 4; k++) {
                            Fx.ring(c.w(), Fx.block(sand), at.add(0, 0.5 + k * 1.5, 0), r * (0.4 + k * 0.18), 30, age * 0.25 + k);
                        }
                        Fx.p(c.w(), Fx.dust(col, 2.0f), at.add(0, 3, 0), 20, r * 0.4, 0.1);
                        if (age % 20 == 0) {
                            for (LivingEntity e : Targets.enemies(c, at, r)) {
                                Targets.hit(c, e, c.dmg(5));
                                e.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 40, 0));
                                e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 2));
                                Vec3d tang = new Vec3d(-(e.getZ() - at.z), 0, e.getX() - at.x).normalize().multiply(0.6);
                                Targets.push(e, tang.add(0, 0.2, 0));
                            }
                            Fx.sound(c.w(), at, SoundEvents.WEATHER_RAIN, 1.5f, 0.5f);
                        }
                    });
                    return true;
                });
    }

    // ================================================================== ARCHITECT (Master)
    private static void architect() {
        int col = 0xC0C8D0;
        BlockState brick = Blocks.STONE_BRICKS.getDefaultState();
        Powers.add(new Power("architect", "Architect", col, Tier.MASTER, "Build anything, instantly."))
                .primary("Raise Wall", "A stone wall bursts out of the ground in front of you and throws monsters back. It crumbles after a while.", 120, c -> {
                    Vec3d f = flat(c);
                    Vec3d side = new Vec3d(-f.z, 0, f.x);
                    Vec3d mid = c.pos().add(f.multiply(3));
                    List<BlockPos> spots = new ArrayList<>();
                    int half = (int) Math.round(c.r(2.5));
                    for (int i = -half; i <= half; i++) {
                        Vec3d g = Targets.ground(c.w(), mid.add(side.multiply(i)));
                        for (int y = 0; y < 3; y++) spots.add(BlockPos.ofFloored(g).up(y));
                    }
                    Kit.tempBlocks(c, spots, brick, c.dur(400));
                    for (LivingEntity e : Targets.enemies(c, mid, half + 2)) Targets.knockFrom(e, c.pos(), 1.4, 0.6);
                    for (BlockPos bp : spots) Fx.p(c.w(), Fx.block(brick), Vec3d.ofCenter(bp), 3, 0.4, 0.1);
                    Fx.sound(c.w(), mid, SoundEvents.BLOCK_STONE_PLACE, 2f, 0.6f);
                    return true;
                })
                .secondary("Bridge", "Build a long stone bridge where you look (it lasts 90 seconds).", 140, c -> {
                    Vec3d dir = c.look().multiply(1, 0, 1).normalize();
                    BlockPos start = c.p().getBlockPos().down();
                    double slope = MathHelper.clamp(c.look().y * 1.2, -0.8, 0.8);
                    List<BlockPos> spots = new ArrayList<>();
                    int len = (int) c.r(24);
                    for (int i = 1; i <= len; i++) {
                        BlockPos bp = BlockPos.ofFloored(start.getX() + 0.5 + dir.x * i, start.getY() + Math.floor(slope * i), start.getZ() + 0.5 + dir.z * i);
                        spots.add(bp);
                        spots.add(bp.add((int) Math.round(-dir.z), 0, (int) Math.round(dir.x)));
                    }
                    for (int i = 0; i < spots.size(); i++) {
                        BlockPos bp = spots.get(i);
                        Scheduler.later(c.p(), i / 3, () -> {
                            Kit.tempBlocks(c, List.of(bp), Blocks.STONE_BRICK_SLAB.getDefaultState().with(net.minecraft.block.SlabBlock.TYPE,
                                    net.minecraft.block.enums.SlabType.DOUBLE), 1800);
                            Fx.p(c.w(), Fx.dust(col, 1f), Vec3d.ofCenter(bp).add(0, 0.6, 0), 3, 0.3, 0);
                        });
                    }
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_STONE_PLACE, 1.5f, 1.2f);
                    return true;
                })
                .third("Stairway", "A staircase rises up where you look (it lasts 90 seconds).", 180, c -> {
                    Vec3d dir = flat(c);
                    Direction facing = Direction.getFacing(dir.x, 0, dir.z);
                    BlockPos start = c.p().getBlockPos();
                    int steps = (int) c.r(12);
                    for (int i = 1; i <= steps; i++) {
                        BlockPos bp = start.offset(facing, i).up(i - 1);
                        int idx = i;
                        Scheduler.later(c.p(), i, () -> {
                            Kit.tempBlocks(c, List.of(bp, bp.offset(facing.rotateYClockwise())),
                                    Blocks.STONE_BRICK_STAIRS.getDefaultState().with(net.minecraft.block.StairsBlock.FACING, facing), 1800);
                            Fx.p(c.w(), Fx.block(brick), Vec3d.ofCenter(bp), 4, 0.3, 0.1);
                            if (idx % 3 == 0) Fx.sound(c.w(), Vec3d.ofCenter(bp), SoundEvents.BLOCK_STONE_PLACE, 1f, 1.2f);
                        });
                    }
                    return true;
                })
                .ultimate("Fortress", "A stone tower rises under you with you on top, and two turrets on it shoot monsters.", 1400, c -> {
                    int dur = c.dur(600);
                    BlockPos base = c.p().getBlockPos();
                    int h = 6;
                    List<BlockPos> walls = new ArrayList<>();
                    List<BlockPos> floor = new ArrayList<>();
                    for (int x = -2; x <= 2; x++) {
                        for (int z = -2; z <= 2; z++) {
                            boolean edge = Math.abs(x) == 2 || Math.abs(z) == 2;
                            for (int y = 0; y < h; y++) if (edge) walls.add(base.add(x, y, z));
                            floor.add(base.add(x, h - 1, z));
                            if (edge && (x + z) % 2 == 0) walls.add(base.add(x, h, z));
                        }
                    }
                    Kit.tempBlocks(c, walls, brick, dur + 400);
                    Kit.tempBlocks(c, floor, Blocks.POLISHED_ANDESITE.getDefaultState(), dur + 400);
                    Targets.teleport(c, Vec3d.ofBottomCenter(base.up(h)), c.p().getYaw(), c.p().getPitch());
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_STONE_PLACE, 2f, 0.5f);
                    Fx.p(c.w(), Fx.block(brick), Vec3d.ofCenter(base).add(0, 2, 0), 80, 2, 0.2);
                    PowerManager.effectLasts(dur);
                    Vec3d[] turrets = {Vec3d.ofCenter(base.add(2, h + 1, 2)), Vec3d.ofCenter(base.add(-2, h + 1, -2))};
                    for (Vec3d t : turrets) {
                        DisplayEntity glow = Vfx.glow(c.w(), t, Vfx.Sprite.STAR, col, 1.4f, dur);
                        DisplayEntity block = Vfx.block(c.w(), t.add(0, -0.4, 0), Blocks.DISPENSER.getDefaultState(), 0.6f, dur);
                    }
                    Scheduler.repeat(c.p(), dur, age -> {
                        if (age % 12 != 0) return;
                        for (Vec3d t : turrets) {
                            List<LivingEntity> foes = Targets.enemies(c, t, c.r(20));
                            if (foes.isEmpty()) continue;
                            LivingEntity e = foes.get(Fx.random().nextInt(foes.size()));
                            Fx.line(c.w(), ParticleTypes.CRIT, t, e.getEntityPos().add(0, 1, 0), 0.5, 1, 0.02);
                            Fx.line(c.w(), Fx.dust(col, 1f), t, e.getEntityPos().add(0, 1, 0), 0.5, 1, 0.02);
                            Targets.hit(c, e, c.dmg(7));
                            Fx.sound(c.w(), t, SoundEvents.ENTITY_ARROW_SHOOT, 1f, 1.2f);
                        }
                    });
                    return true;
                });
    }

    // ================================================================== BEASTMASTER (Master)
    private static void beastmaster() {
        int col = 0x8BC34A;
        Powers.add(new Power("beastmaster", "Beastmaster", col, Tier.MASTER, "The wild fights with you."))
                .primary("Spirit Wolves", "Summon three glowing spirit wolves that hunt monsters for you.", 400, c -> {
                    int life = c.dur(600);
                    for (int i = 0; i < c.n(3, 0.5); i++) {
                        Vec3d at = Targets.ground(c.w(), c.pos().add(Fx.rand(-2, 2), 0, Fx.rand(-2, 2)));
                        MobEntity m = Minions.summon(c, EntityType.WOLF, at, life, col, ParticleTypes.HAPPY_VILLAGER);
                        if (m instanceof WolfEntity wolf) {
                            wolf.setTamedBy(c.p());
                            var hp = wolf.getAttributeInstance(EntityAttributes.MAX_HEALTH);
                            if (hp != null) hp.setBaseValue(40);
                            wolf.setHealth(40);
                            var atk = wolf.getAttributeInstance(EntityAttributes.ATTACK_DAMAGE);
                            if (atk != null) atk.setBaseValue(6 * c.s());
                        }
                    }
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, 1.5f, 1.4f);
                    return true;
                })
                .secondary("Bear Charge", "A spirit bear charges forward, trampling and throwing every monster in its way.", 240, c -> {
                    Vec3d dir = flat(c);
                    var bear = EntityType.POLAR_BEAR.create(c.w(), SpawnReason.TRIGGERED);
                    if (bear == null) return false;
                    Vec3d start = c.pos().add(dir.multiply(1.5));
                    bear.refreshPositionAndAngles(start.x, start.y, start.z, c.p().getYaw(), 0);
                    bear.setAiDisabled(true);
                    bear.setInvulnerable(true);
                    bear.setGlowing(true);
                    bear.addCommandTag(Minions.MINION);
                    c.w().spawnEntity(bear);
                    java.util.Set<LivingEntity> hit = new java.util.HashSet<>();
                    Fx.sound(c.w(), start, SoundEvents.ENTITY_POLAR_BEAR_WARNING, 2f, 0.8f);
                    Scheduler.repeat(c.p(), 24, age -> {
                        Vec3d p = Targets.ground(c.w(), start.add(dir.multiply(age * 0.9)));
                        bear.refreshPositionAndAngles(p.x, p.y, p.z, c.p().getYaw(), 0);
                        Fx.p(c.w(), Fx.dust(col, 1.4f), p.add(0, 1, 0), 6, 0.6, 0.02);
                        Fx.p(c.w(), ParticleTypes.CLOUD, p, 3, 0.5, 0.02);
                        for (LivingEntity e : Targets.enemies(c, p, 2.6)) {
                            if (!hit.add(e)) continue;
                            Targets.hit(c, e, c.dmg(12));
                            Targets.push(e, dir.multiply(1.4).add(0, 0.8, 0));
                            Fx.sound(c.w(), p, SoundEvents.ENTITY_POLAR_BEAR_ATTACK, 1.2f, 0.9f);
                        }
                        if (age == 23) {
                            Fx.p(c.w(), Fx.dust(col, 1.6f), p.add(0, 1, 0), 40, 0.8, 0.1);
                            bear.discard();
                        }
                    });
                    return true;
                })
                .third("Tame", "Instantly tame the animal you look at (wolf, cat, parrot, horse...). Monsters are charmed to fight for you for 20s.", 300, c -> {
                    LivingEntity t = Targets.lookEntity(c, c.r(20));
                    if (t == null) return false;
                    Fx.line(c.w(), Fx.dust(col, 1.2f), c.chest(), t.getEntityPos().add(0, 1, 0), 0.3, 1, 0.03);
                    Fx.p(c.w(), ParticleTypes.HEART, t.getEntityPos().add(0, t.getHeight(), 0), 10, 0.4, 0.05);
                    Fx.sound(c.w(), t.getEntityPos(), SoundEvents.ENTITY_PLAYER_LEVELUP, 1f, 1.6f);
                    if (t instanceof TameableEntity tame) {
                        tame.setTamedBy(c.p());
                        return true;
                    }
                    if (t instanceof AbstractHorseEntity horse) {
                        horse.bondWithPlayer(c.p());
                        return true;
                    }
                    if (t instanceof MobEntity m && t.getMaxHealth() < 100) {
                        Minions.ally(c, m, c.dur(400), col, ParticleTypes.HEART, false);
                        return true;
                    }
                    return false;
                })
                .ultimate("Spirit Steed", "Summon a glowing spirit horse and ride it, while a stampede of spirit animals tramples the monsters ahead.", 1200, c -> {
                    int life = c.dur(1200);
                    var horse = EntityType.HORSE.create(c.w(), SpawnReason.TRIGGERED);
                    if (horse != null) {
                        horse.refreshPositionAndAngles(c.pos().x, c.pos().y, c.pos().z, c.p().getYaw(), 0);
                        horse.setTame(true);
                        horse.bondWithPlayer(c.p());
                        horse.equipStack(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
                        horse.setGlowing(true);
                        horse.addCommandTag(Minions.MINION);
                        var spd = horse.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
                        if (spd != null) spd.setBaseValue(0.38);
                        var jump = horse.getAttributeInstance(EntityAttributes.JUMP_STRENGTH);
                        if (jump != null) jump.setBaseValue(1.0);
                        var hp = horse.getAttributeInstance(EntityAttributes.MAX_HEALTH);
                        if (hp != null) hp.setBaseValue(60);
                        horse.setHealth(60);
                        horse.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, life, 2));
                        c.w().spawnEntity(horse);
                        c.p().startRiding(horse);
                        Scheduler.run(horse, age -> {
                            if (age % 4 == 0) Fx.p(c.w(), Fx.dust(col, 1.2f), horse.getEntityPos().add(0, 1, 0), 3, 0.6, 0.02);
                            if (age >= life) {
                                Fx.p(c.w(), Fx.dust(col, 1.6f), horse.getEntityPos().add(0, 1, 0), 40, 0.8, 0.1);
                                horse.discard();
                                return true;
                            }
                            return false;
                        });
                    }
                    // the stampede
                    Vec3d dir = flat(c);
                    Vec3d side = new Vec3d(-dir.z, 0, dir.x);
                    EntityType<?>[] kinds = {EntityType.COW, EntityType.PIG, EntityType.SHEEP, EntityType.GOAT};
                    java.util.Set<LivingEntity> hit = new java.util.HashSet<>();
                    for (int i = -3; i <= 3; i++) {
                        var beast = kinds[Math.floorMod(i, kinds.length)].create(c.w(), SpawnReason.TRIGGERED);
                        if (!(beast instanceof MobEntity mob)) continue;
                        Vec3d start = c.pos().add(side.multiply(i * 1.6)).subtract(dir.multiply(2));
                        mob.refreshPositionAndAngles(start.x, start.y, start.z, c.p().getYaw(), 0);
                        mob.setAiDisabled(true);
                        mob.setInvulnerable(true);
                        mob.setGlowing(true);
                        mob.addCommandTag(Minions.MINION);
                        c.w().spawnEntity(mob);
                        Scheduler.repeat(c.p(), 36, age -> {
                            Vec3d p = Targets.ground(c.w(), start.add(dir.multiply(age * 1.0)));
                            mob.refreshPositionAndAngles(p.x, p.y, p.z, c.p().getYaw(), 0);
                            if (age % 2 == 0) Fx.p(c.w(), ParticleTypes.CLOUD, p, 2, 0.4, 0.02);
                            for (LivingEntity e : Targets.enemies(c, p, 2.2)) {
                                if (!hit.add(e)) continue;
                                Targets.hit(c, e, c.dmg(16));
                                Targets.push(e, dir.multiply(1.2).add(0, 0.9, 0));
                            }
                            if (age == 35) {
                                Fx.p(c.w(), Fx.dust(col, 1.4f), p.add(0, 1, 0), 20, 0.6, 0.1);
                                mob.discard();
                            }
                        });
                    }
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_RAVAGER_ROAR, 2f, 1.2f);
                    return true;
                });
    }

    // ================================================================== CRYSTAL (Master)
    private static void crystal() {
        int col = 0xD58CFF;
        BlockState amethyst = Blocks.AMETHYST_BLOCK.getDefaultState();
        Powers.add(new Power("crystal", "Crystal", col, Tier.MASTER, "Living crystal."))
                .primary("Shard Volley", "Fire a rapid volley of sharp crystal shards.", 70, c -> {
                    Kit.volley(c, c.n(5, 1), 2, 0.06, 1.6, 30, col, ParticleTypes.END_ROD, c.dmg(5), 0, Kit.none(),
                            at -> Fx.sound(c.w(), at, SoundEvents.BLOCK_AMETHYST_BLOCK_BREAK, 1f, 1.3f));
                    return true;
                })
                .secondary("Crystal Armor", "Grow crystal armor: much tougher, extra hearts, and monsters next to you are cut by the shards.", 600, c -> {
                    int dur = c.dur(400);
                    Kit.buff(c, dur, col, Kit.fx(StatusEffects.RESISTANCE, dur, 1), Kit.fx(StatusEffects.ABSORPTION, dur, 2));
                    DisplayEntity[] shards = new DisplayEntity[4];
                    for (int i = 0; i < 4; i++) shards[i] = Vfx.block(c.w(), c.chest(), Blocks.AMETHYST_CLUSTER.getDefaultState(), 0.5f, dur);
                    Scheduler.repeat(c.p(), dur, age -> {
                        Vec3d at = c.p().getEntityPos().add(0, 1, 0);
                        for (int i = 0; i < 4; i++) {
                            double a = age * 0.12 + i * Math.PI / 2;
                            Vfx.moveTo(shards[i], at.add(Math.cos(a) * 1.1 - 0.25, Math.sin(age * 0.1 + i) * 0.4 - 0.25, Math.sin(a) * 1.1 - 0.25));
                        }
                        if (age % 10 == 0) {
                            for (LivingEntity e : Targets.enemies(c, at, 2.8)) {
                                Targets.hit(c, e, c.dmg(3));
                                Fx.p(c.w(), Fx.block(amethyst), e.getEntityPos().add(0, 1, 0), 6, 0.3, 0.1);
                            }
                        }
                    });
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_AMETHYST_CLUSTER_PLACE, 2f, 0.8f);
                    return true;
                })
                .third("Crystal Cage", "Trap the monster you look at inside a cage of amethyst that cuts it.", 300, c -> {
                    LivingEntity t = Targets.lookEntity(c, c.r(24));
                    if (t == null) return false;
                    int dur = c.dur(120);
                    Kit.tempBlocks(c, Kit.shellAround(t), amethyst, dur);
                    Scheduler.repeat(c.p(), dur, age -> {
                        if (age % 20 == 0 && t.isAlive()) {
                            Targets.hit(c, t, c.dmg(4));
                            Fx.p(c.w(), ParticleTypes.END_ROD, t.getEntityPos().add(0, 1, 0), 8, 0.4, 0.05);
                        }
                    });
                    Fx.sound(c.w(), t.getEntityPos(), SoundEvents.BLOCK_AMETHYST_CLUSTER_PLACE, 2f, 0.6f);
                    return true;
                })
                .ultimate("Geode Burst", "Three rings of giant crystals erupt out of the ground around you, impaling every monster.", 1000, c -> {
                    for (int wave = 0; wave < 3; wave++) {
                        int wv = wave;
                        Scheduler.later(c.p(), wave * 8, () -> {
                            double r = c.r(4 + wv * 4);
                            int n = (int) (r * 2.2);
                            for (int i = 0; i < n; i++) {
                                double a = i * Math.PI * 2 / n + wv * 0.3;
                                Vec3d at = c.p().getEntityPos().add(Math.cos(a) * r, 0, Math.sin(a) * r);
                                Kit.spikes(c, at, i % 3 == 0 ? Blocks.PURPLE_STAINED_GLASS.getDefaultState() : amethyst, 3.5f + wv, 30);
                            }
                            for (LivingEntity e : Targets.enemies(c, c.p().getEntityPos(), r + 2)) {
                                if (e.getEntityPos().distanceTo(c.p().getEntityPos()) < r - 3) continue;
                                Targets.hit(c, e, c.dmg(16));
                                Targets.push(e, new Vec3d(0, 1.0, 0));
                            }
                            MythicPowers.ringWave(c, c.p().getEntityPos().add(0, 0.2, 0), col, (float) r * 2.2f, 8, new Quaternionf());
                            Fx.sound(c.w(), c.p().getEntityPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_BREAK, 2f, 0.5f + wv * 0.2f);
                        });
                    }
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 2f, 0.6f);
                    return true;
                });
    }

    // ================================================================== NECROMANCER (Legendary)
    private static void necromancer() {
        int col = 0x5CFF9C;
        Powers.add(new Power("necromancer", "Necromancer", col, Tier.LEGENDARY, "Command the dead."))
                .primary("Soul Bolt", "A green bolt of soul fire that withers monsters.", 50, c -> {
                    Kit.bolt(c, c.look(), 1.6, 30, col, ParticleTypes.SOUL_FIRE_FLAME, c.dmg(9), 0, Kit.effect(StatusEffects.WITHER, 80, 1),
                            at -> Fx.sound(c.w(), at, SoundEvents.PARTICLE_SOUL_ESCAPE, 2f, 0.8f));
                    return true;
                })
                .secondary("Raise Dead", "Monsters you killed in the last 30 seconds rise from the ground and fight for you.", 500, c -> {
                    int life = c.dur(600);
                    List<Minions.Kill> kills = Minions.recentKills(c.p(), PowerManager.now(), 32);
                    int raised = 0;
                    for (Minions.Kill k : kills) {
                        if (raised >= c.n(5, 1)) break;
                        if (!(k.type().create(c.w(), SpawnReason.MOB_SUMMONED) instanceof MobEntity probe)) continue;
                        probe.discard();
                        @SuppressWarnings("unchecked")
                        EntityType<? extends MobEntity> type = (EntityType<? extends MobEntity>) k.type();
                        rise(c, type, Targets.ground(c.w(), k.pos()), life, col);
                        raised++;
                    }
                    while (raised < 3) {
                        Vec3d at = Targets.ground(c.w(), c.pos().add(Fx.rand(-3, 3), 0, Fx.rand(-3, 3)));
                        rise(c, EntityType.ZOMBIE, at, life, col);
                        raised++;
                    }
                    Minions.clearKills(c.p());
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, 2f, 0.6f);
                    return true;
                })
                .third("Bone Prison", "Bones burst out of the ground around the monster you look at and pin it in place.", 300, c -> {
                    Vec3d at = Targets.lookPoint(c, c.r(24));
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4;
                        Kit.spikes(c, at.add(Math.cos(a) * 1.4, 0, Math.sin(a) * 1.4), Blocks.BONE_BLOCK.getDefaultState(), 2.6f, 80);
                    }
                    for (LivingEntity e : Targets.enemies(c, at, c.r(3))) {
                        Targets.hit(c, e, c.dmg(10));
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 6));
                    }
                    Fx.sound(c.w(), at, SoundEvents.ENTITY_SKELETON_HURT, 2f, 0.5f);
                    return true;
                })
                .aim(2, 3)
                .ultimate("Army of the Dead", "Green flames split the ground and an army of armored undead warriors rises to fight for you.", 1400, c -> {
                    int life = c.dur(800);
                    int n = c.n(8, 1);
                    MythicPowers.ringWave(c, c.pos().add(0, 0.2, 0), col, 20f, 14, new Quaternionf());
                    for (int i = 0; i < n; i++) {
                        double a = i * Math.PI * 2 / n;
                        Vec3d at = Targets.ground(c.w(), c.pos().add(Math.cos(a) * 4, 0, Math.sin(a) * 4));
                        int delay = i * 3;
                        EntityType<? extends MobEntity> type = i % 2 == 0 ? EntityType.ZOMBIE : EntityType.SKELETON;
                        Scheduler.later(c.p(), delay, () -> {
                            MobEntity m = rise(c, type, at, life, col);
                            if (m != null) {
                                m.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                                m.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                                if (type == EntityType.ZOMBIE) m.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
                                else m.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                            }
                        });
                    }
                    Kit.nova(c, c.pos(), c.r(8), c.dmg(14), col, ParticleTypes.SOUL_FIRE_FLAME, 1.0, Kit.effect(StatusEffects.WITHER, 80, 1));
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_WITHER_SPAWN, 1.2f, 1.4f);
                    return true;
                });
    }

    private static MobEntity rise(Ctx c, EntityType<? extends MobEntity> type, Vec3d at, int life, int col) {
        Fx.column(c.w(), ParticleTypes.SOUL_FIRE_FLAME, at, 2.5, 0.6, 30);
        Fx.p(c.w(), Fx.block(Blocks.DIRT.getDefaultState()), at, 20, 0.5, 0.2);
        MobEntity m = Minions.summon(c, type, at, life, col, ParticleTypes.SOUL);
        if (m != null) {
            m.setCustomName(Text.literal("Risen " + m.getType().getName().getString()).withColor(col));
            m.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, life, 1, true, false));
            m.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, life, 0, true, false));
        }
        return m;
    }

    // ================================================================== PUPPETEER (Legendary)
    private static void puppeteer() {
        int col = 0xE36BFF;
        Powers.add(new Power("puppeteer", "Puppeteer", col, Tier.LEGENDARY, "Everyone dances to your strings."))
                .primary("Puppet Strings", "The monster you look at becomes your puppet and fights other monsters for 15 seconds.", 200, c -> {
                    LivingEntity t = Targets.lookEntity(c, c.r(28));
                    if (!(t instanceof MobEntity m) || t.getMaxHealth() >= 100 || Minions.isAlly(t)) return false;
                    Minions.ally(c, m, c.dur(300), col, ParticleTypes.WITCH, false);
                    Fx.line(c.w(), Fx.dust(col, 1.0f), c.chest(), t.getEntityPos().add(0, t.getHeight(), 0), 0.3, 1, 0.01);
                    Fx.sound(c.w(), t.getEntityPos(), SoundEvents.ENTITY_EVOKER_CAST_SPELL, 1.5f, 1.3f);
                    return true;
                })
                .secondary("Mass Hysteria", "Every monster near you goes mad and attacks the others.", 500, c -> {
                    List<LivingEntity> foes = Targets.enemies(c, c.pos(), c.r(14));
                    if (foes.size() < 2) return false;
                    int dur = c.dur(160);
                    Scheduler.repeat(c.p(), dur, age -> {
                        if (age % 20 != 0) return;
                        List<LivingEntity> alive = foes.stream().filter(LivingEntity::isAlive).toList();
                        for (LivingEntity e : alive) {
                            if (!(e instanceof MobEntity m) || alive.size() < 2) continue;
                            LivingEntity other = alive.get(Fx.random().nextInt(alive.size()));
                            if (other != m) m.setTarget(other);
                            Fx.p(c.w(), ParticleTypes.ANGRY_VILLAGER, m.getEntityPos().add(0, m.getHeight() + 0.3, 0), 2, 0.2, 0);
                        }
                    });
                    MythicPowers.ringWave(c, c.pos().add(0, 0.3, 0), col, (float) c.r(14) * 2, 12, new Quaternionf());
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_ILLUSIONER_CAST_SPELL, 2f, 0.8f);
                    return true;
                })
                .third("Marionette", "Yank the monster you look at toward you, then fling it far where you look.", 200, c -> {
                    LivingEntity t = Targets.lookEntity(c, c.r(24));
                    if (t == null) return false;
                    Vec3d to = c.chest().subtract(t.getEntityPos()).normalize();
                    Targets.setVel(t, to.multiply(1.4).add(0, 0.6, 0));
                    Scheduler.later(c.p(), 10, () -> {
                        if (!t.isAlive()) return;
                        Targets.setVel(t, c.look().multiply(2.4).add(0, 0.9, 0));
                        Fx.sound(c.w(), t.getEntityPos(), SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, 1.5f, 0.8f);
                    });
                    Scheduler.repeat(c.p(), 40, age -> {
                        if (age < 10) Fx.line(c.w(), Fx.dust(col, 0.8f), c.chest(), t.getEntityPos().add(0, 1, 0), 0.4, 1, 0.01);
                        if (age == 30 && t.isAlive()) {
                            Targets.hit(c, t, c.dmg(16));
                            Fx.p(c.w(), ParticleTypes.EXPLOSION, t.getEntityPos(), 1, 0, 0);
                        }
                    });
                    return true;
                })
                .ultimate("Grand Performance", "Strings fall from the sky onto up to 10 monsters: they all fight for you, then explode in a burst of confetti.", 1400, c -> {
                    int life = c.dur(500);
                    List<LivingEntity> foes = Targets.enemies(c, c.pos(), c.r(20));
                    foes.removeIf(e -> e.getMaxHealth() >= 100);
                    if (foes.isEmpty()) return false;
                    PowerManager.effectLasts(life);
                    for (int i = 0; i < Math.min(c.n(10, 2), foes.size()); i++) {
                        if (!(foes.get(i) instanceof MobEntity m)) continue;
                        Minions.ally(c, m, life, col, ParticleTypes.WITCH, false);
                        MythicPowers.pillar(c, m.getEntityPos(), col, 0.6f, 30f, 3, 6, 8);
                        Scheduler.later(c.p(), life - 2, () -> {
                            if (!m.isAlive()) return;
                            Vec3d at = m.getEntityPos().add(0, 1, 0);
                            Fx.p(c.w(), ParticleTypes.FIREWORK, at, 40, 0.4, 0.3);
                            Fx.sphereVel(c.w(), Fx.dust(col, 1.4f), at, 0.3, 40, 0.4);
                            Fx.sound(c.w(), at, SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, 1.5f, 1f);
                            Targets.hit(c, m, c.dmg(40));
                        });
                    }
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_NOTE_BLOCK_BELL, 2f, 0.6f);
                    return true;
                });
    }

    // ================================================================== LUNAR (Legendary)
    private static void lunar() {
        int col = 0xC9D6FF;
        Powers.add(new Power("lunar", "Lunar", col, Tier.LEGENDARY, "The power of the moon. Strongest at night."))
                .primary("Moonbeam", "A beam of silver moonlight strikes down where you aim.", 80, c -> {
                    Vec3d at = Targets.ground(c.w(), Targets.lookPoint(c, c.r(40)));
                    Kit.pillarStrike(c, at, col, c.dmg(14), c.r(2.5), ParticleTypes.END_ROD, Kit.effect(StatusEffects.GLOWING, 100, 0));
                    MythicPowers.pillar(c, at, col, 2.5f, 60f, 2, 6, 10);
                    Fx.sound(c.w(), at, SoundEvents.BLOCK_BEACON_POWER_SELECT, 1.5f, 1.8f);
                    return true;
                })
                .aim(0, 2.5)
                .secondary("Lunar Pull", "Like the moon pulls the tides: monsters where you aim are pulled together, lifted up and slammed down.", 300, c -> {
                    Vec3d at = Targets.lookPoint(c, c.r(30)).add(0, 1, 0);
                    Kit.vortex(c, at, c.r(8), 40, 0.25, col, ParticleTypes.END_ROD, 0, Kit.none());
                    Scheduler.later(c.p(), 40, () -> {
                        for (LivingEntity e : Targets.enemies(c, at, c.r(5))) {
                            e.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 20, 4));
                        }
                    });
                    Scheduler.later(c.p(), 62, () -> {
                        for (LivingEntity e : Targets.enemies(c, at, c.r(8))) {
                            Targets.setVel(e, new Vec3d(0, -2.5, 0));
                            Targets.hit(c, e, c.dmg(18));
                        }
                        MythicPowers.ringWave(c, Targets.ground(c.w(), at).add(0, 0.2, 0), col, 14f, 10, new Quaternionf());
                        Fx.sound(c.w(), at, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.5f, 1.2f);
                    });
                    return true;
                })
                .aim(1, 8)
                .third("Crescent Blade", "Throw a giant crescent of moonlight that slices through everything in a line.", 200, c -> {
                    Vec3d dir = c.look();
                    Vec3d start = c.eye().add(dir.multiply(1.5));
                    DisplayEntity blade = Vfx.glow(c.w(), start, Vfx.Sprite.RING, col, 0.1f, 22);
                    Quaternionf rot = aimRot(dir).rotateX((float) Math.PI / 2);
                    Vfx.next(c.p(), () -> Vfx.set(blade, new Vector3f(), rot, new Vector3f(4.5f, 1f, 4.5f), 2));
                    java.util.Set<LivingEntity> hit = new java.util.HashSet<>();
                    Scheduler.repeat(c.p(), 20, age -> {
                        Vec3d p = start.add(dir.multiply(age * 1.6));
                        Vfx.moveTo(blade, p);
                        Fx.p(c.w(), ParticleTypes.END_ROD, p, 4, 0.8, 0.01);
                        for (LivingEntity e : Targets.enemies(c, p, 2.6)) {
                            if (!hit.add(e)) continue;
                            Targets.hit(c, e, c.dmg(16));
                            Fx.p(c.w(), ParticleTypes.SWEEP_ATTACK, e.getEntityPos().add(0, 1, 0), 2, 0.2, 0);
                        }
                    });
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 2f, 0.6f);
                    return true;
                })
                .ultimate("Falling Moon", "A giant moon slowly descends from the sky where you aim, then crashes down in a huge silver blast.", 1400, c -> {
                    Vec3d at = Targets.ground(c.w(), Targets.lookPoint(c, c.r(60)));
                    int fall = 50;
                    PowerManager.effectLasts(fall + 20);
                    PowerManager.grantBlastImmunity(c.p(), fall + 40);
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 600, 0));
                    DisplayEntity moon = Vfx.glow(c.w(), at.add(0, 45, 0), Vfx.Sprite.SHELL, col, 1f, fall + 4);
                    DisplayEntity halo = Vfx.sprite(c.w(), at.add(0, 45, 0), Vfx.Sprite.RING, 0xFFFFFF, DisplayEntity.BillboardMode.CENTER, 1f, fall + 4);
                    Vfx.next(c.p(), () -> {
                        Vfx.scaleTo(moon, 16f, 10);
                        Vfx.scaleTo(halo, 24f, 10);
                    });
                    Fx.sound(c.w(), at, ModSounds.METEOR_WHOOSH, 4f, 0.4f);
                    Scheduler.repeat(c.p(), fall, age -> {
                        double y = 45 * (1 - age / (double) fall);
                        Vfx.moveTo(moon, at.add(0, y + 4, 0));
                        Vfx.moveTo(halo, at.add(0, y + 4, 0));
                        Fx.ring(c.w(), Fx.dust(col, 1.6f), at.add(0, 0.2, 0), c.r(14) * (1 - age / (double) fall) + 1, 50, age * 0.1);
                        if (age % 5 == 0) Fx.p(c.w(), ParticleTypes.END_ROD, at.add(0, y + 4, 0), 20, 4, 0.05);
                    });
                    Scheduler.later(c.p(), fall, () -> {
                        double r = c.r(14);
                        MythicPowers.flash(c, at.add(0, 3, 0), Vfx.Sprite.FLARE, 0xFFFFFF, (float) r * 2.5f, 2, 4, 16);
                        MythicPowers.ringWave(c, at.add(0, 0.3, 0), col, (float) r * 3f, 20, new Quaternionf());
                        MythicPowers.debris(c, at, 30, 1.2);
                        Fx.sound(c.w(), at, ModSounds.METEOR_IMPACT, 4f, 0.7f);
                        for (LivingEntity e : Targets.enemies(c, at, r)) {
                            Targets.hit(c, e, c.dmg(60));
                            Targets.knockFrom(e, at, 2.5, 1.2);
                        }
                    });
                    return true;
                })
                .aim(3, 14);
    }

    // ================================================================== FORGE (Legendary)
    private static void forge() {
        int col = 0xFF8C3A;
        Powers.add(new Power("forge", "Forge", col, Tier.LEGENDARY, "Machines and molten metal."))
                .primary("Rocket Barrage", "Fire a swarm of small homing rockets.", 120, c -> {
                    Kit.homing(c, c.n(6, 1), col, ParticleTypes.FIREWORK, c.dmg(8), c.r(24), e -> {
                        Fx.p(c.w(), ParticleTypes.EXPLOSION, e.getEntityPos().add(0, 1, 0), 1, 0, 0);
                        e.setOnFireFor(3);
                    });
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, 2f, 0.7f);
                    return true;
                })
                .secondary("Deploy Turret", "Build a turret next to you that shoots the nearest monster for 20 seconds.", 500, c -> {
                    int dur = c.dur(400);
                    Vec3d at = Targets.ground(c.w(), c.pos().add(flat(c).multiply(2)));
                    Vfx.block(c.w(), at, Blocks.IRON_BLOCK.getDefaultState(), 0.7f, dur);
                    Vfx.block(c.w(), at.add(0, 0.7, 0), Blocks.OBSERVER.getDefaultState(), 0.6f, dur);
                    DisplayEntity eye = Vfx.glow(c.w(), at.add(0.3, 1.5, 0.3), Vfx.Sprite.FLARE, col, 1.2f, dur);
                    Vec3d gun = at.add(0.3, 1.2, 0.3);
                    Fx.sound(c.w(), at, SoundEvents.BLOCK_ANVIL_PLACE, 1f, 1.2f);
                    PowerManager.effectLasts(dur);
                    Scheduler.repeat(c.p(), dur, age -> {
                        if (age % 10 != 0) return;
                        List<LivingEntity> foes = Targets.enemies(c, gun, c.r(16));
                        if (foes.isEmpty()) return;
                        LivingEntity t = foes.stream().min(java.util.Comparator.comparingDouble(e -> e.squaredDistanceTo(gun))).get();
                        Fx.line(c.w(), Fx.dust(col, 1.1f), gun, t.getEntityPos().add(0, 1, 0), 0.3, 1, 0.02);
                        Fx.line(c.w(), ParticleTypes.SMALL_FLAME, gun, t.getEntityPos().add(0, 1, 0), 0.6, 1, 0.01);
                        Targets.hit(c, t, c.dmg(6));
                        Fx.sound(c.w(), gun, SoundEvents.BLOCK_DISPENSER_LAUNCH, 1f, 1.3f);
                    });
                    return true;
                })
                .third("Forge Hammer", "A giant glowing anvil slams down where you aim.", 200, c -> {
                    Vec3d at = Targets.ground(c.w(), Targets.lookPoint(c, c.r(24)));
                    DisplayEntity anvil = Vfx.block(c.w(), at.add(-1, 12, -1), Blocks.ANVIL.getDefaultState(), 2f, 20);
                    Scheduler.repeat(c.p(), 10, age -> {
                        Vfx.moveTo(anvil, at.add(-1, 12 - age * 1.2, -1));
                        Fx.p(c.w(), ParticleTypes.SMALL_FLAME, at.add(0, 12 - age * 1.2, 0), 6, 0.6, 0.02);
                    });
                    Scheduler.later(c.p(), 10, () -> {
                        Fx.p(c.w(), ParticleTypes.LAVA, at, 30, 1.5, 0.3);
                        Fx.p(c.w(), ParticleTypes.EXPLOSION, at, 2, 1, 0);
                        Fx.sound(c.w(), at, SoundEvents.BLOCK_ANVIL_LAND, 2f, 0.5f);
                        MythicPowers.ringWave(c, at.add(0, 0.2, 0), col, 10f, 8, new Quaternionf());
                        for (LivingEntity e : Targets.enemies(c, at, c.r(4))) {
                            Targets.hit(c, e, c.dmg(18));
                            Targets.knockFrom(e, at, 1.2, 0.6);
                        }
                    });
                    return true;
                })
                .aim(2, 4)
                .ultimate("Mech Suit", "Climb into a steaming mech suit: bigger, much stronger and tougher, with shoulder cannons that fire on their own.", 1400, c -> {
                    int dur = c.dur(600);
                    PowerManager.startTitan(c.p(), dur, 0.35);
                    Kit.buff(c, dur, col, Kit.fx(StatusEffects.RESISTANCE, dur, 2), Kit.fx(StatusEffects.STRENGTH, dur, 1),
                            Kit.fx(StatusEffects.FIRE_RESISTANCE, dur, 0));
                    DisplayEntity[] plates = new DisplayEntity[4];
                    for (int i = 0; i < 4; i++) plates[i] = Vfx.block(c.w(), c.chest(), (i < 2 ? Blocks.IRON_BLOCK : Blocks.BLAST_FURNACE).getDefaultState(), 0.45f, dur);
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_IRON_GOLEM_REPAIR, 2f, 0.6f);
                    Scheduler.repeat(c.p(), dur, age -> {
                        Vec3d p = c.p().getEntityPos();
                        double yaw = Math.toRadians(c.p().getBodyYaw());
                        Vec3d fwd = new Vec3d(-Math.sin(yaw), 0, Math.cos(yaw));
                        Vec3d side = new Vec3d(-fwd.z, 0, fwd.x);
                        double h = c.p().getHeight();
                        Vec3d[] spots = {p.add(side.multiply(0.6)).add(0, h * 0.85, 0), p.add(side.multiply(-0.6)).add(0, h * 0.85, 0),
                                p.subtract(fwd.multiply(0.5)).add(0, h * 0.55, 0).add(side.multiply(0.3)), p.subtract(fwd.multiply(0.5)).add(0, h * 0.55, 0).add(side.multiply(-0.3))};
                        for (int i = 0; i < 4; i++) Vfx.moveTo(plates[i], spots[i].add(-0.22, -0.22, -0.22));
                        if (age % 4 == 0) Fx.p(c.w(), ParticleTypes.CAMPFIRE_COSY_SMOKE, spots[2].add(0, 0.4, 0), 1, 0.05, 0.02);
                        if (age % 15 == 0) {
                            List<LivingEntity> foes = Targets.enemies(c, p, c.r(18));
                            for (int k = 0; k < Math.min(2, foes.size()); k++) {
                                LivingEntity e = foes.get(k);
                                Fx.line(c.w(), Fx.dust(col, 1.4f), spots[k], e.getEntityPos().add(0, 1, 0), 0.3, 1, 0.02);
                                Fx.p(c.w(), ParticleTypes.EXPLOSION, e.getEntityPos().add(0, 1, 0), 1, 0, 0);
                                Targets.hit(c, e, c.dmg(10));
                            }
                            if (!foes.isEmpty()) Fx.sound(c.w(), p, SoundEvents.ENTITY_GENERIC_EXPLODE, 0.8f, 1.5f);
                        }
                    });
                    return true;
                });
    }

    // ================================================================== CONSTELLATION (Mythic)
    private static void constellation() {
        int col = 0x6FA8FF;
        int white = 0xEAF2FF;
        Powers.add(new Power("constellation", "Constellation", col, Tier.MYTHIC, "Draw the stars and make them fall."))
                .primary("Star Link", "Stars mark up to 6 monsters and lines of starlight connect them into a constellation. Then the lines burn.", 60, c -> {
                    List<LivingEntity> foes = new ArrayList<>(Targets.enemies(c, c.pos(), c.r(28)));
                    if (foes.isEmpty()) return false;
                    foes.sort(java.util.Comparator.comparingDouble(e -> e.squaredDistanceTo(c.p())));
                    List<LivingEntity> marks = foes.subList(0, Math.min(c.n(6, 1), foes.size()));
                    List<Vec3d> pts = new ArrayList<>();
                    for (LivingEntity e : marks) {
                        Vec3d p = e.getEntityPos().add(0, e.getHeight() + 0.8, 0);
                        pts.add(p);
                        MythicPowers.flash(c, p, Vfx.Sprite.STAR, white, 2.5f, 3, 14, 6);
                    }
                    Scheduler.repeat(c.p(), 18, age -> {
                        for (int i = 0; i < pts.size() - 1; i++) Fx.line(c.w(), Fx.dust(col, 1.0f), pts.get(i), pts.get(i + 1), 0.4, 1, 0.01);
                    });
                    Scheduler.later(c.p(), 18, () -> {
                        for (int i = 0; i < pts.size() - 1; i++) {
                            Fx.line(c.w(), ParticleTypes.END_ROD, pts.get(i), pts.get(i + 1), 0.25, 1, 0.03);
                            Fx.line(c.w(), Fx.dust(white, 1.6f), pts.get(i), pts.get(i + 1), 0.25, 1, 0.03);
                        }
                        for (LivingEntity e : marks) {
                            Targets.hit(c, e, c.dmg(28));
                            e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 3));
                        }
                        Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 2f, 1.6f);
                    });
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 2f, 1.2f);
                    return true;
                })
                .secondary("Starfall Lance", "Five spears of starlight fall from the sky onto the monsters where you aim.", 140, c -> {
                    Vec3d at = Targets.lookPoint(c, c.r(40));
                    List<LivingEntity> foes = Targets.enemies(c, at, c.r(8));
                    for (int i = 0; i < c.n(5, 1); i++) {
                        Vec3d target = !foes.isEmpty() ? foes.get(i % foes.size()).getEntityPos()
                                : Targets.ground(c.w(), at.add(Fx.rand(-4, 4), 0, Fx.rand(-4, 4)));
                        int delay = i * 4;
                        Scheduler.later(c.p(), delay, () -> starSpear(c, target, col, white));
                    }
                    return true;
                })
                .aim(1, 8)
                .third("Celestial Sigil", "A giant glowing star is drawn on the ground around you. Monsters inside are frozen in place, then blasted.", 400, c -> {
                    Vec3d center = c.pos().add(0, 0.2, 0);
                    double r = c.r(12);
                    Vec3d[] pts = new Vec3d[5];
                    for (int i = 0; i < 5; i++) {
                        double a = -Math.PI / 2 + i * Math.PI * 2 / 5;
                        pts[i] = center.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                    }
                    List<LivingEntity> trapped = Targets.enemies(c, center, r);
                    for (LivingEntity e : trapped) {
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 10));
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 80, 0));
                    }
                    DisplayEntity ring = Vfx.sprite(c.w(), center, Vfx.Sprite.RING, col, DisplayEntity.BillboardMode.FIXED, 0.5f, 90);
                    Vfx.next(c.p(), () -> Vfx.scaleTo(ring, (float) r * 2.1f, 10));
                    Scheduler.repeat(c.p(), 80, age -> {
                        if (age % 2 != 0) return;
                        for (int i = 0; i < 5; i++) {
                            Fx.line(c.w(), Fx.dust(age > 60 ? white : col, 1.2f), pts[i], pts[(i + 2) % 5], 0.5, 1, 0.01);
                        }
                        for (Vec3d p : pts) Fx.p(c.w(), ParticleTypes.END_ROD, p.add(0, 0.5, 0), 1, 0.1, 0.02);
                    });
                    Scheduler.later(c.p(), 80, () -> {
                        MythicPowers.flash(c, center.add(0, 1, 0), Vfx.Sprite.STAR, white, (float) r * 2.2f, 2, 3, 12);
                        Fx.sound(c.w(), center, ModSounds.SUPERNOVA_BLAST, 2f, 1.6f);
                        for (LivingEntity e : Targets.enemies(c, center, r)) {
                            Targets.hit(c, e, c.dmg(60));
                            Targets.push(e, new Vec3d(0, 1.2, 0));
                        }
                    });
                    PowerManager.effectLasts(80);
                    Fx.sound(c.w(), center, SoundEvents.BLOCK_BEACON_ACTIVATE, 2f, 1.4f);
                    return true;
                })
                .aim(2, -12)
                .ultimate("The Night Sky Falls", "Hundreds of stars light up above the area where you aim, join into constellations, then the whole sky crashes down.", 1200, c -> {
                    Vec3d center = Targets.ground(c.w(), Targets.lookPoint(c, c.r(64)));
                    double r = c.r(20);
                    int gather = 50;
                    int fall = 60;
                    PowerManager.effectLasts(gather + fall + 20);
                    PowerManager.grantBlastImmunity(c.p(), gather + fall + 40);
                    List<Vec3d> stars = new ArrayList<>();
                    int n = c.n(60, 10);
                    for (int i = 0; i < n; i++) {
                        double a = Fx.random().nextDouble() * Math.PI * 2;
                        double rr = Math.sqrt(Fx.random().nextDouble()) * r;
                        stars.add(center.add(Math.cos(a) * rr, 30 + Fx.rand(0, 12), Math.sin(a) * rr));
                    }
                    for (int i = 0; i < stars.size(); i++) {
                        Vec3d s = stars.get(i);
                        int d = i * gather / stars.size();
                        Scheduler.later(c.p(), d, () -> {
                            DisplayEntity star = Vfx.glow(c.w(), s, Vfx.Sprite.STAR, Fx.random().nextBoolean() ? white : col, 0.3f, gather + fall);
                            Vfx.next(c.p(), () -> Vfx.scaleTo(star, (float) Fx.rand(1.2, 2.6), 6));
                        });
                    }
                    Scheduler.repeat(c.p(), gather + 10, age -> {
                        if (age < 20 || age % 3 != 0) return;
                        for (int i = 0; i + 1 < stars.size(); i += 2) {
                            if (stars.get(i).distanceTo(stars.get(i + 1)) < r) Fx.line(c.w(), Fx.dust(col, 0.9f), stars.get(i), stars.get(i + 1), 0.8, 1, 0.01);
                        }
                    });
                    Fx.sound(c.w(), center, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 4f, 0.5f);
                    Fx.sound(c.w(), c.pos(), ModSounds.HOLY_CHOIR, 3f, 1.4f);
                    for (int i = 0; i < stars.size(); i++) {
                        Vec3d s = stars.get(i);
                        Vec3d ground = Targets.ground(c.w(), new Vec3d(s.x, center.y + 4, s.z));
                        int d = gather + i * fall / stars.size();
                        Scheduler.later(c.p(), d, () -> {
                            Fx.line(c.w(), ParticleTypes.END_ROD, s, ground, 1.2, 1, 0.05);
                            Fx.line(c.w(), Fx.dust(white, 1.4f), s, ground, 0.8, 1, 0.05);
                            MythicPowers.flash(c, ground.add(0, 0.5, 0), Vfx.Sprite.FLARE, col, 4f, 1, 1, 6);
                            Fx.p(c.w(), ParticleTypes.END_ROD, ground, 10, 0.5, 0.2);
                            for (LivingEntity e : Targets.enemies(c, ground, 3.5)) Targets.hit(c, e, c.dmg(22));
                        });
                    }
                    Scheduler.later(c.p(), gather + fall + 4, () -> {
                        MythicPowers.flash(c, center.add(0, 4, 0), Vfx.Sprite.STAR, white, (float) r * 3f, 2, 5, 18);
                        MythicPowers.ringWave(c, center.add(0, 0.3, 0), col, (float) r * 3.2f, 24, new Quaternionf());
                        Fx.sound(c.w(), center, ModSounds.SUPERNOVA_BLAST, 4f, 1.2f);
                        for (LivingEntity e : Targets.enemies(c, center, r * 1.2)) {
                            MythicPowers.lootingHit(c, e, c.dmg(90));
                            Targets.knockFrom(e, center, 2.5, 1.0);
                        }
                    });
                    return true;
                })
                .aim(3, 20);
    }

    /** A spear of starlight falling onto a spot. */
    private static void starSpear(Ctx c, Vec3d target, int col, int white) {
        Vec3d ground = Targets.ground(c.w(), target);
        Vec3d top = ground.add(Fx.rand(-3, 3), 26, Fx.rand(-3, 3));
        Vec3d dir = ground.subtract(top).normalize();
        DisplayEntity spear = Vfx.sprite(c.w(), top, Vfx.Sprite.SPIKE, white, DisplayEntity.BillboardMode.FIXED, 0.01f, 22);
        Quaternionf rot = aimRot(dir.negate()).rotateX((float) Math.PI);
        if (spear != null) ((dev.powerascension.mixin.DisplayEntityInvoker) spear).pa$setTeleportDuration(3);
        Vfx.next(c.p(), () -> {
            Vfx.set(spear, new Vector3f(), aimRot(dir), new Vector3f(1.6f, 5f, 1.6f), 2);
            Vfx.moveTo(spear, ground.add(dir.multiply(-1.8)));
        });
        Fx.line(c.w(), Fx.dust(col, 1.1f), top, ground, 0.8, 1, 0.05);
        Scheduler.later(c.p(), 4, () -> {
            MythicPowers.flash(c, ground.add(0, 0.5, 0), Vfx.Sprite.STAR, white, 5f, 1, 2, 8);
            MythicPowers.ringWave(c, ground.add(0, 0.2, 0), col, 8f, 8, new Quaternionf());
            Fx.p(c.w(), ParticleTypes.END_ROD, ground, 20, 0.6, 0.3);
            Fx.sound(c.w(), ground, SoundEvents.ITEM_TRIDENT_THUNDER, 1.2f, 1.6f);
            for (LivingEntity e : Targets.enemies(c, ground, c.r(3))) Targets.hit(c, e, c.dmg(40));
        });
    }
}
