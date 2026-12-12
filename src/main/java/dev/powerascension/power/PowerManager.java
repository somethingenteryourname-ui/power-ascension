package dev.powerascension.power;

import dev.powerascension.PowerAscension;
import dev.powerascension.net.SyncS2C;
import dev.powerascension.util.Fx;
import dev.powerascension.util.Scheduler;
import dev.powerascension.util.Targets;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Server side brain: cooldowns, learning, upgrading, timed buffs, syncing to the HUD. */
public final class PowerManager {

    private static final Map<UUID, Map<String, Long>> COOLDOWNS = new HashMap<>();
    private static final Map<UUID, Long> FLIGHT_UNTIL = new HashMap<>();
    private static final Map<UUID, Long> REBIRTH_UNTIL = new HashMap<>();
    private static final Map<UUID, Long> TITAN_UNTIL = new HashMap<>();
    private static final Map<UUID, BlinkMark> BLINK = new HashMap<>();
    private static final Set<UUID> NO_COOLDOWN = new HashSet<>();
    private static final Map<UUID, Long> BLAST_IMMUNE = new HashMap<>();

    public static final Identifier TITAN_SCALE = PowerAscension.id("titan_scale");
    public static final Identifier TITAN_HEALTH = PowerAscension.id("titan_health");
    public static final Identifier TITAN_DAMAGE = PowerAscension.id("titan_damage");
    public static final Identifier TITAN_REACH = PowerAscension.id("titan_reach");
    public static final Identifier TITAN_REACH_E = PowerAscension.id("titan_reach_entity");
    public static final Identifier TITAN_STEP = PowerAscension.id("titan_step");

    private static long now;
    /** Set by an ability while it runs: how long its effect lasts, so the cooldown can't end first. */
    private static int pendingEffectTicks;
    /** Gap after an effect ends before you can use it again. */
    public static final int EFFECT_GAP_TICKS = 100;

    public record BlinkMark(RegistryKey<World> world, Vec3d pos, long time) {
    }

    public record Snapshot(RegistryKey<World> world, Vec3d pos, float health, float yaw, float pitch) {
    }

    private static final Map<UUID, java.util.ArrayDeque<Snapshot>> HISTORY = new HashMap<>();

    /** Where the player was about 5 seconds ago (or null). */
    public static Snapshot rewindPoint(ServerPlayerEntity p) {
        java.util.ArrayDeque<Snapshot> h = HISTORY.get(p.getUuid());
        return h == null || h.isEmpty() ? null : h.peekFirst();
    }

    public static void clearHistory(ServerPlayerEntity p) {
        HISTORY.remove(p.getUuid());
    }

    private PowerManager() {
    }

    public static long now() {
        return now;
    }

    private static Map<String, Long> cd(ServerPlayerEntity p) {
        return COOLDOWNS.computeIfAbsent(p.getUuid(), u -> new HashMap<>());
    }

    // ------------------------------------------------------------------ using abilities

    public static void use(ServerPlayerEntity p, int slot) {
        use(p, slot, 0);
    }

    /** Full cooldown for an ability, with level, Mastery, skill tree and settings. */
    public static int cooldownFor(Power power, int slot, int level, int mastery, int[] skills) {
        double cd = power.cooldown(slot, level, mastery) * Skills.cooldownMul(skills) * dev.powerascension.Config.get().cooldownMultiplier;
        return Math.max(10, (int) Math.round(cd));
    }

