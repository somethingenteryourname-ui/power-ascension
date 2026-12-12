package dev.powerascension.power.list;

import dev.powerascension.fx.Vfx;
import dev.powerascension.mixin.DisplayEntityInvoker;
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
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Ascendant, the god-tier Mythic. Five abilities:
 * Ascension (become an angel), Judgment (smite everything far around you),
 * Divine Aegis (a holy shield bubble), Seraph's Wrath (a colossal aimed beam of holy light)
 * and Rapture (a pillar from the heavens that erases a huge crater out of the world).
 */
public final class AscendantPower {

    static final int LIGHT = 0xFFE9A0;
    static final int GOLD = 0xFFC83A;
    static final int WHITE = 0xFFFFFF;

    private AscendantPower() {
    }

    static void register() {
        Power power = new Power("ascendant", "Ascendant", LIGHT, Tier.MYTHIC, "Become a god.");
        Powers.add(power);
        power.primary("Ascension",
                        "A colossal pillar of light lifts you up and you burst into an angel: four golden wings, a double halo, "
                                + "flight and godlike strength for over a minute. The burst blasts monsters far away, and holy lances strike "
                                + "every monster near you each second.", 1500, AscendantPower::ascension)
                .secondary("Judgment",
                        "A giant holy sigil opens in the sky. Every monster in a gigantic area is lifted up and frozen, struck one by one "
                                + "by pillars of light, then a final wave of light washes over the land. Kills drop Looting V loot at your feet.",
                        400, AscendantPower::judgment)
                .third("Divine Aegis",
                        "A huge golden dome surrounds you: 30 golden hearts that refill, monsters that touch it are burned and thrown "
                                + "back, and arrows and fireballs that enter it turn to light.", 700, AscendantPower::aegis)
                .ultimate("Seraph's Wrath",
                        "You rise into the air on six blazing wings and fire a colossal beam of holy light wherever you look. "
                                + "Everything in its path is burned and smitten, and the spot it hits erupts with golden blasts.",
                        1200, AscendantPower::seraphsWrath)
                .fifth("Rapture",
                        "The sky splits open above where you aim. After a warning, a gigantic pillar of light slams down and erases "
                                + "everything in a huge area: blocks, trees, hills and monsters, leaving a giant smoking crater. "
                                + "Ores, trees, apples and amethyst it erases are harvested with Fortune VIII (ores come out smelted) "
                                + "and teleported to you.",
                        1800, AscendantPower::rapture);
    }

    // ================================================================== 1. ASCENSION

    private static boolean ascension(Ctx c) {
        int dur = c.dur(1500);
        PowerManager.effectLasts(dur);
        PowerManager.startFlight(c.p(), dur);
        PowerManager.grantBlastImmunity(c.p(), dur);
        StatusEffectInstance[] buffs = {
                new StatusEffectInstance(StatusEffects.STRENGTH, dur, 5),
                new StatusEffectInstance(StatusEffects.RESISTANCE, dur, 3),
                new StatusEffectInstance(StatusEffects.REGENERATION, dur, 4),
                new StatusEffectInstance(StatusEffects.SPEED, dur, 2),
                new StatusEffectInstance(StatusEffects.HASTE, dur, 2),
                new StatusEffectInstance(StatusEffects.JUMP_BOOST, dur, 2),
                new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, dur, 0),
                new StatusEffectInstance(StatusEffects.ABSORPTION, dur, 7),
                new StatusEffectInstance(StatusEffects.NIGHT_VISION, dur, 0, false, false, true)};
        for (StatusEffectInstance b : buffs) c.p().addStatusEffect(b);
        c.p().setHealth(c.p().getMaxHealth());
        c.p().getHungerManager().setFoodLevel(20);

        Vec3d base = c.pos();
        Fx.sound(c.w(), base, ModSounds.HOLY_CHOIR, 5f, 0.9f);
        Fx.sound(c.w(), base, SoundEvents.BLOCK_BEACON_ACTIVATE, 4f, 0.6f);

        // a spinning holy sigil forms on the ground under you
        sigil(c, base.add(0, 0.15, 0), (float) c.r(14), 40);
        // the pillar of light from the heavens, then you are lifted up in it
        MythicPowers.pillar(c, base, GOLD, 14f, 180f, 8, 24, 20);
        MythicPowers.pillar(c, base, WHITE, 5f, 180f, 8, 24, 20);
        Scheduler.repeat(c.p(), 20, age -> {
            Targets.setVel(c.p(), new Vec3d(0, 0.42, 0));
            Fx.spiral(c.w(), ParticleTypes.END_ROD, c.pos(), 2.5, 4, 1.5, 24, age * 0.35);
            if (age % 4 == 0) Fx.p(c.w(), Fx.dust(GOLD, 1.0f), c.pos().add(0, 1, 0), 20, 2.0, 0.05);
        });

        // the burst: you become an angel
        Scheduler.later(c.p(), 20, () -> {
            Vec3d at = c.chest();
            MythicPowers.flash(c, at, Vfx.Sprite.FLARE, WHITE, 26f, 2, 3, 18);
            MythicPowers.flash(c, at, Vfx.Sprite.STAR, GOLD, 40f, 3, 2, 18);
            MythicPowers.ringWave(c, at, GOLD, (float) c.r(45) * 2f, 18, new Quaternionf());
            MythicPowers.ringWave(c, at, WHITE, (float) c.r(30) * 2f, 14, new Quaternionf().rotateX((float) Math.toRadians(90)));
            Fx.p(c.w(), ParticleTypes.TOTEM_OF_UNDYING, at, 400, 1.5, 1.4);
            Fx.sphereVel(c.w(), Fx.dust(LIGHT, 1.2f), at, 2, 120, 1.2);
            Fx.sound(c.w(), at, ModSounds.SUPERNOVA_BLAST, 3f, 1.6f);
            Fx.sound(c.w(), at, SoundEvents.ITEM_TOTEM_USE, 2f, 0.8f);
            for (LivingEntity e : Targets.enemies(c, c.pos(), c.r(40))) {
                Targets.hit(c, e, c.dmg(45));
                Targets.knockFrom(e, c.pos(), 3.0, 1.0);
                e.setOnFireFor(6);
            }
        });

        // halo (two rings) and four wings that follow you
        int life = dur + 10;
        DisplayEntity halo = Vfx.sprite(c.w(), c.pos(), Vfx.Sprite.RING, GOLD, DisplayEntity.BillboardMode.FIXED, 0.01f, life);
        DisplayEntity halo2 = Vfx.sprite(c.w(), c.pos(), Vfx.Sprite.RING, WHITE, DisplayEntity.BillboardMode.FIXED, 0.01f, life);
        DisplayEntity haloGlow = Vfx.glow(c.w(), c.pos(), Vfx.Sprite.FLARE, GOLD, 0.01f, life);
        DisplayEntity backGlow = Vfx.glow(c.w(), c.pos(), Vfx.Sprite.FLARE, LIGHT, 0.01f, life);
        for (DisplayEntity d : new DisplayEntity[]{halo, halo2, haloGlow, backGlow}) follow(d);
        Wings wings = new Wings(c, c.mastery() >= 40 ? 3 : 2, wingColor(c, 0xFFF3C8), 2.9f, life);

