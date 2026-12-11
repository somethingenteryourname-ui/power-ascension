package dev.powerascension.power.list;

import dev.powerascension.fx.Vfx;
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
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/** New Adept, Master and Legendary powers. */
public final class NewPowers {

    private NewPowers() {
    }

    public static void register() {
        // ------------------------------------------------------------- SONIC (Adept)
        int sonic = 0x7DFFE0;
        Powers.add(new Power("sonic", "Sonic", sonic, Tier.ADEPT, "Speed and sound."))
                .primary("Sonic Dash", "Break the sound barrier: a blazing fast dash that hits everything you pass.", 60, c -> {
                    Kit.dash(c, 2.4, sonic, ParticleTypes.CLOUD, c.dmg(6), Kit.none());
                    Fx.p(c.w(), ParticleTypes.SONIC_BOOM, c.chest(), 1, 0, 0);
                    return true;
                })
                .secondary("Shriek", "A deafening scream in front of you that hurts and throws enemies.", 140, c -> {
                    Kit.cone(c, c.r(10), 35, c.dmg(7), sonic, ParticleTypes.SONIC_BOOM, 1.5, Kit.effect(StatusEffects.NAUSEA, 100, 0));
                    for (int i = 1; i <= 4; i++) Fx.p(c.w(), ParticleTypes.SONIC_BOOM, c.eye().add(c.look().multiply(i * 2)), 1, 0, 0);
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 1f, 1.4f);
                    return true;
                })
                .third("Pulse Wave", "Three pulses of sound ripple out from you.", 200, c -> {
                    for (int i = 0; i < 3; i++) {
                        Scheduler.later(c.p(), i * 8, () -> {
                            Kit.nova(c, c.p().getEntityPos(), c.r(7), c.dmg(4), sonic, ParticleTypes.NOTE, 0.8, Kit.none());
                            Fx.sound(c.w(), c.p().getEntityPos(), SoundEvents.BLOCK_NOTE_BLOCK_BASS, 1.5f, 0.5f);
                        });
                    }
                    return true;
                })
                .ultimate("Resonance", "A field of shattering sound hurts every enemy inside it again and again.", 900, c -> {
                    int dur = c.dur(160);
                    PowerManager.effectLasts(dur);
                    Kit.zone(c, c.pos(), c.r(10), dur, 8, sonic, ParticleTypes.NOTE, e -> {
                        Targets.hit(c, e, c.dmg(3));
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 20, 1));
                    });
                    Scheduler.repeat(c.p(), dur, age -> {
                        if (age % 16 == 0) Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 1.5f, 0.6f + age * 0.005f);
                    });
                    return true;
                });

        // ------------------------------------------------------------- MAGMA (Master)
        int magma = 0xFF5A10;
        Powers.add(new Power("magma", "Magma", magma, Tier.MASTER, "Molten rock from deep below."))
                .primary("Magma Ball", "Lob a ball of molten rock that bursts into flame.", 60, c -> {
                    Kit.bolt(c, c.look(), 1.3, 30, magma, ParticleTypes.LAVA, c.dmg(9), 3.0, Kit.burn(6),
                            at -> Fx.sound(c.w(), at, SoundEvents.BLOCK_LAVA_POP, 1.5f, 0.7f));
                    return true;
                })
                .secondary("Lava Geyser", "Geysers of lava erupt under every enemy near you.", 220, c -> {
                    List<LivingEntity> foes = Targets.enemies(c, c.pos(), c.r(14));
                    if (foes.isEmpty()) return false;
                    for (LivingEntity e : foes) {
                        Vec3d at = Targets.ground(c.w(), e.getEntityPos());
                        Scheduler.repeat(c.p(), 16, age -> {
                            Fx.column(c.w(), ParticleTypes.LAVA, at, age * 0.5, 0.6, 6);
                            Fx.column(c.w(), Fx.dust(magma, 1.8f), at, age * 0.5, 0.5, 8);
                            if (age == 4) {
                                Targets.hit(c, e, c.dmg(10));
                                e.setOnFireFor(8);
                                Targets.push(e, new Vec3d(0, 1.0, 0));
                                Fx.sound(c.w(), at, SoundEvents.BLOCK_LAVA_EXTINGUISH, 1f, 0.6f);
                            }
                        });
                    }
                    return true;
                })
                .third("Molten Armor", "Coat yourself in magma: fire proof, tougher, and you burn anything near you.", 600, c -> {
                    int dur = c.dur(400);
                    Kit.buff(c, dur, magma, Kit.fx(StatusEffects.FIRE_RESISTANCE, dur, 0), Kit.fx(StatusEffects.RESISTANCE, dur, 1));
                    Kit.aura(c, dur, c.r(3.5), 20, magma, ParticleTypes.FLAME, e -> {
                        Targets.hit(c, e, c.dmg(3));
                        e.setOnFireFor(4);
                    });
                    return true;
                })
                .ultimate("Magma Field", "The ground around you turns to magma, and the air burns monsters.", 1000, c -> {
                    BlockPos center = c.p().getBlockPos();
                    int r = (int) c.r(8);
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 600, 0));
                    for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                        if (x * x + z * z > r * r) continue;
                        for (int dy = 2; dy >= -3; dy--) {
                            BlockPos bp = center.add(x, dy, z);
                            BlockState st = c.w().getBlockState(bp);
                            if (!st.isAir() && c.w().getBlockState(bp.up()).isAir()) {
                                if (!World2.protectedBlock(c, bp, st, 50f) && st.isSolidBlock(c.w(), bp)) {
                                    c.w().setBlockState(bp, Blocks.MAGMA_BLOCK.getDefaultState());
                                }
                                break;
                            }
                        }
                    }
                    Kit.zone(c, c.pos(), c.r(8), c.dur(200), 20, magma, ParticleTypes.LAVA, e -> {
                        Targets.hit(c, e, c.dmg(5));
                        e.setOnFireFor(5);
                    });
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_LAVA_AMBIENT, 2f, 0.5f);
                    return true;
                });

        // ------------------------------------------------------------- VENOM (Legendary)
        int venom = 0x7CFF3A;
        Powers.add(new Power("venom", "Venom", venom, Tier.LEGENDARY, "Deadly toxins."))
                .primary("Venom Spit", "Spit venom that poisons and withers its target.", 50, c -> {
                    Kit.bolt(c, c.look(), 1.8, 25, venom, ParticleTypes.ITEM_SLIME, c.dmg(10), 2.0,
                            e -> {
                                e.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 120, 2));
                                e.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 80, 1));
                            }, at -> Fx.sound(c.w(), at, SoundEvents.ENTITY_SLIME_SQUISH, 1.2f, 0.6f));
                    return true;
                })
                .secondary("Toxic Cloud", "A thick poison cloud chokes every enemy inside.", 300, c -> {
                    Vec3d at = Targets.lookPoint(c, c.r(24));
                    Kit.zone(c, at, c.r(7), c.dur(160), 20, venom, ParticleTypes.ITEM_SLIME, e -> {
                        Targets.hit(c, e, c.dmg(4));
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 60, 2));
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 60, 1));
                    });
                    Scheduler.repeat(c.p(), c.dur(160), age -> Fx.p(c.w(), Fx.dust(0x3A8A1A, 3.0f), at.add(0, 1.5, 0), 6, c.r(7) * 0.5, 1, c.r(7) * 0.5, 0));
                    Fx.sound(c.w(), at, SoundEvents.ENTITY_PUFFER_FISH_BLOW_UP, 1.5f, 0.5f);
                    return true;
                })
                .third("Neurotoxin", "Toxin that jumps between enemies, paralysing them.", 240, c -> {
                    LivingEntity t = Targets.lookEntity(c, c.r(24));
                    if (t == null) {
                        List<LivingEntity> foes = Targets.enemies(c, c.pos(), c.r(16));
                        if (foes.isEmpty()) return false;
                        t = foes.get(0);
                    }
                    Kit.chain(c, t, c.n(5, 1), 8, c.dmg(12), venom, e -> {
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 4));
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 100, 2));
                    });
                    return true;
                })
                .ultimate("Plague", "A plague spreads from you: every enemy nearby withers away, and it keeps spreading.", 1400, c -> {
                    int dur = c.dur(300);
                    Kit.aura(c, dur, c.r(16), 20, venom, ParticleTypes.ITEM_SLIME, e -> {
                        Targets.hit(c, e, c.dmg(6));
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 60, 2));
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 60, 3));
                        Fx.p(c.w(), Fx.dust(venom, 1.4f), e.getEntityPos().add(0, 1, 0), 12, 0.4, 0);
                    });
                    MythicPowers.ringWave(c, c.pos().add(0, 0.2, 0), venom, (float) c.r(16) * 2, 14, new org.joml.Quaternionf());
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_WITHER_AMBIENT, 1.5f, 0.6f);
                    return true;
                });

        // ------------------------------------------------------------- ARCANIST (Legendary)
        int arcane = 0x5AA0FF;
        Powers.add(new Power("arcanist", "Arcanist", arcane, Tier.LEGENDARY, "Pure arcane magic."))
                .primary("Arcane Missiles", "Fire a burst of magic missiles that hunt down enemies.", 70, c -> {
                    Kit.homing(c, c.n(5, 1), arcane, ParticleTypes.ENCHANT, c.dmg(8), c.r(24), Kit.none());
                    return true;
                })
                .secondary("Mana Burst", "A burst of raw magic around you.", 200, c -> {
                    Kit.nova(c, c.pos(), c.r(9), c.dmg(16), arcane, ParticleTypes.ENCHANT, 1.6, Kit.none());
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_EVOKER_CAST_SPELL, 1.5f, 0.8f);
                    return true;
                })
                .third("Arcane Orbs", "Magic orbs circle you and shoot at enemies.", 500, c -> {
                    Kit.orbs(c, 4, c.dur(300), arcane, 12, c.r(14), c.dmg(6), Kit.none());
                    Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, 1.5f, 1f);
                    return true;
                })
                .ultimate("Arcane Cataclysm", "Arcane pillars crash down on every enemy around you.", 1400, c -> {
                    Kit.barrage(c, c.r(30), c.n(20, 4), 100, at -> {
                        Kit.pillarStrike(c, at, arcane, c.dmg(24), 3, ParticleTypes.ENCHANT, Kit.none());
                        Fx.sound(c.w(), at, SoundEvents.ENTITY_ILLUSIONER_CAST_SPELL, 1f, 1.2f);
                    });
                    MythicPowers.flash(c, c.pos().add(0, 25, 0), Vfx.Sprite.STAR, arcane, 30f, 10, 80, 20);
                    return true;
                });

        // ------------------------------------------------------------- CRIMSON (Legendary)
        int crimson = 0xD0102A;
        Powers.add(new Power("crimson", "Crimson", crimson, Tier.LEGENDARY, "Steal the life of your enemies."))
                .primary("Life Lance", "A crimson lance that hurts its target and heals you.", 60, c -> {
                    Kit.bolt(c, c.look(), 2.0, 25, crimson, ParticleTypes.DAMAGE_INDICATOR, c.dmg(12), 0,
                            Kit.lifesteal(c, c.dmg(5)), null);
                    return true;
                })
                .secondary("Crimson Nova", "A wave that drains every enemy around you to heal yourself.", 240, c -> {
                    Kit.nova(c, c.pos(), c.r(8), c.dmg(10), crimson, ParticleTypes.DAMAGE_INDICATOR, 0.8, Kit.lifesteal(c, c.dmg(2)));
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_WITHER_HURT, 1f, 1.2f);
                    return true;
                })
                .third("Hemorrhage", "Every enemy nearby keeps losing health for a while.", 400, c -> {
                    List<LivingEntity> foes = Targets.enemies(c, c.pos(), c.r(14));
                    if (foes.isEmpty()) return false;
                    Scheduler.repeat(c.p(), c.dur(160), age -> {
                        if (age % 20 != 0) return;
                        for (LivingEntity e : foes) {
                            if (!e.isAlive()) continue;
                            Targets.hit(c, e, c.dmg(4));
                            Fx.p(c.w(), Fx.dust(crimson, 1.2f), e.getEntityPos().add(0, 1, 0), 10, 0.3, 0);
                        }
                    });
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_PLAYER_HURT_SWEET_BERRY_BUSH, 1.5f, 0.5f);
                    return true;
                })
                .ultimate("Blood Moon", "A red moon rises: you steal life from every monster around you and grow stronger.", 1600, c -> {
                    int dur = c.dur(300);
                    c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, dur, 2));
                    MythicPowers.flash(c, c.pos().add(0, 30, 0), Vfx.Sprite.FLARE, crimson, 25f, 20, dur - 20, 20);
                    Kit.aura(c, dur, c.r(14), 20, crimson, ParticleTypes.DAMAGE_INDICATOR, e -> {
                        Targets.hit(c, e, c.dmg(5));
                        c.p().heal(c.dmg(1.5));
                        Fx.line(c.w(), Fx.dust(crimson, 1.0f), e.getEntityPos().add(0, 1, 0), c.p().getEntityPos().add(0, 1, 0), 0.4, 1, 0);
                    });
                    Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_WITHER_SPAWN, 0.6f, 1.6f);
                    return true;
                });
    }

}