    public static void use(ServerPlayerEntity p, int slot, int chargeTicks) {
        if (p.isSpectator() || !p.isAlive() || slot < 0 || slot >= Power.SLOTS) return;
        PowerData d = PowerData.get(p);
        Power power = Powers.get(d.selected());
        if (power == null || !d.has(power.id)) {
            p.sendMessage(Text.literal("You have no power selected. Press K to open your powers.").formatted(Formatting.GRAY), true);
            return;
        }
        int level = Math.max(1, Math.min(Powers.MAX_LEVEL, d.level(power.id)));
        if (!power.has(slot)) return;
        String abilityName = power.names[slot];
        if (!Power.unlocked(slot, level)) {
            p.sendMessage(Text.literal(abilityName + " unlocks when " + power.name + " reaches level "
                    + Power.UNLOCK_LEVEL[slot] + " (use Amplifiers).").formatted(Formatting.YELLOW), true);
            return;
        }
        String key = power.id + "#" + slot;
        long ready = cd(p).getOrDefault(key, 0L);
        if (ready > now && !NO_COOLDOWN.contains(p.getUuid())) {
            double secs = (ready - now) / 20.0;
            p.sendMessage(Text.literal(abilityName + " is recharging: " + String.format("%.1fs", secs)).formatted(Formatting.RED), true);
            return;
        }
        int mastery = d.masteryLevel(power.id);
        int[] skills = d.skillPoints(power.id);
        double charge = chargeTicks >= 8 ? Math.min(1.0, chargeTicks / 40.0) : 0.0;
        boolean empowered = PowerTraits.of(power).affinity().active(p);
        boolean critical = Skills.perk(skills, Skills.MIGHT, 0) && Fx.random().nextFloat() < 0.15f;
        double dmgMul = Skills.damageMul(skills) * (empowered ? 1.3 : 1.0) * (1.0 + 0.75 * charge) * (critical ? 2.0 : 1.0);
        double rangeMul = Skills.rangeMul(skills) * (empowered ? 1.15 : 1.0) * (1.0 + 0.35 * charge);
        Ctx.Perks perks = new Ctx.Perks(charge, dmgMul, rangeMul, Skills.durationMul(skills), critical, Skills.perk(skills, Skills.MIGHT, 1));
        Ctx c = new Ctx(p, (ServerWorld) p.getEntityWorld(), level, power, mastery, perks);
        boolean used;
        pendingEffectTicks = 0;
        try {
            used = power.abilities[slot].use(c);
        } catch (Throwable t) {
            PowerAscension.LOG.error("Ability {} of {} crashed", abilityName, power.id, t);
            used = false;
        }
        if (used) {
            int cooldown = (int) Math.round(cooldownFor(power, slot, level, mastery, skills) * (1.0 + 0.25 * charge));
            boolean secondWind = Skills.perk(skills, Skills.FOCUS, 0) && Fx.random().nextFloat() < 0.12f;
            if (secondWind) cooldown = 20;
            if (pendingEffectTicks > 0) cooldown = Math.max(cooldown, pendingEffectTicks + EFFECT_GAP_TICKS);
            pendingEffectTicks = 0;
            cd(p).put(key, NO_COOLDOWN.contains(p.getUuid()) ? now : now + cooldown);
            if (Skills.perk(skills, Skills.FOCUS, 1)) {
                for (int s = 0; s < Power.SLOTS; s++) {
                    if (s == slot) continue;
                    String k = power.id + "#" + s;
                    Long r = cd(p).get(k);
                    if (r != null && r > now) cd(p).put(k, Math.max(now, r - 40));
                }
            }
            // what happened, above the hotbar
            net.minecraft.text.MutableText msg = Text.literal("\u2726 " + abilityName + " \u2726").withColor(power.color);
            if (charge > 0) msg.append(Text.literal("  Charged " + Math.round(charge * 100) + "%").withColor(0xFFD54F));
            if (critical) msg.append(Text.literal("  CRITICAL!").withColor(0xFF5555).formatted(Formatting.BOLD));
            if (empowered) msg.append(Text.literal("  Empowered").withColor(0x55FFFF));
            if (secondWind) msg.append(Text.literal("  Second Wind!").withColor(0x7CFF7C));
            p.sendMessage(msg, true);
            if (charge >= 0.5) chargeRelease(c, charge);
            WorldReactions.around(c, c.pos(), 4);
            ModAdvancements.grant(p, "first_power");
            if (slot == 3) ModAdvancements.grant(p, "ultimate");
            if (charge >= 1.0) ModAdvancements.grant(p, "full_charge");
            if (critical) ModAdvancements.grant(p, "critical");
            // Mastery XP: about 1 XP per second of the ability's base cooldown
            addMastery(p, power, Math.max(5, power.cooldowns[slot] / 20));
            sync(p);
        }
    }