        Scheduler.run(c.p(), age -> {
            boolean active = PowerManager.isFlying(c.p()) && age < dur;
            if (!active) {
                for (DisplayEntity d : new DisplayEntity[]{halo, halo2, haloGlow, backGlow}) Vfx.kill(d);
                wings.kill();
                MythicPowers.flash(c, c.chest(), Vfx.Sprite.FLARE, GOLD, 8f, 2, 1, 12);
                Fx.p(c.w(), ParticleTypes.END_ROD, c.chest(), 80, 1.2, 0.2);
                Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_BEACON_DEACTIVATE, 2f, 1.2f);
                return true;
            }
            Vec3d p = c.p().getEntityPos();
            float h = c.p().getHeight();
            Vfx.moveTo(halo, p.add(0, h + 0.35, 0));
            Vfx.moveTo(halo2, p.add(0, h + 0.55, 0));
            Vfx.moveTo(haloGlow, p.add(0, h + 0.4, 0));
            Vfx.moveTo(backGlow, wings.shoulders());
            wings.update(age);
            if (age % 2 == 0) {
                Vfx.scaleTo(halo, new Vector3f(0.8f, 1, 0.8f), new Quaternionf().rotateY(age * 0.06f), 2);
                Vfx.scaleTo(halo2, new Vector3f(0.5f, 1, 0.5f), new Quaternionf().rotateY(-age * 0.09f), 2);
                Vfx.scaleTo(haloGlow, 1.2f + (float) Math.sin(age * 0.2) * 0.2f, 2);
                Vfx.scaleTo(backGlow, 3.2f + (float) Math.sin(age * 0.1) * 0.4f, 2);
            }
            if (age % 3 == 0) {
                Fx.p(c.w(), ParticleTypes.END_ROD, wings.shoulders(), 3, 1.2, 0.02);
                Fx.p(c.w(), Fx.dust(LIGHT, 0.8f), p.add(0, 0.2, 0), 4, 0.4, 0.0);
            }
            // holy lances: every monster near you gets struck from the sky
            if (age > 20 && age % 15 == 0) {
                List<LivingEntity> foes = Targets.enemies(c, p, c.r(28));
                foes.sort(Comparator.comparingDouble(e -> e.squaredDistanceTo(c.p())));
                for (int i = 0; i < Math.min(10, foes.size()); i++) {
                    LivingEntity e = foes.get(i);
                    Vec3d ep = e.getEntityPos();
                    MythicPowers.pillar(c, ep, GOLD, 1.8f, 40f, 1, 3, 6);
                    MythicPowers.flash(c, ep.add(0, 1, 0), Vfx.Sprite.FLARE, WHITE, 3f, 1, 1, 6);
                    Fx.line(c.w(), Fx.dust(GOLD, 1.0f), wings.shoulders(), ep.add(0, 1, 0), 0.8, 1, 0.05);
                    Fx.p(c.w(), ParticleTypes.END_ROD, ep.add(0, 1, 0), 14, 0.3, 0.2);
                    Targets.hit(c, e, c.dmg(30));
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 60, 0));
                    e.setOnFireFor(3);
                    if (c.p().getHealth() < c.p().getMaxHealth()) c.p().heal(1f);
                }
                if (!foes.isEmpty()) Fx.sound(c.w(), p, ModSounds.SMITE, 0.7f, 1.5f);
            }
            if (age % 100 == 0 && age > 0) Fx.sound(c.w(), p, ModSounds.HOLY_CHOIR, 0.6f, 1.2f);
            return false;
        });
        return true;
    }

    // ================================================================== 2. JUDGMENT

    private static boolean judgment(Ctx c) {
        List<LivingEntity> foes = new ArrayList<>(Targets.enemies(c, c.pos(), c.r(128)));
        if (foes.isEmpty()) {
            c.p().sendMessage(Text.literal("No monsters to judge.").withColor(LIGHT), true);
            return false;
        }
        foes.sort(Comparator.comparingDouble(e -> e.squaredDistanceTo(c.p())));
        List<LivingEntity> list = new ArrayList<>(foes.subList(0, Math.min(200, foes.size())));
        int perTick = 3;
        int lift = 20;
        int strikeStart = 34;
        int strikeTicks = (list.size() + perTick - 1) / perTick;
        int finale = strikeStart + strikeTicks + 14;
        PowerManager.grantBlastImmunity(c.p(), finale + 40);
        PowerManager.effectLasts(finale + 10);

        // ---- the sky opens: a giant rotating sigil far above you
        Vec3d above = c.pos().add(0, 45, 0);
        float size = (float) c.r(60);
        DisplayEntity[] rings = {
                Vfx.sprite(c.w(), above, Vfx.Sprite.RING, GOLD, DisplayEntity.BillboardMode.FIXED, 0.5f, finale + 30),
                Vfx.sprite(c.w(), above.add(0, -3, 0), Vfx.Sprite.RING, WHITE, DisplayEntity.BillboardMode.FIXED, 0.5f, finale + 30),
                Vfx.sprite(c.w(), above.add(0, -6, 0), Vfx.Sprite.RING, LIGHT, DisplayEntity.BillboardMode.FIXED, 0.5f, finale + 30),
                Vfx.sprite(c.w(), above.add(0, -9, 0), Vfx.Sprite.STAR, GOLD, DisplayEntity.BillboardMode.FIXED, 0.5f, finale + 30)};
        float[] scales = {size * 2f, size * 1.4f, size * 0.8f, size * 0.9f};
        Scheduler.repeat(c.p(), finale + 24, age -> {
            if (age % 2 != 0) return;
            float grow = Math.min(1f, age / 20f);
            float fade = age > finale ? Math.max(0.01f, (finale + 22 - age) / 22f) : 1f;
            for (int i = 0; i < rings.length; i++) {
                Quaternionf rot = i == 3
                        ? new Quaternionf().rotateX((float) (Math.PI / 2)).rotateZ(age * 0.015f)
                        : new Quaternionf().rotateY(age * 0.02f * (i % 2 == 0 ? 1 : -1.5f));
                Vfx.scaleTo(rings[i], new Vector3f(scales[i] * grow * fade), rot, 2);
            }
        });
        MythicPowers.flash(c, above, Vfx.Sprite.FLARE, GOLD, 60f, 12, finale - 12, 25);
        MythicPowers.flash(c, above, Vfx.Sprite.STAR, WHITE, 80f, 12, finale - 12, 25);
        MythicPowers.pillar(c, c.pos(), GOLD, 6f, 46f, 6, finale, 20);
        MythicPowers.pillar(c, c.pos(), WHITE, 2f, 46f, 6, finale, 20);
        Fx.sound(c.w(), c.pos(), ModSounds.HOLY_CHOIR, 5f, 0.7f);
        Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_BELL_USE, 4f, 0.4f);
        Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_BEACON_ACTIVATE, 4f, 0.5f);
        Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_END_PORTAL_SPAWN, 2f, 1.4f);

        // ---- every monster is lifted up into the air and held there, awaiting judgment
        java.util.Set<LivingEntity> held = new java.util.HashSet<>();
        java.util.Map<LivingEntity, DisplayEntity> marks = new java.util.HashMap<>();
        for (LivingEntity e : list) {
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, lift, 2));
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, finale + 40, 6));
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, finale + 40, 4));
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, finale + 40, 0));
            Vec3d feet = Targets.ground(c.w(), e.getEntityPos());
            MythicPowers.ringWave(c, feet.add(0, 0.15, 0), GOLD, Math.max(3f, e.getWidth() * 4f), 12, new Quaternionf());
            Fx.p(c.w(), ParticleTypes.END_ROD, feet.add(0, 0.3, 0), 10, 0.5, 0.05);
            // a spinning golden mark around the chest
            DisplayEntity mark = Vfx.sprite(c.w(), chest(e), Vfx.Sprite.RING, GOLD, DisplayEntity.BillboardMode.FIXED, 0.01f, finale + 10);
            if (mark != null) {
                follow(mark);
                marks.put(e, mark);
            }
        }
        Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, 3f, 0.7f);

        Scheduler.repeat(c.p(), finale, age -> {
            // stop them in the air once they have risen
            if (age == lift) {
                for (LivingEntity e : list) {
                    if (!e.isAlive()) continue;
                    if (!e.hasNoGravity()) {
                        e.setNoGravity(true);
                        held.add(e);
                    }
                    e.removeStatusEffect(StatusEffects.LEVITATION);
                    Targets.setVel(e, Vec3d.ZERO);
                }
            }
            int shown = 0;
            for (LivingEntity e : list) {
                DisplayEntity mark = marks.get(e);
                if (!e.isAlive()) continue;
                if (age > lift && held.contains(e)) Targets.setVel(e, new Vec3d(0, Math.sin((age + e.getId()) * 0.25) * 0.02, 0));
                if (mark != null && !mark.isRemoved()) {
                    Vfx.moveTo(mark, chest(e));
                    if (age % 2 == 0) {
                        float w = Math.max(1.6f, e.getWidth() * 2.6f) * Math.min(1f, age / 8f);
                        Vfx.scaleTo(mark, new Vector3f(w), new Quaternionf().rotateX(0.35f).rotateY(age * 0.25f), 2);
                    }
                }
                // chains of light from the sigil to the nearest ones, and motes swirling around them
                if (shown++ < 40 && age % 5 == 0 && age < strikeStart + 6) {
                    Fx.line(c.w(), Fx.dust(GOLD, 0.9f), chest(e), new Vec3d(e.getX(), above.y - 8, e.getZ()), 1.5, 1, 0.02);
                    Fx.ring(c.w(), Fx.dust(LIGHT, 0.8f), chest(e), e.getWidth() + 0.6, 10, age * 0.3);
                }
            }
            if (age == lift) Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_BEACON_POWER_SELECT, 3f, 0.6f);
        });

        // ---- then judgment: a pillar from the heavens and huge golden spikes stab each one through the chest
        Scheduler.repeat(c.p(), strikeStart + strikeTicks + 1, age -> {
            if (age < strikeStart) return;
            int start = (age - strikeStart) * perTick;
            for (int i = start; i < Math.min(list.size(), start + perTick); i++) {
                LivingEntity e = list.get(i);
                if (!e.isAlive()) continue;
                judge(c, e, marks.get(e), held.contains(e));
            }
        });

        // ---- a final wave of light washes over the whole land, and the sigil closes
        Scheduler.later(c.p(), finale, () -> {
            for (LivingEntity e : held) if (e.isAlive()) e.setNoGravity(false);
            for (DisplayEntity m : marks.values()) Vfx.kill(m);
            Vec3d at = c.pos().add(0, 0.3, 0);
            MythicPowers.ringWave(c, at, GOLD, (float) c.r(128) * 2f, 30, new Quaternionf());
            MythicPowers.ringWave(c, at.add(0, 1.5, 0), WHITE, (float) c.r(90) * 2f, 24, new Quaternionf());
            MythicPowers.ringWave(c, above, GOLD, size * 2.6f, 20, new Quaternionf());
            MythicPowers.flash(c, c.chest(), Vfx.Sprite.FLARE, WHITE, 20f, 2, 2, 14);
            MythicPowers.flash(c, above, Vfx.Sprite.FLARE, WHITE, 90f, 2, 3, 18);
            Fx.p(c.w(), ParticleTypes.TOTEM_OF_UNDYING, c.chest(), 200, 1.2, 1.0);
            Fx.sound(c.w(), at, ModSounds.SUPERNOVA_BLAST, 3f, 1.8f);
            Fx.sound(c.w(), at, ModSounds.HOLY_CHOIR, 3f, 1.3f);
            for (LivingEntity e : Targets.enemies(c, at, c.r(128))) MythicPowers.lootingHit(c, e, c.dmg(120));
        });
        c.p().sendMessage(Text.literal("Judgment falls on " + list.size() + " monsters.").withColor(LIGHT), true);
        return true;
    }

    private static Vec3d chest(LivingEntity e) {
        return e.getEntityPos().add(0, e.getHeight() * 0.62, 0);
    }

    /** One monster's judgment: a pillar of light, then 4 giant golden spikes thrust into its chest. */
    private static void judge(Ctx c, LivingEntity e, DisplayEntity mark, boolean held) {
        Vec3d heart = chest(e);
        MythicPowers.smite(c, e.getEntityPos(), GOLD);
        if (mark != null) {
            Vfx.scaleTo(mark, new Vector3f(Math.max(1.6f, e.getWidth() * 2.6f) * 2.2f), new Quaternionf().rotateX(0.35f), 3);
            Scheduler.later(c.p(), 4, () -> Vfx.kill(mark));
        }
        float big = Math.max(1f, e.getHeight() / 1.9f);
        double baseYaw = Fx.rand(0, Math.PI * 2);
        for (int k = 0; k < 4; k++) {
            // three spikes rise at an angle from around it, one comes down from above
            double yaw = baseYaw + k * (Math.PI * 2 / 3);
            double pitch = k == 3 ? Math.toRadians(80) : Math.toRadians(-Fx.rand(38, 58));
            // direction the spike travels (from where it appears toward the heart): down for the top one, up-and-in for the others
            Vec3d dir = new Vec3d(Math.cos(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.sin(yaw) * Math.cos(pitch));
            float len = (float) Fx.rand(4.6, 5.6) * big;
            float wdt = 2.7f * big;
            Vec3d end = heart.subtract(dir.multiply(len / 2 - 1.0 * big));
            Vec3d start = heart.subtract(dir.multiply(len / 2 + 7));
            Quaternionf rot = new Quaternionf().rotationTo(0, 1, 0, (float) dir.x, (float) dir.y, (float) dir.z);
            int delay = k == 3 ? 3 : k;
            int color = k == 3 ? WHITE : (k == 1 ? LIGHT : GOLD);
            Scheduler.later(c.p(), delay, () -> {
                DisplayEntity spike = Vfx.sprite(c.w(), start, Vfx.Sprite.SPIKE, color, DisplayEntity.BillboardMode.FIXED, 0.01f, 30);
                if (spike == null) return;
                ((DisplayEntityInvoker) spike).pa$setTeleportDuration(3);
                Vfx.next(c.p(), () -> {
                    Vfx.set(spike, new Vector3f(), rot, new Vector3f(wdt, len, wdt), 2);
                    Vfx.moveTo(spike, end);
                });
                Fx.line(c.w(), Fx.dust(color, 1.0f), start, end, 0.6, 1, 0.02);
                // lodged in the chest, then shatter into light
                Scheduler.later(c.p(), 19, () -> {
                    Vfx.set(spike, new Vector3f(), rot, new Vector3f(wdt * 1.6f, len * 0.2f, wdt * 1.6f), 4);
                    Fx.line(c.w(), ParticleTypes.END_ROD, end.subtract(dir.multiply(len / 2)), end.add(dir.multiply(len / 2)), 0.5, 1, 0.08);
                });
            });
        }
        // the moment the spikes hit
        Scheduler.later(c.p(), 4, () -> {
            MythicPowers.flash(c, heart, Vfx.Sprite.STAR, WHITE, 5f * big, 1, 2, 8);
            MythicPowers.flash(c, heart, Vfx.Sprite.FLARE, GOLD, 4f * big, 1, 3, 8);
            Fx.p(c.w(), ParticleTypes.CRIT, heart, 30, 0.4, 0.6);
            Fx.p(c.w(), ParticleTypes.ENCHANTED_HIT, heart, 20, 0.4, 0.5);
            Fx.p(c.w(), Fx.dust(GOLD, 1.4f), heart, 20, 0.5, 0.2);
            Fx.sound(c.w(), heart, SoundEvents.ITEM_TRIDENT_HIT, 1.6f, 0.6f);
            Fx.sound(c.w(), heart, SoundEvents.BLOCK_AMETHYST_BLOCK_BREAK, 1.6f, 0.7f);
            Fx.sound(c.w(), heart, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1.2f, 0.8f);
            if (!e.isAlive()) return;
            boolean undead = e.getType().isIn(EntityTypeTags.UNDEAD);
            e.setOnFireFor(10);
            MythicPowers.lootingHit(c, e, c.dmg(undead ? 400 : 250));
            if (held && e.isAlive()) e.setNoGravity(false);
            if (!e.isAlive()) {
                // its soul rises out of the light
                Scheduler.repeat(c.p(), 16, t -> {
                    if (t % 2 != 0) return;
                    Fx.p(c.w(), ParticleTypes.SOUL, heart.add(0, t * 0.18, 0), 2, 0.25, 0.02);
                    Fx.p(c.w(), ParticleTypes.END_ROD, heart.add(0, t * 0.25, 0), 1, 0.15, 0.02);
                });
            }
        });
        Scheduler.later(c.p(), 23, () -> {
            Fx.sound(c.w(), heart, SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, 1.2f, 1.4f);
            Fx.p(c.w(), ParticleTypes.END_ROD, heart, 25, 0.8, 0.15);
            Fx.p(c.w(), Fx.dust(LIGHT, 1.2f), heart, 15, 0.9, 0.1);
        });
    }

    // ================================================================== 3. DIVINE AEGIS

    private static boolean aegis(Ctx c) {
        int dur = c.dur(500);
        double radius = c.r(6);
        PowerManager.effectLasts(dur);
        Kit.buff(c, dur, GOLD, Kit.fx(StatusEffects.ABSORPTION, dur, 14), Kit.fx(StatusEffects.RESISTANCE, dur, 3),
                Kit.fx(StatusEffects.REGENERATION, dur, 2));
        DisplayEntity dome = Vfx.glow(c.w(), c.chest(), Vfx.Sprite.SHELL, GOLD, 0.3f, dur + 6);
        DisplayEntity inner = Vfx.glow(c.w(), c.chest(), Vfx.Sprite.SHELL, WHITE, 0.3f, dur + 6);
        DisplayEntity floor = Vfx.sprite(c.w(), c.pos().add(0, 0.1, 0), Vfx.Sprite.RING, GOLD, DisplayEntity.BillboardMode.FIXED, 0.3f, dur + 6);
        DisplayEntity[] orbs = new DisplayEntity[4];
        for (int i = 0; i < orbs.length; i++) {
            orbs[i] = Vfx.glow(c.w(), c.chest(), Vfx.Sprite.STAR, LIGHT, 1.2f, dur + 6);
            follow(orbs[i]);
        }
        for (DisplayEntity d : new DisplayEntity[]{dome, inner, floor}) follow(d);
        float diameter = (float) radius * 2f;
        Vfx.next(c.p(), () -> {
            Vfx.scaleTo(dome, diameter, 10);
            Vfx.scaleTo(inner, diameter * 0.92f, 12);
            Vfx.scaleTo(floor, new Vector3f(diameter), new Quaternionf(), 10);
        });
        MythicPowers.flash(c, c.chest(), Vfx.Sprite.FLARE, WHITE, diameter, 3, 2, 10);
        Fx.sphere(c.w(), Fx.dust(GOLD, 1.2f), c.chest(), radius, 160);
        Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_BEACON_POWER_SELECT, 3f, 0.7f);
        Fx.sound(c.w(), c.pos(), ModSounds.HOLY_CHOIR, 2f, 1.4f);

        Scheduler.repeat(c.p(), dur, age -> {
            Vec3d center = c.chest();
            Vfx.moveTo(dome, center);
            Vfx.moveTo(inner, center);
            Vfx.moveTo(floor, c.pos().add(0, 0.1, 0));
            for (int i = 0; i < orbs.length; i++) {
                double a = age * 0.12 + i * Math.PI / 2;
                Vfx.moveTo(orbs[i], center.add(Math.cos(a) * radius * 0.8, Math.sin(age * 0.07 + i) * 1.2, Math.sin(a) * radius * 0.8));
            }
            if (age % 2 == 0) Vfx.scaleTo(floor, new Vector3f(diameter), new Quaternionf().rotateY(age * 0.05f), 2);
            if (age % 4 == 0) Fx.ring(c.w(), Fx.dust(LIGHT, 0.9f), c.pos().add(0, 0.2, 0), radius, 30, age * 0.1);
            // the golden hearts refill every 5 seconds
            if (age % 100 == 0 && age > 0) {
                c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, dur - age, 14));
                MythicPowers.flash(c, center, Vfx.Sprite.FLARE, GOLD, diameter * 0.8f, 2, 1, 6);
                Fx.sound(c.w(), center, SoundEvents.ITEM_TOTEM_USE, 0.5f, 1.8f);
            }
            // arrows and fireballs that enter turn to light
            Box box = Box.of(center, radius * 2, radius * 2, radius * 2);
            for (ProjectileEntity pr : c.w().getEntitiesByClass(ProjectileEntity.class, box, x -> x.getOwner() != c.p())) {
                if (pr.getEntityPos().distanceTo(center) > radius) continue;
                MythicPowers.flash(c, pr.getEntityPos(), Vfx.Sprite.FLARE, WHITE, 2.5f, 1, 1, 5);
                Fx.p(c.w(), ParticleTypes.END_ROD, pr.getEntityPos(), 10, 0.2, 0.15);
                pr.discard();
            }
            // monsters that touch the dome are burned and thrown back
            if (age % 10 == 0) {
                for (LivingEntity e : Targets.enemies(c, center, radius + 1)) {
                    Targets.hit(c, e, c.dmg(22));
                    Targets.knockFrom(e, center, 2.6, 0.6);
                    e.setOnFireFor(5);
                    Fx.line(c.w(), Fx.dust(GOLD, 1.2f), center, e.getEntityPos().add(0, 1, 0), 0.5, 1, 0.05);
                    Fx.sound(c.w(), e.getEntityPos(), SoundEvents.ITEM_SHIELD_BLOCK, 0.8f, 1.6f);
                }
            }
            if (age == dur - 1) {
                MythicPowers.flash(c, center, Vfx.Sprite.SHELL, GOLD, diameter * 1.3f, 1, 1, 8);
                Fx.sound(c.w(), center, SoundEvents.BLOCK_BEACON_DEACTIVATE, 2f, 1.3f);
            }
        });
        return true;
    }

    // ================================================================== 4. SERAPH'S WRATH

    private static boolean seraphsWrath(Ctx c) {
        int dur = c.dur(140);
        double length = c.r(100);
        PowerManager.effectLasts(dur + 15);
        PowerManager.startFlight(c.p(), dur + 15);
        PowerManager.grantBlastImmunity(c.p(), dur + 40);
        c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, dur + 15, 3));
        c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, dur + 80, 0));

        Fx.sound(c.w(), c.pos(), ModSounds.POWER_CHARGE, 3f, 0.8f);
        Fx.sound(c.w(), c.pos(), ModSounds.HOLY_CHOIR, 4f, 1.0f);
        MythicPowers.pillar(c, c.pos(), GOLD, 7f, 120f, 6, 6, 14);
        Wings wings = new Wings(c, 3, wingColor(c, 0xFFD56B), 3.1f + (c.mastery() >= 50 ? 0.6f : 0f), dur + 20);
        DisplayEntity charge = Vfx.glow(c.w(), c.chest(), Vfx.Sprite.FLARE, WHITE, 0.2f, dur + 20);
        follow(charge);
        Vfx.pulse(c.p(), charge, 6f, 14, 2, 6);

        // the beam: two crossed glowing planes (gold outside, white core) aimed where you look
        DisplayEntity[] beam = {
                Vfx.sprite(c.w(), c.eye(), Vfx.Sprite.PILLAR, GOLD, DisplayEntity.BillboardMode.FIXED, 0.01f, dur + 20),
                Vfx.sprite(c.w(), c.eye(), Vfx.Sprite.PILLAR, GOLD, DisplayEntity.BillboardMode.FIXED, 0.01f, dur + 20),
                Vfx.sprite(c.w(), c.eye(), Vfx.Sprite.PILLAR, WHITE, DisplayEntity.BillboardMode.FIXED, 0.01f, dur + 20),
                Vfx.sprite(c.w(), c.eye(), Vfx.Sprite.PILLAR, WHITE, DisplayEntity.BillboardMode.FIXED, 0.01f, dur + 20)};
        for (DisplayEntity d : beam) follow(d);
        DisplayEntity impact = Vfx.glow(c.w(), c.eye(), Vfx.Sprite.FLARE, GOLD, 0.2f, dur + 20);
        DisplayEntity impactCore = Vfx.glow(c.w(), c.eye(), Vfx.Sprite.STAR, WHITE, 0.2f, dur + 20);
        follow(impact);
        follow(impactCore);

        Scheduler.run(c.p(), age -> {
            wings.update(age);
            Vfx.moveTo(charge, wings.shoulders().add(c.look().multiply(0.8)));
            // the first 15 ticks you rise and charge up
            if (age < 15) {
                Targets.setVel(c.p(), new Vec3d(0, 0.35, 0));
                Fx.sphereVel(c.w(), Fx.dust(GOLD, 1.0f), c.chest(), 4, 12, -0.25);
                return false;
            }
            if (age >= dur + 15) {
                for (DisplayEntity d : beam) Vfx.kill(d);
                Vfx.kill(impact);
                Vfx.kill(impactCore);
                Vfx.kill(charge);
                wings.kill();
                Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_BEACON_DEACTIVATE, 2f, 0.8f);
                return true;
            }
            int t = age - 15;
            Targets.setVel(c.p(), Vec3d.ZERO);
            Vec3d eye = c.eye();
            Vec3d look = c.look();
            Vec3d flat = new Vec3d(look.x, 0, look.z);
            Vec3d right = flat.lengthSquared() < 1e-4 ? new Vec3d(1, 0, 0) : new Vec3d(-flat.z, 0, flat.x).normalize();
            // from your right hand, so the beam is not edge-on to your own eyes
            Vec3d start = eye.add(look.multiply(1.4)).add(0, -0.6, 0).add(right.multiply(0.4));
            BlockHitResult hit = c.w().raycast(new RaycastContext(start, eye.add(look.multiply(length)),
                    RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, c.p()));
            Vec3d end = hit.getType() == HitResult.Type.MISS ? eye.add(look.multiply(length)) : hit.getPos();
            float len = (float) start.distanceTo(end);
            Vec3d dir = end.subtract(start).normalize();
            Quaternionf q = new Quaternionf().rotationTo(0, 1, 0, (float) dir.x, (float) dir.y, (float) dir.z);
            Vec3d middle = start.add(end).multiply(0.5);
            float pulse = 1f + (float) Math.sin(t * 0.8) * 0.12f;
            float startUp = Math.min(1f, t / 5f);
            float outer = 4.2f * pulse * startUp, core = 1.5f * pulse * startUp;
            for (int i = 0; i < beam.length; i++) {
                Vfx.moveTo(beam[i], middle);
                float wdt = i < 2 ? outer : core;
                Quaternionf rot = new Quaternionf(q).rotateY((float) (i % 2 == 0 ? Math.PI / 4 : -Math.PI / 4));
                Vfx.scaleTo(beam[i], new Vector3f(wdt, len, wdt), rot, 1);
            }
            // a solid core of light particles along the beam
            Fx.line(c.w(), Fx.dust(WHITE, 2.4f), start, end, 0.4, 1, 0.05);
            Fx.line(c.w(), Fx.dust(GOLD, 3.0f), start, end, 0.5, 2, 0.35);
            Vfx.moveTo(impact, end);
            Vfx.moveTo(impactCore, end);
            if (t % 2 == 0) {
                Vfx.scaleTo(impact, 9f * pulse * startUp, 2);
                Vfx.scaleTo(impactCore, 6f * pulse * startUp, 2);
            }
            // sparks along the beam and at the impact
            Fx.helix(c.w(), ParticleTypes.END_ROD, start, end, 1.4, 0.15, t * 0.5, 1.5);
            Fx.p(c.w(), Fx.dust(GOLD, 2.0f), end, 12, 1.2, 0.2);
            Fx.p(c.w(), ParticleTypes.FLAME, end, 6, 0.8, 0.1);
            if (t % 5 == 0) Fx.sound(c.w(), eye, SoundEvents.ENTITY_GUARDIAN_ATTACK, 1.2f, 0.6f);

            // everything in the beam is burned and smitten
            if (t % 3 == 0) {
                Box box = new Box(start, end).expand(3.5);
                for (LivingEntity e : c.w().getEntitiesByClass(LivingEntity.class, box, x -> Targets.isEnemy(x, c.p()))) {
                    Vec3d mid2 = e.getEntityPos().add(0, e.getHeight() / 2, 0);
                    if (Kit.dist(mid2, start, end) > 2.5 + e.getWidth() / 2) continue;
                    MythicPowers.lootingHit(c, e, c.dmg(45));
                    e.setOnFireFor(8);
                    Fx.p(c.w(), ParticleTypes.END_ROD, mid2, 10, 0.4, 0.2);
                }
            }
            // the spot it hits erupts with golden blasts
            if (t % 6 == 0) {
                MythicPowers.ringWave(c, end.add(0, 0.2, 0), GOLD, 16f, 8, new Quaternionf());
                MythicPowers.flash(c, end, Vfx.Sprite.FLARE, WHITE, 8f, 1, 1, 6);
                MythicPowers.pillar(c, end, LIGHT, 3f, 24f, 1, 2, 6);
                Fx.sound(c.w(), end, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.6f, 1.2f);
                for (LivingEntity e : Targets.enemies(c, end, c.r(7))) {
                    MythicPowers.lootingHit(c, e, c.dmg(35));
                    Targets.knockFrom(e, end, 1.4, 0.8);
                }
            }
            return false;
        });
        return true;
    }

    // ================================================================== 5. RAPTURE (destroys blocks)

    private static boolean rapture(Ctx c) {
        Vec3d aim = Targets.lookPoint(c, c.r(120));
        Vec3d at = Targets.ground(c.w(), aim);
        double radius = Math.min(30, c.r(14));
        double depth = radius * 0.6;
        int warn = 50;
        int carve = 40;
        PowerManager.effectLasts(warn + carve + 40);
        PowerManager.grantBlastImmunity(c.p(), warn + carve + 60);
        c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 300, 0));
        c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, warn + carve + 40, 3));

        // 1) warning: a sigil marks the ground, rings of light stack up into the sky
        Fx.sound(c.w(), at, SoundEvents.BLOCK_BEACON_ACTIVATE, 5f, 0.4f);
        Fx.sound(c.w(), c.pos(), ModSounds.HOLY_CHOIR, 5f, 0.5f);
        Fx.sound(c.w(), at, SoundEvents.BLOCK_END_PORTAL_SPAWN, 3f, 0.7f);
        sigil(c, at.add(0, 0.2, 0), (float) radius, warn + carve + 20);
        for (int i = 0; i < 5; i++) {
            int delay = i * 8;
            float ringSize = (float) radius * (2.2f - i * 0.3f);
            Vec3d ringAt = at.add(0, 20 + i * 14, 0);
            Scheduler.later(c.p(), delay, () -> {
                DisplayEntity r = Vfx.sprite(c.w(), ringAt, Vfx.Sprite.RING, i2c(delay), DisplayEntity.BillboardMode.FIXED, 0.5f, warn + carve + 20 - delay);
                Vfx.next(c.p(), () -> Vfx.scaleTo(r, new Vector3f(ringSize), new Quaternionf(), 12));
                Fx.sound(c.w(), ringAt, SoundEvents.BLOCK_BELL_USE, 3f, 0.5f + delay * 0.02f);
            });
        }
        DisplayEntity guide = MythicPowers.pillar(c, at, WHITE, 0.6f, 200f, warn, 6, 10);
        MythicPowers.flash(c, at.add(0, 90, 0), Vfx.Sprite.FLARE, GOLD, 70f, warn, carve + 10, 20);
        Scheduler.repeat(c.p(), warn, age -> {
            if (age % 5 == 0) Fx.ring(c.w(), Fx.dust(GOLD, 1.4f), at.add(0, 0.3, 0), radius * (1 - age / (double) warn), 60, age * 0.2);
            if (age % 10 == 0) c.p().sendMessage(Text.literal("The heavens open...").withColor(LIGHT), true);
            // monsters nearby are frozen in place as the light finds them
            if (age % 10 == 0) {
                for (LivingEntity e : Targets.enemies(c, at, radius * 1.4)) {
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 6));
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 120, 0));
                }
            }
        });

        // collect every block inside the crater, nearest first, so the light eats outward
        List<BlockPos> blocks = new ArrayList<>();
        BlockPos center = BlockPos.ofFloored(at);
        int ri = (int) Math.ceil(radius);
        int up = (int) Math.ceil(radius * 1.2);
        int down = (int) Math.ceil(depth);
        for (int dx = -ri; dx <= ri; dx++) {
            for (int dz = -ri; dz <= ri; dz++) {
                double h = (dx * dx + dz * dz) / (radius * radius);
                if (h > 1) continue;
                for (int dy = -down; dy <= up; dy++) {
                    double v = dy < 0 ? (dy / depth) : (dy / (radius * 1.2));
                    if (h + v * v > 1) continue;
                    blocks.add(center.add(dx, dy, dz));
                }
            }
        }
        blocks.sort(Comparator.comparingDouble(b -> b.getSquaredDistance(center)));

        // 2) the pillar slams down
        Scheduler.later(c.p(), warn, () -> {
            Vfx.kill(guide);
            float wdt = (float) radius * 2.1f;
            MythicPowers.pillar(c, at.add(0, -depth, 0), GOLD, wdt, 260f, 3, carve, 25);
            MythicPowers.pillar(c, at.add(0, -depth, 0), WHITE, wdt * 0.55f, 260f, 2, carve, 25);
            MythicPowers.flash(c, at.add(0, 4, 0), Vfx.Sprite.FLARE, WHITE, (float) radius * 3f, 2, 6, 25);
            MythicPowers.flash(c, at.add(0, 4, 0), Vfx.Sprite.STAR, GOLD, (float) radius * 4f, 2, 6, 25);
            MythicPowers.ringWave(c, at.add(0, 0.5, 0), GOLD, (float) radius * 6f, 22, new Quaternionf());
            MythicPowers.ringWave(c, at.add(0, 2, 0), WHITE, (float) radius * 4f, 16, new Quaternionf());
            MythicPowers.ringWave(c, at.add(0, 8, 0), LIGHT, (float) radius * 3f, 14, new Quaternionf().rotateX(0.3f));
            Fx.sound(c.w(), at, ModSounds.SUPERNOVA_BLAST, 6f, 0.6f);
            Fx.sound(c.w(), at, ModSounds.EARTH_REND, 6f, 0.5f);
            Fx.sound(c.w(), at, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 6f, 0.5f);
            Fx.sound(c.w(), c.pos(), SoundEvents.ENTITY_GENERIC_EXPLODE, 4f, 0.5f);
            for (int i = 0; i < 6; i++) World2.lightning(c, at.add(Fx.rand(-radius, radius), 0, Fx.rand(-radius, radius)), true);
            for (LivingEntity e : Targets.enemies(c, at, radius * 1.5)) {
                MythicPowers.lootingHit(c, e, c.dmg(e.getMaxHealth() >= 100 ? 600 : 1200));
                if (e.isAlive()) Targets.knockFrom(e, at, 3.5, 1.6);
            }
            // shake the camera of anyone near
            for (net.minecraft.server.network.ServerPlayerEntity pl : c.w().getPlayers()) {
                if (pl.squaredDistanceTo(at) < 120 * 120) {
                    pl.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 60, 0, false, false, false));
                }
            }
        });

        // 3) the light erases the world, ring by ring
        int[] next = {0};
        int[] oresFound = {0};
        int[] nuggets = {0};
        BlockState air = Blocks.AIR.getDefaultState();
        ItemStack fortunePick = fortunePickaxe(c);
        Scheduler.later(c.p(), warn, () -> Scheduler.repeat(c.p(), carve + 1, age -> {
            if (age < 1) return;
            int stopAt = (int) Math.round(blocks.size() * Math.min(1.0, age / (double) carve));
            int debris = 0;
            int ix = 0;
            int streaks = 0;
            List<ItemStack> loot = new ArrayList<>();
            while (next[0] < stopAt) {
                BlockPos bp = blocks.get(next[0]++);
                BlockState st = c.w().getBlockState(bp);
                if (st.isAir()) continue;
                if (World2.protectedBlock(c, bp, st, 1000f) && st.getFluidState().isEmpty()) continue;
                // ores, trees and amethyst are harvested with Fortune VIII and teleported to you
                if (harvest(c, st, bp, fortunePick, loot, nuggets)) {
                    if (isOre(st)) oresFound[0]++;
                    if (streaks++ < 8) {
                        Fx.line(c.w(), Fx.dust(GOLD, 1.1f), Vec3d.ofCenter(bp), c.p().getEntityPos().add(0, 1, 0), 1.2, 1, 0.05);
                        MythicPowers.flash(c, Vec3d.ofCenter(bp), Vfx.Sprite.FLARE, GOLD, 2.5f, 1, 1, 6);
                    }
                }
                if (debris < 6 && Fx.random().nextInt(40) == 0 && st.isOpaque()) {
                    debris++;
                    flyingChunk(c, Vec3d.ofCenter(bp), st, at);
                }
                c.w().setBlockState(bp, air, Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS);
                if ((ix++ & 63) == 0) {
                    Vec3d v = Vec3d.ofCenter(bp);
                    Fx.p(c.w(), ParticleTypes.END_ROD, v, 2, 0.5, 0.08);
                    Fx.p(c.w(), Fx.dust(GOLD, 1.6f), v, 2, 0.5, 0.0);
                }
            }
            if (!loot.isEmpty()) {
                Vec3d feet = c.p().getEntityPos();
                for (ItemStack stack : loot) {
                    ItemEntity item = new ItemEntity(c.w(), feet.x, feet.y + 0.3, feet.z, stack);
                    item.setVelocity(Vec3d.ZERO);
                    item.setPickupDelay(5);
                    c.w().spawnEntity(item);
                }
                Fx.p(c.w(), ParticleTypes.HAPPY_VILLAGER, feet.add(0, 0.3, 0), 6, 0.6, 0.0);
                Fx.sound(c.w(), feet, SoundEvents.ENTITY_ITEM_PICKUP, 0.6f, 1.2f);
            }
            // gold nuggets (from nether gold ore) are melted into full ingots at the end
            if (age == carve && nuggets[0] > 0) {
                ItemStack ingots = new ItemStack(Items.GOLD_INGOT, (nuggets[0] + 8) / 9);
                nuggets[0] = 0;
                while (!ingots.isEmpty()) {
                    ItemStack part = ingots.split(ingots.getMaxCount());
                    Vec3d feet = c.p().getEntityPos();
                    ItemEntity item = new ItemEntity(c.w(), feet.x, feet.y + 0.3, feet.z, part);
                    item.setVelocity(Vec3d.ZERO);
                    item.setPickupDelay(5);
                    c.w().spawnEntity(item);
                }
            }
            if (age == carve && oresFound[0] > 0) {
                c.p().sendMessage(Text.literal("Rapture gathered " + oresFound[0] + " ores (Fortune VIII, smelted)").withColor(GOLD), true);
                Fx.sound(c.w(), c.p().getEntityPos(), SoundEvents.ENTITY_PLAYER_LEVELUP, 1f, 1.4f);
            }
            double rNow = radius * Math.min(1.0, age / (double) carve);
            if (age % 3 == 0) {
                Fx.ring(c.w(), Fx.dust(WHITE, 2.0f), at.add(0, 0.5, 0), rNow, (int) (rNow * 6) + 8, age * 0.1);
                Fx.sound(c.w(), at, SoundEvents.BLOCK_DEEPSLATE_BREAK, 4f, 0.4f);
            }
            for (LivingEntity e : Targets.enemies(c, at, rNow + 2)) MythicPowers.lootingHit(c, e, c.dmg(300));
        }));

        // 4) afterwards: light motes drift up out of the smoking crater
        Scheduler.repeat(c.p(), warn + carve + 120, age -> {
            if (age < warn + carve + 2 || age % 4 != 0) return;
            for (int i = 0; i < 6; i++) {
                Vec3d m = at.add(Fx.rand(-radius, radius) * 0.8, Fx.rand(-depth, 1), Fx.rand(-radius, radius) * 0.8);
                Fx.p(c.w(), ParticleTypes.END_ROD, m, 1, 0.2, 0.03);
                Fx.p(c.w(), ParticleTypes.CAMPFIRE_COSY_SMOKE, m, 1, 0.3, 0.02);
            }
        });
        Scheduler.later(c.p(), warn + carve + 5, () -> {
            MythicPowers.ringWave(c, at.add(0, -depth * 0.5, 0), LIGHT, (float) radius * 2.4f, 20, new Quaternionf());
            Fx.sound(c.w(), at, ModSounds.HOLY_CHOIR, 3f, 1.5f);
        });
        return true;
    }

    /**
     * Rapture's harvest. Returns true when the block gave something to the player.
     * Ores: Fortune VIII, smelted (raw iron -> iron ingot, ancient debris -> netherite scrap, gold nuggets -> ingots), plus XP.
     * Logs: x Fortune VIII multiplier. Leaves: only apples, with Fortune VIII odds, x multiplier.
     * Amethyst clusters: Fortune VIII shards. Amethyst blocks: 4 shards x multiplier.
     */
    /** What the last Rapture harvested, by block id (used by the automated test). */
    public static final java.util.Map<String, Integer> LAST_HARVEST = new java.util.TreeMap<>();

    private static boolean harvest(Ctx c, BlockState st, BlockPos bp, ItemStack pick, List<ItemStack> loot, int[] nuggets) {
        boolean got = harvestInner(c, st, bp, pick, loot, nuggets);
        if (got || st.isIn(BlockTags.LOGS)) LAST_HARVEST.merge(Registries.BLOCK.getId(st.getBlock()).getPath() + (got ? "" : "(nothing)"), 1, Integer::sum);
        return got;
    }

    private static boolean harvestInner(Ctx c, BlockState st, BlockPos bp, ItemStack pick, List<ItemStack> loot, int[] nuggets) {
        if (isOre(st)) {
            for (ItemStack drop : Block.getDroppedStacks(st, c.w(), bp, null, c.p(), pick)) {
                if (drop.isOf(Items.GOLD_NUGGET)) {
                    nuggets[0] += drop.getCount();
                    continue;
                }
                addMerged(loot, smelt(c, drop));
            }
            st.onStacksDropped(c.w(), c.p().getBlockPos(), pick, true);
            return true;
        }
        if (st.isOf(Blocks.AMETHYST_CLUSTER)) {
            for (ItemStack drop : Block.getDroppedStacks(st, c.w(), bp, null, c.p(), pick)) addMerged(loot, drop);
            return true;
        }
        if (st.isOf(Blocks.AMETHYST_BLOCK)) {
            addMerged(loot, new ItemStack(Items.AMETHYST_SHARD, 4 * fortuneRoll()));
            return true;
        }
        if (st.isIn(BlockTags.LOGS)) {
            for (ItemStack drop : Block.getDroppedStacks(st, c.w(), bp, null, c.p(), ItemStack.EMPTY)) {
                drop.setCount(drop.getCount() * fortuneRoll());
                addMerged(loot, drop);
            }
            return true;
        }
        if (st.isIn(BlockTags.LEAVES)) {
            boolean any = false;
            for (ItemStack drop : Block.getDroppedStacks(st, c.w(), bp, null, c.p(), pick)) {
                if (!drop.isOf(Items.APPLE)) continue;
                drop.setCount(drop.getCount() * fortuneRoll());
                addMerged(loot, drop);
                any = true;
            }
            return any;
        }
        return false;
    }

    /** Same odds as Fortune VIII on an ore: 1x to 9x, about 4.6x on average. */
    private static int fortuneRoll() {
        return 1 + Math.max(0, Fx.random().nextInt(10) - 1);
    }

    /** Runs a drop through the furnace recipe if it has one (raw iron, raw gold, raw copper, ancient debris...). */
    private static ItemStack smelt(Ctx c, ItemStack drop) {
        try {
            SingleStackRecipeInput input = new SingleStackRecipeInput(drop.copyWithCount(1));
            var match = c.w().getServer().getRecipeManager().getFirstMatch(RecipeType.SMELTING, input, c.w());
            if (match.isPresent()) {
                ItemStack out = match.get().value().craft(input, c.w().getRegistryManager());
                if (!out.isEmpty()) return out.copyWithCount(Math.min(out.getMaxCount() * 64, out.getCount() * drop.getCount()));
            }
        } catch (Throwable ignored) {
        }
        return drop;
    }

    /** Every ore: vanilla, deepslate, nether, ancient debris and modded ores in the c:ores tag. */
    private static boolean isOre(BlockState st) {
        if (st.isIn(ConventionalBlockTags.ORES)) return true;
        String path = Registries.BLOCK.getId(st.getBlock()).getPath();
        return path.endsWith("_ore") || path.equals("ancient_debris");
    }

    /** An invisible netherite pickaxe with Fortune VIII, used to roll the ore drops. */
    private static ItemStack fortunePickaxe(Ctx c) {
        ItemStack pick = new ItemStack(Items.NETHERITE_PICKAXE);
        try {
            RegistryEntry<Enchantment> fortune = c.w().getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);
            pick.addEnchantment(fortune, 8);
        } catch (Throwable ignored) {
        }
        return pick;
    }

    /** Stacks the same items together so a big crater doesn't spawn thousands of item entities. */
    private static void addMerged(List<ItemStack> into, ItemStack drop) {
        if (drop.isEmpty()) return;
        for (ItemStack s : into) {
            if (ItemStack.areItemsAndComponentsEqual(s, drop) && s.getCount() < s.getMaxCount()) {
                int move = Math.min(drop.getCount(), s.getMaxCount() - s.getCount());
                s.increment(move);
                drop.decrement(move);
                if (drop.isEmpty()) return;
            }
        }
        while (!drop.isEmpty()) into.add(drop.split(drop.getMaxCount()));
    }

    /** Mastery wing styles: brighter at Master (30), white-gold at Grandmaster (40), celestial at Transcendent (50). */
    private static int wingColor(Ctx c, int base) {
        int m = c.mastery();
        if (m >= 50) return 0xB8F0FF;
        if (m >= 40) return 0xFFFFFF;
        if (m >= 30) return 0xFFF8E0;
        return base;
    }

    private static int i2c(int delay) {
        return delay % 16 == 0 ? GOLD : delay % 8 == 0 ? WHITE : LIGHT;
    }

    /** A chunk of the world, ripped out and thrown up into the light, spinning, then dissolving. */
    private static void flyingChunk(Ctx c, Vec3d from, BlockState state, Vec3d center) {
        float size = (float) Fx.rand(0.6, 1.0);
        DisplayEntity chunk = Vfx.block(c.w(), from, state, size, 60);
        if (chunk == null) return;
        Vec3d out = from.subtract(center).multiply(1, 0, 1);
        out = out.lengthSquared() < 0.01 ? new Vec3d(0, 0, 0) : out.normalize();
        Vec3d[] vel = {out.multiply(Fx.rand(0.1, 0.4)).add(0, Fx.rand(0.8, 1.5), 0)};
        Vec3d[] pos = {from};
        float sx = (float) Fx.rand(-0.4, 0.4), sz = (float) Fx.rand(-0.4, 0.4);
        Scheduler.repeat(c.p(), 56, age -> {
            if (chunk.isRemoved()) return;
            vel[0] = vel[0].multiply(0.97).add(0, 0.01, 0);
            pos[0] = pos[0].add(vel[0]);
            Vfx.moveTo(chunk, pos[0]);
            if (age % 2 == 0) {
                Quaternionf rot = new Quaternionf().rotateXYZ(sx * age, sx * age * 0.6f, sz * age);
                Vfx.blockTo(chunk, size * (age > 36 ? Math.max(0.01f, (56 - age) / 20f) : 1f), rot, 2);
            }
            if (age % 6 == 0) Fx.p(c.w(), ParticleTypes.END_ROD, pos[0], 1, 0.1, 0.02);
        });
    }

    // ================================================================== shared visuals

    /** A spinning holy sigil (three rings and a glow) lying on the ground. */
    private static void sigil(Ctx c, Vec3d at, float radius, int life) {
        DisplayEntity a = Vfx.sprite(c.w(), at, Vfx.Sprite.RING, GOLD, DisplayEntity.BillboardMode.FIXED, 0.5f, life + 8);
        DisplayEntity b = Vfx.sprite(c.w(), at.add(0, 0.05, 0), Vfx.Sprite.RING, WHITE, DisplayEntity.BillboardMode.FIXED, 0.5f, life + 8);
        DisplayEntity d = Vfx.sprite(c.w(), at.add(0, 0.1, 0), Vfx.Sprite.RING, LIGHT, DisplayEntity.BillboardMode.FIXED, 0.5f, life + 8);
        DisplayEntity fissure = Vfx.sprite(c.w(), at.add(0, 0.12, 0), Vfx.Sprite.STAR, GOLD, DisplayEntity.BillboardMode.FIXED, 0.5f, life + 8);
        Scheduler.repeat(c.p(), life + 6, age -> {
            if (age % 2 != 0) return;
            float grow = Math.min(1f, age / 12f);
            float fade = age > life ? 0.01f : 1f;
            float s = radius * 2f * grow * fade;
            Vfx.scaleTo(a, new Vector3f(s), new Quaternionf().rotateY(age * 0.03f), 2);
            Vfx.scaleTo(b, new Vector3f(s * 0.72f), new Quaternionf().rotateY(-age * 0.05f), 2);
            Vfx.scaleTo(d, new Vector3f(s * 0.45f), new Quaternionf().rotateY(age * 0.08f), 2);
            Vfx.scaleTo(fissure, new Vector3f(s * 0.6f), new Quaternionf().rotateX((float) (-Math.PI / 2)).rotateZ(age * 0.04f), 2);
        });
    }

    /** Effects that move with the player every tick need smooth (1 tick) movement. */
    private static void follow(DisplayEntity d) {
        if (d != null) ((DisplayEntityInvoker) d).pa$setTeleportDuration(1);
    }

    /** Angel wings on the player's back: 1, 2 or 3 pairs, flapping faster while flying. */
    private static final class Wings {
        private final Ctx c;
        private final DisplayEntity[] parts;
        private final int pairs;
        private final float span;

        Wings(Ctx c, int pairs, int color, float span, int life) {
            this.c = c;
            this.pairs = pairs;
            this.span = span;
            parts = new DisplayEntity[pairs * 2];
            for (int i = 0; i < parts.length; i++) {
                parts[i] = Vfx.sprite(c.w(), c.pos(), Vfx.Sprite.WING, color, DisplayEntity.BillboardMode.FIXED, 0.01f, life);
                follow(parts[i]);
            }
        }

        Vec3d shoulders() {
            Vec3d p = c.p().getEntityPos();
            double yaw = Math.toRadians(c.p().getBodyYaw());
            Vec3d fwd = new Vec3d(-Math.sin(yaw), 0, Math.cos(yaw));
            return p.add(0, c.p().getHeight() * 0.72, 0).subtract(fwd.multiply(0.55));
        }

        void update(int age) {
            Vec3d sh = shoulders();
            double yaw = Math.toRadians(c.p().getBodyYaw());
            for (int k = 0; k < pairs; k++) {
                // pair 0: big main wings, pair 1: smaller upper wings, pair 2: lower wings
                float offset = k == 0 ? 0f : k == 1 ? 0.55f : -0.6f;
                float sizeK = k == 0 ? span : span * 0.72f;
                Vec3d at = sh.add(0, k == 1 ? 0.25 : k == 2 ? -0.35 : 0, 0);
                Vfx.moveTo(parts[k * 2], at);
                Vfx.moveTo(parts[k * 2 + 1], at);
                if (age % 2 != 0) continue;
                boolean flying = !c.p().isOnGround();
                float flap = (float) (Math.sin(age * (flying ? 0.32 : 0.12) + k * 0.6) * (flying ? 0.42 : 0.12) + 0.15) + offset;
                float spread = 28 + k * 10;
                Quaternionf right = new Quaternionf().rotateY((float) (Math.PI - yaw)).rotateY((float) Math.toRadians(-spread)).rotateZ(flap);
                Quaternionf left = new Quaternionf().rotateY((float) -yaw).rotateY((float) Math.toRadians(spread)).rotateZ(flap);
                Vfx.scaleTo(parts[k * 2], new Vector3f(sizeK), right, 2);
                Vfx.scaleTo(parts[k * 2 + 1], new Vector3f(sizeK), left, 2);
            }
        }

        void kill() {
            for (DisplayEntity d : parts) {
                if (d != null) Fx.p(c.w(), ParticleTypes.END_ROD, d.getEntityPos(), 20, 0.8, 0.1);
                Vfx.kill(d);
            }
        }
    }
}