    /** A burst of the power's color when a charged ability is let go. */
    private static void chargeRelease(Ctx c, double charge) {
        ServerWorld w = c.w();
        Vec3d at = c.chest();
        Fx.ringOut(w, Fx.dust(c.power().color, 1.6f), c.pos().add(0, 0.2, 0), 0.5, (int) (24 + 40 * charge), 0.35 + 0.4 * charge);
        Fx.sphereVel(w, ParticleTypes.END_ROD, at, 0.4, (int) (20 + 40 * charge), 0.3 * charge);
        Fx.sound(w, at, SoundEvents.ENTITY_ILLUSIONER_CAST_SPELL, 1.2f, 0.6f + (float) charge * 0.4f);
        if (charge >= 1.0) dev.powerascension.net.Net.shake(w, at, 1.2f, 16);
    }

    /** Skill tree: spend (+1) or refund (-1) a point, or reset all (branch -1). */
    public static void spendSkill(ServerPlayerEntity p, String powerId, int branch, int delta) {
        PowerData d = PowerData.get(p);
        if (!d.has(powerId)) return;
        int[] pts = d.skillPoints(powerId);
        if (branch < 0) {
            pts = new int[3];
        } else {
            if (branch > 2) return;
            if (delta > 0) {
                if (Skills.available(d, powerId) <= 0 || pts[branch] >= Skills.BRANCH_MAX) return;
                pts[branch]++;
                if (pts[branch] == Skills.PERK_AT[0] || pts[branch] == Skills.PERK_AT[1]) {
                    ServerWorld w = (ServerWorld) p.getEntityWorld();
                    Fx.sound(w, p.getEntityPos(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.6f, 1.4f);
                    ModAdvancements.grant(p, "skill_perk");
                }
            } else {
                if (pts[branch] <= 0) return;
                pts[branch]--;
            }
        }
        PowerData.set(p, d.withSkills(powerId, pts));
        sync(p);
    }

    // ------------------------------------------------------------------ mastery

    /** Adds Mastery XP to a power and celebrates level ups. */
    public static void addMastery(ServerPlayerEntity p, Power power, int xp) {
        if (power == null || xp <= 0) return;
        PowerData d = PowerData.get(p);
        if (!d.has(power.id)) return;
        int before = d.masteryLevel(power.id);
        PowerData next = d.withMasteryXp(power.id, d.masteryXp(power.id) + xp);
        PowerData.set(p, next);
        int after = next.masteryLevel(power.id);
        if (after > before) {
            if (after >= 30) ModAdvancements.grant(p, "mastery_master");
            if (after >= Mastery.MAX) ModAdvancements.grant(p, "mastery_max");
            ServerWorld w = (ServerWorld) p.getEntityWorld();
            Vec3d at = p.getEntityPos();
            int col = Mastery.titleColor(after);
            Scheduler.repeat(p, 24, age -> {
                Vec3d pos = p.getEntityPos();
                Fx.ring(w, Fx.dust(col, 1.4f), pos.add(0, age * 0.1, 0), 1.0, 24, age * 0.4);
                Fx.ring(w, Fx.dust(power.color, 1.2f), pos.add(0, 2.4 - age * 0.1, 0), 0.8, 18, -age * 0.4);
            });
            Fx.p(w, ParticleTypes.TOTEM_OF_UNDYING, at.add(0, 1, 0), 50, 0.4, 0.5);
            Fx.sound(w, at, SoundEvents.ENTITY_PLAYER_LEVELUP, 1f, 1.5f);
            boolean milestone = !Mastery.title(after).equals(Mastery.title(before)) || after == Mastery.MAX;
            // only new titles go to chat; normal level ups show above the hotbar so chat isn't flooded
            p.sendMessage(Text.literal("\u2605 ").withColor(col)
                    .append(Text.literal(power.name).withColor(power.color))
                    .append(Text.literal(" Mastery " + after + (milestone ? " - " + Mastery.title(after) + "!" : "")).withColor(col))
                    .append(Text.literal("  +" + Math.round((Mastery.damageMultiplier(after) - 1) * 100) + "% damage").formatted(Formatting.GRAY)), !milestone);
        }
    }

    /** Called when a power's hit kills something. */
    public static void onPowerKill(Ctx c, net.minecraft.entity.LivingEntity victim) {
        int xp = victim.getMaxHealth() >= 100 ? 60 : 10;
        addMastery(c.p(), c.power(), xp);
    }

    /** Abilities with a lasting effect call this so their cooldown only ends after the effect is over. */
    public static void effectLasts(int ticks) {
        pendingEffectTicks = Math.max(pendingEffectTicks, ticks);
    }

    public static void select(ServerPlayerEntity p, String id) {
        PowerData d = PowerData.get(p);
        if (!d.has(id)) return;
        PowerData.set(p, d.withSelected(id));
        Power power = Powers.get(id);
        if (power != null) {
            p.sendMessage(Text.literal("Selected: ").formatted(Formatting.GRAY)
                    .append(Text.literal(power.name).withColor(power.color)), true);
        }
        sync(p);
    }

    public static void chooseStarter(ServerPlayerEntity p, String id) {
        PowerData d = PowerData.get(p);
        Power power = Powers.get(id);
        if (d.starterChosen() || power == null || power.tier != Tier.STARTER) return;
        PowerData.set(p, d.withLevel(id, Math.max(1, d.level(id))).withSelected(id).withStarterChosen());
        celebrate(p, power, "Your power awakens: ");
        ModAdvancements.grant(p, "root");
        sync(p);
    }

    /** Absorb a power crystal. Returns true if the crystal should be used up. */
    public static boolean learn(ServerPlayerEntity p, String id) {
        PowerData d = PowerData.get(p);
        Power power = Powers.get(id);
        if (power == null) return false;
        if (d.has(id)) {
            p.sendMessage(Text.literal("You already have " + power.name + ". Use an Amplifier to make it stronger.").formatted(Formatting.YELLOW), true);
            return false;
        }
        PowerData next = d.withLevel(id, 1).withSelected(id);
        if (power.tier == Tier.STARTER) next = next.withStarterChosen();
        PowerData.set(p, next);
        if (power.tier == Tier.LEGENDARY) ModAdvancements.grant(p, "legendary");
        if (power.tier == Tier.MYTHIC) ModAdvancements.grant(p, "mythic");
        if (next.levels().size() >= 10) ModAdvancements.grant(p, "collector");
        celebrate(p, power, "New power absorbed: ");
        sync(p);
        return true;
    }

    /** Why an amplifier of this tier can't be used right now, or null if it can. */
    public static String upgradeProblem(ServerPlayerEntity p, int tier) {
        PowerData d = PowerData.get(p);
        Power power = Powers.get(d.selected());
        if (power == null || !d.has(power.id)) return "Select a power first (press K).";
        int level = d.level(power.id);
        if (level >= Powers.MAX_LEVEL) return power.name + " is already at max level!";
        if (level != tier) return power.name + " is level " + level + ". You need an Amplifier " + roman(level) + ".";
        return null;
    }

    /** Why this crystal can't be absorbed, or null if it can. */
    public static String learnProblem(ServerPlayerEntity p, String id) {
        Power power = Powers.get(id);
        if (power == null) return "Unknown power.";
        if (PowerData.get(p).has(id)) return "You already have " + power.name + ".";
        return null;
    }

    /** Use an amplifier of {@code tier} (1-4) on the selected power. Returns true if consumed. */
    public static boolean upgrade(ServerPlayerEntity p, int tier) {
        PowerData d = PowerData.get(p);
        Power power = Powers.get(d.selected());
        if (power == null || !d.has(power.id)) {
            p.sendMessage(Text.literal("Select a power first (press K).").formatted(Formatting.YELLOW), true);
            return false;
        }
        int level = d.level(power.id);
        if (level >= Powers.MAX_LEVEL) {
            p.sendMessage(Text.literal(power.name + " is already at max level!").formatted(Formatting.GOLD), true);
            return false;
        }
        if (level != tier) {
            p.sendMessage(Text.literal(power.name + " is level " + level + ". You need an Amplifier " + roman(level)
                    + " to reach level " + (level + 1) + ".").formatted(Formatting.YELLOW), true);
            return false;
        }
        PowerData.set(p, d.withLevel(power.id, level + 1));
        if (level + 1 >= Powers.MAX_LEVEL) ModAdvancements.grant(p, "max_level");
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        Vec3d pos = p.getEntityPos();
        Scheduler.repeat(p, 30, age -> {
            Fx.spiral(w, Fx.dust(power.color, 1.4f), p.getEntityPos(), 1.2, 2.4, 2, 40, age * 0.35);
            Fx.spiral(w, ParticleTypes.END_ROD, p.getEntityPos(), 0.9, 2.4, 2, 12, age * 0.35 + Math.PI);
        });
        Fx.p(w, ParticleTypes.TOTEM_OF_UNDYING, pos.add(0, 1, 0), 80, 0.6, 0.5);
        Fx.sound(w, pos, SoundEvents.BLOCK_BEACON_POWER_SELECT, 1.2f, 1.4f);
        Fx.sound(w, pos, SoundEvents.ENTITY_PLAYER_LEVELUP, 1f, 0.8f);
        p.sendMessage(Text.literal(power.name + " upgraded to level " + (level + 1) + "!").withColor(power.color), false);
        sync(p);
        return true;
    }

    private static void celebrate(ServerPlayerEntity p, Power power, String prefix) {
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        Vec3d pos = p.getEntityPos();
        Scheduler.repeat(p, 40, age -> {
            Vec3d at = p.getEntityPos();
            double r = 2.5 - age * 0.05;
            Fx.spiral(w, Fx.dust(power.color, 1.6f), at, r, 2.6, 3, 48, age * 0.3);
            Fx.spiral(w, Fx.dust(0xFFFFFF, 0.9f), at, r * 0.7, 2.6, 3, 24, age * 0.3 + Math.PI);
            if (age == 39) {
                Fx.sphereVel(w, Fx.dust(power.color, 2.0f), at.add(0, 1, 0), 0.5, 120, 0.6);
                Fx.p(w, ParticleTypes.TOTEM_OF_UNDYING, at.add(0, 1, 0), 120, 0.5, 0.7);
            }
        });
        Fx.sound(w, pos, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.5f, 1.2f);
        Scheduler.later(p, 40, () -> Fx.sound(w, p.getEntityPos(), SoundEvents.ITEM_TOTEM_USE, 0.8f, 1.3f));
        p.sendMessage(Text.literal(prefix).formatted(Formatting.GRAY)
                .append(Text.literal(power.name).withColor(power.color).formatted(Formatting.BOLD))
                .append(Text.literal(" [" + power.tier.label + "]").withColor(power.tier.color)), false);
        p.sendMessage(Text.literal("  R: " + power.names[0] + "  |  G: " + power.names[1]
                + "  |  V: switch power  |  K: power menu").formatted(Formatting.DARK_GRAY), false);
        p.sendMessage(Text.literal("  Level 2 unlocks " + power.names[2] + " (Z), level 4 unlocks " + power.names[3]
                + " (H). Use it a lot to raise its Mastery!").formatted(Formatting.DARK_GRAY), false);
    }

    public static String roman(int n) {
        return switch (n) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            default -> "V";
        };
    }

    // ------------------------------------------------------------------ syncing

    /** Sends selection, levels, cooldowns and Mastery to the client HUD. */
    public static void sync(ServerPlayerEntity p) {
        PowerData d = PowerData.get(p);
        StringBuilder sb = new StringBuilder();
        sb.append(d.selected()).append('|').append(d.starterChosen() ? '1' : '0').append('|');
        Map<String, Long> cds = cd(p);
        boolean first = true;
        for (Power power : Powers.all()) {
            if (!d.has(power.id)) continue;
            int lvl = d.level(power.id);
            int mastery = d.masteryLevel(power.id);
            if (!first) sb.append(';');
            first = false;
            sb.append(power.id).append(':').append(lvl).append(':').append(d.masteryXp(power.id));
            int[] skills = d.skillPoints(power.id);
            for (int slot = 0; slot < Power.SLOTS; slot++) {
                long rem = Math.max(0, cds.getOrDefault(power.id + "#" + slot, 0L) - now);
                sb.append(':').append(rem).append(':').append(cooldownFor(power, slot, lvl, mastery, skills));
            }
            sb.append(':').append(skills[0]).append(':').append(skills[1]).append(':').append(skills[2]);
        }
        if (ServerPlayNetworking.canSend(p, SyncS2C.ID)) {
            ServerPlayNetworking.send(p, new SyncS2C(sb.toString()));
        }
    }

    // ------------------------------------------------------------------ timed effects

    public static void startFlight(ServerPlayerEntity p, int ticks) {
        FLIGHT_UNTIL.put(p.getUuid(), now + ticks);
        if (!p.getAbilities().allowFlying) {
            p.getAbilities().allowFlying = true;
            p.sendAbilitiesUpdate();
        }
    }

    public static boolean isFlying(ServerPlayerEntity p) {
        return FLIGHT_UNTIL.containsKey(p.getUuid());
    }

    private static void endFlight(ServerPlayerEntity p) {
        FLIGHT_UNTIL.remove(p.getUuid());
        if (!p.isCreative() && !p.isSpectator()) {
            p.getAbilities().allowFlying = false;
            p.getAbilities().flying = false;
            p.sendAbilitiesUpdate();
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 160, 0));
        }
    }

    public static void startRebirth(ServerPlayerEntity p, int ticks) {
        REBIRTH_UNTIL.put(p.getUuid(), now + ticks);
    }

    public static boolean hasRebirth(ServerPlayerEntity p) {
        Long until = REBIRTH_UNTIL.get(p.getUuid());
        return until != null && until > now;
    }

    /** Called when the player would die. Returns true if Phoenix Rebirth saved them. */
    public static boolean tryRebirth(ServerPlayerEntity p) {
        if (!hasRebirth(p)) return false;
        REBIRTH_UNTIL.remove(p.getUuid());
        p.setHealth(p.getMaxHealth());
        p.clearStatusEffects();
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 600, 0));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 300, 2));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 100, 3));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 1200, 3));
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        Vec3d c = p.getEntityPos();
        Power phoenix = Powers.get("phoenix");
        int lvl = Math.max(1, PowerData.get(p).level("phoenix"));
        Ctx ctx = new Ctx(p, w, lvl, phoenix, PowerData.get(p).masteryLevel("phoenix"));
        for (LivingEntity e : Targets.enemies(ctx, c, ctx.r(9))) {
            Targets.hit(ctx, e, ctx.dmg(20));
            e.setOnFireFor(10);
            Targets.knockFrom(e, c, 2.0, 0.8);
        }
        Scheduler.repeat(p, 40, age -> {
            Vec3d at = p.getEntityPos();
            Fx.wings(w, ParticleTypes.FLAME, p, 2.6, Math.sin(age * 0.4) * 0.6);
            Fx.wings(w, Fx.dust(0xFFB000, 1.5f), p, 2.4, Math.sin(age * 0.4) * 0.6);
            if (age < 12) Fx.ringOut(w, ParticleTypes.FLAME, at.add(0, 0.2, 0), 0.5 + age * 0.8, 60, 0.4);
        });
        Fx.sphereVel(w, ParticleTypes.FLAME, c.add(0, 1, 0), 0.5, 200, 0.8);
        Fx.p(w, ParticleTypes.TOTEM_OF_UNDYING, c.add(0, 1, 0), 200, 0.5, 1.0);
        Fx.sound(w, c, SoundEvents.ITEM_TOTEM_USE, 1.5f, 0.8f);
        Fx.sound(w, c, SoundEvents.ENTITY_BLAZE_SHOOT, 2f, 0.5f);
        p.sendMessage(Text.literal("🔥 REBIRTH! The Phoenix rises again! 🔥").withColor(0xFF8A00).formatted(Formatting.BOLD), false);
        return true;
    }

    public static void startTitan(ServerPlayerEntity p, int ticks, double scaleBonus) {
        TITAN_UNTIL.put(p.getUuid(), now + ticks);
        addMod(p, EntityAttributes.SCALE, TITAN_SCALE, scaleBonus, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addMod(p, EntityAttributes.MAX_HEALTH, TITAN_HEALTH, 20, EntityAttributeModifier.Operation.ADD_VALUE);
        addMod(p, EntityAttributes.ATTACK_DAMAGE, TITAN_DAMAGE, 6, EntityAttributeModifier.Operation.ADD_VALUE);
        addMod(p, EntityAttributes.BLOCK_INTERACTION_RANGE, TITAN_REACH, 3, EntityAttributeModifier.Operation.ADD_VALUE);
        addMod(p, EntityAttributes.ENTITY_INTERACTION_RANGE, TITAN_REACH_E, 3, EntityAttributeModifier.Operation.ADD_VALUE);
        addMod(p, EntityAttributes.STEP_HEIGHT, TITAN_STEP, 1.0, EntityAttributeModifier.Operation.ADD_VALUE);
        p.setHealth(p.getMaxHealth());
    }

    public static boolean isTitan(ServerPlayerEntity p) {
        return TITAN_UNTIL.containsKey(p.getUuid());
    }

    private static void endTitan(ServerPlayerEntity p) {
        TITAN_UNTIL.remove(p.getUuid());
        removeMod(p, EntityAttributes.SCALE, TITAN_SCALE);
        removeMod(p, EntityAttributes.MAX_HEALTH, TITAN_HEALTH);
        removeMod(p, EntityAttributes.ATTACK_DAMAGE, TITAN_DAMAGE);
        removeMod(p, EntityAttributes.BLOCK_INTERACTION_RANGE, TITAN_REACH);
        removeMod(p, EntityAttributes.ENTITY_INTERACTION_RANGE, TITAN_REACH_E);
        removeMod(p, EntityAttributes.STEP_HEIGHT, TITAN_STEP);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        Fx.p(w, ParticleTypes.POOF, p.getEntityPos().add(0, 1, 0), 60, 0.8, 0.1);
        Fx.sound(w, p.getEntityPos(), SoundEvents.BLOCK_BEACON_DEACTIVATE, 1f, 0.8f);
    }

    private static void addMod(ServerPlayerEntity p, RegistryEntry<net.minecraft.entity.attribute.EntityAttribute> attr,
                               Identifier id, double value, EntityAttributeModifier.Operation op) {
        EntityAttributeInstance inst = p.getAttributeInstance(attr);
        if (inst == null) return;
        inst.removeModifier(id);
        inst.addTemporaryModifier(new EntityAttributeModifier(id, value, op));
    }

    private static void removeMod(ServerPlayerEntity p, RegistryEntry<net.minecraft.entity.attribute.EntityAttribute> attr, Identifier id) {
        EntityAttributeInstance inst = p.getAttributeInstance(attr);
        if (inst != null) inst.removeModifier(id);
    }

    /** Your own mythic explosions, fire and lightning can't hurt you for this long. */
    public static void grantBlastImmunity(ServerPlayerEntity p, int ticks) {
        long until = now + ticks;
        BLAST_IMMUNE.merge(p.getUuid(), until, Math::max);
    }

    public static boolean isBlastImmune(ServerPlayerEntity p) {
        Long until = BLAST_IMMUNE.get(p.getUuid());
        return until != null && until > now;
    }

    public static void saveBlink(ServerPlayerEntity p) {
        BLINK.put(p.getUuid(), new BlinkMark(p.getEntityWorld().getRegistryKey(), p.getEntityPos(), now));
    }

    public static BlinkMark blinkMark(ServerPlayerEntity p) {
        return BLINK.get(p.getUuid());
    }

    public static void clearBlink(ServerPlayerEntity p) {
        BLINK.remove(p.getUuid());
    }

    public static boolean toggleNoCooldown(ServerPlayerEntity p) {
        if (!NO_COOLDOWN.remove(p.getUuid())) {
            NO_COOLDOWN.add(p.getUuid());
            cd(p).clear();
            sync(p);
            return true;
        }
        return false;
    }

    public static void resetCooldowns(ServerPlayerEntity p) {
        cd(p).clear();
    }

    // ------------------------------------------------------------------ lifecycle

    public static void tick(MinecraftServer server) {
        now = server.getTicks();
        Passives.tick(server, now);

        // "the more you have it": the selected power slowly gains Mastery, and Chronos records history for Rewind
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (now % 1200 == 0) {
                PowerData d = PowerData.get(p);
                Power sel = Powers.get(d.selected());
                if (sel != null && d.has(sel.id)) {
                    addMastery(p, sel, 3);
                    sync(p);
                }
            }
            if (now % 5 == 0 && PowerData.get(p).has("chronos")) {
                java.util.ArrayDeque<Snapshot> h = HISTORY.computeIfAbsent(p.getUuid(), u -> new java.util.ArrayDeque<>());
                h.addLast(new Snapshot(p.getEntityWorld().getRegistryKey(), p.getEntityPos(), p.getHealth(), p.getYaw(), p.getPitch()));
                while (h.size() > 21) h.removeFirst();
            }
        }

        List<UUID> flightDone = new ArrayList<>();
        for (Map.Entry<UUID, Long> e : FLIGHT_UNTIL.entrySet()) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(e.getKey());
            if (p == null || e.getValue() <= now) {
                flightDone.add(e.getKey());
                continue;
            }
            if (!p.getAbilities().allowFlying) {
                p.getAbilities().allowFlying = true;
                p.sendAbilitiesUpdate();
            }
            p.fallDistance = 0;
        }
        for (UUID id : flightDone) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
            if (p != null) {
                endFlight(p);
                p.sendMessage(Text.literal("Your wings fade...").formatted(Formatting.GOLD), true);
            } else {
                FLIGHT_UNTIL.remove(id);
            }
        }

        List<UUID> titanDone = new ArrayList<>();
        for (Map.Entry<UUID, Long> e : TITAN_UNTIL.entrySet()) {
            if (e.getValue() <= now) titanDone.add(e.getKey());
        }
        for (UUID id : titanDone) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
            if (p != null) {
                endTitan(p);
                p.sendMessage(Text.literal("You shrink back to normal size.").formatted(Formatting.GOLD), true);
            } else {
                TITAN_UNTIL.remove(id);
            }
        }

        REBIRTH_UNTIL.values().removeIf(until -> until <= now);
        BLAST_IMMUNE.values().removeIf(until -> until <= now);
    }

    public static void onJoin(ServerPlayerEntity p, MinecraftServer server) {
        // Flight / titan never survive a relog: clean up anything left over.
        if (!p.isCreative() && !p.isSpectator() && p.getAbilities().allowFlying) {
            p.getAbilities().allowFlying = false;
            p.getAbilities().flying = false;
            p.sendAbilitiesUpdate();
        }
        removeMod(p, EntityAttributes.SCALE, TITAN_SCALE);
        removeMod(p, EntityAttributes.MAX_HEALTH, TITAN_HEALTH);

        // Show every Power Ascension recipe in the recipe book so they are easy to find.
        try {
            Collection<RecipeEntry<?>> ours = new ArrayList<>();
            for (RecipeEntry<?> r : server.getRecipeManager().values()) {
                if (r.id().getValue().getNamespace().equals(PowerAscension.MOD_ID)) ours.add(r);
            }
            p.unlockRecipes(ours);
        } catch (Throwable t) {
            PowerAscension.LOG.warn("Could not unlock Power Ascension recipes", t);
        }

        sync(p);
    }

    public static void onLeave(ServerPlayerEntity p) {
        UUID id = p.getUuid();
        if (FLIGHT_UNTIL.containsKey(id)) endFlight(p);
        if (TITAN_UNTIL.containsKey(id)) endTitan(p);
        REBIRTH_UNTIL.remove(id);
        BLINK.remove(id);
        HISTORY.remove(id);
    }

    public static void onServerStopping(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) onLeave(p);
        COOLDOWNS.clear();
        FLIGHT_UNTIL.clear();
        TITAN_UNTIL.clear();
        REBIRTH_UNTIL.clear();
        BLAST_IMMUNE.clear();
        BLINK.clear();
    }
}
