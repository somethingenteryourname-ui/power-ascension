package dev.powerascension.mob;

import dev.powerascension.PowerAscension;
import dev.powerascension.fx.Vfx;
import dev.powerascension.item.ModItems;
import dev.powerascension.mixin.DisplayEntityInvoker;
import dev.powerascension.net.Net;
import dev.powerascension.power.ModAdvancements;
import dev.powerascension.sound.ModSounds;
import dev.powerascension.util.Fx;
import dev.powerascension.util.Scheduler;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.WitherSkeletonEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Fallen Ascendant: a corrupted god and the mod's boss. Summoned with the Fallen Sigil at night.
 * 800 health, three phases, a boss bar, dark golden wings, and attacks taken from the Ascendant's own powers:
 * Fallen Judgment (pillars where you stand), Spike Eruption, Shadow Blink, Fallen Nova and summoning Awakened.
 * Drops Mythic materials.
 */
public final class FallenAscendant {

    public static final String TAG = "pa_fallen_ascendant";
    private static final int GOLD = 0xD9A11E;
    private static final int DARK = 0x3A1060;
    private static final Identifier HEALTH = PowerAscension.id("boss_health");
    private static final Identifier SCALE = PowerAscension.id("boss_scale");
    private static final Identifier ARMOR = PowerAscension.id("boss_armor");
    private static final Identifier DAMAGE = PowerAscension.id("boss_damage");
    private static final Identifier KNOCKBACK = PowerAscension.id("boss_knockback");

    private static final class State {
        final ServerBossBar bar = new ServerBossBar(Text.literal("The Fallen Ascendant").withColor(GOLD),
                BossBar.Color.YELLOW, BossBar.Style.NOTCHED_10);
        long nextAttack;
        int phase = 1;
        DisplayEntity[] wings = new DisplayEntity[4];
        DisplayEntity halo;
    }

    private static final Map<WitherSkeletonEntity, State> BOSSES = new HashMap<>();

    private FallenAscendant() {
    }

    /** Dramatic summoning in front of the player. */
    public static void summon(ServerPlayerEntity p, Vec3d at) {
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        Fx.sound(w, at, SoundEvents.ENTITY_WITHER_SPAWN, 3f, 0.6f);
        Fx.sound(w, at, ModSounds.HOLY_CHOIR, 4f, 0.5f);
        Scheduler.repeat(p, 60, age -> {
            Fx.spiral(w, Fx.dust(GOLD, 1.6f), at, 3 - age * 0.04, 8, 3, 40, age * 0.3);
            Fx.spiral(w, Fx.dust(DARK, 1.6f), at, 3 - age * 0.04, 8, 3, 40, age * 0.3 + Math.PI);
            if (age % 10 == 0) Fx.sound(w, at, SoundEvents.BLOCK_BELL_USE, 3f, 0.4f + age * 0.01f);
        });
        for (int i = 0; i < 3; i++) {
            int d = i * 20;
            Scheduler.later(p, d, () -> {
                var bolt = EntityType.LIGHTNING_BOLT.create(w, SpawnReason.TRIGGERED);
                if (bolt != null) {
                    bolt.refreshPositionAfterTeleport(at.add(Fx.rand(-3, 3), 0, Fx.rand(-3, 3)));
                    bolt.setCosmetic(true);
                    w.spawnEntity(bolt);
                }
            });
        }
        Scheduler.later(p, 60, () -> {
            WitherSkeletonEntity boss = EntityType.WITHER_SKELETON.create(w, SpawnReason.EVENT);
            if (boss == null) return;
            boss.refreshPositionAndAngles(at.x, at.y, at.z, p.getYaw() + 180, 0);
            boss.addCommandTag(TAG);
            setup(boss);
            w.spawnEntity(boss);
            Fx.sphereVel(w, Fx.dust(GOLD, 2f), at.add(0, 2, 0), 0.5, 200, 0.8);
            Fx.p(w, ParticleTypes.EXPLOSION_EMITTER, at.add(0, 1, 0), 1, 0, 0);
            Fx.sound(w, at, ModSounds.SUPERNOVA_BLAST, 3f, 0.5f);
            for (ServerPlayerEntity pl : w.getPlayers()) {
                if (pl.squaredDistanceTo(at) < 80 * 80) {
                    pl.sendMessage(Text.literal("The Fallen Ascendant has risen!").withColor(GOLD).formatted(Formatting.BOLD), false);
                }
            }
        });
    }

    private static void setup(WitherSkeletonEntity boss) {
        mod(boss, EntityAttributes.MAX_HEALTH, HEALTH, 780, EntityAttributeModifier.Operation.ADD_VALUE);
        mod(boss, EntityAttributes.SCALE, SCALE, 0.7, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        mod(boss, EntityAttributes.ARMOR, ARMOR, 12, EntityAttributeModifier.Operation.ADD_VALUE);
        mod(boss, EntityAttributes.ATTACK_DAMAGE, DAMAGE, 10, EntityAttributeModifier.Operation.ADD_VALUE);
        mod(boss, EntityAttributes.KNOCKBACK_RESISTANCE, KNOCKBACK, 0.9, EntityAttributeModifier.Operation.ADD_VALUE);
        boss.setHealth(boss.getMaxHealth());
        boss.setCustomName(Text.literal("The Fallen Ascendant").withColor(GOLD));
        boss.setCustomNameVisible(true);
        boss.setPersistent();
        boss.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
        boss.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.GOLDEN_CHESTPLATE));
        boss.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
        boss.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, -1, 0, true, false));
    }

    private static void mod(MobEntity m, net.minecraft.registry.entry.RegistryEntry<net.minecraft.entity.attribute.EntityAttribute> attr,
                            Identifier id, double value, EntityAttributeModifier.Operation op) {
        EntityAttributeInstance inst = m.getAttributeInstance(attr);
        if (inst == null) return;
        inst.removeModifier(id);
        inst.addPersistentModifier(new EntityAttributeModifier(id, value, op));
    }

    public static void onLoad(net.minecraft.entity.Entity e) {
        if (e instanceof WitherSkeletonEntity boss && boss.getCommandTags().contains(TAG) && !BOSSES.containsKey(boss)) {
            BOSSES.put(boss, new State());
        }
    }

    public static boolean isBoss(net.minecraft.entity.Entity e) {
        return e instanceof WitherSkeletonEntity b && b.getCommandTags().contains(TAG);
    }

    // ------------------------------------------------------------------ fight

    public static void tick(MinecraftServer server, long now) {
        if (BOSSES.isEmpty()) return;
        List<WitherSkeletonEntity> done = new ArrayList<>();
        for (Map.Entry<WitherSkeletonEntity, State> en : BOSSES.entrySet()) {
            WitherSkeletonEntity boss = en.getKey();
            State st = en.getValue();
            if (boss.isRemoved() || !boss.isAlive() || !(boss.getEntityWorld() instanceof ServerWorld w)) {
                st.bar.clearPlayers();
                for (DisplayEntity d : st.wings) Vfx.kill(d);
                Vfx.kill(st.halo);
                done.add(boss);
                continue;
            }
            // boss bar for players nearby
            float hp = boss.getHealth() / boss.getMaxHealth();
            st.bar.setPercent(hp);
            for (ServerPlayerEntity p : w.getPlayers()) {
                boolean near = p.squaredDistanceTo(boss) < 64 * 64;
                if (near) st.bar.addPlayer(p);
                else st.bar.removePlayer(p);
            }
            int phase = hp > 0.66f ? 1 : hp > 0.33f ? 2 : 3;
            if (phase != st.phase) {
                st.phase = phase;
                phaseChange(w, boss, phase);
                st.bar.setColor(phase == 2 ? BossBar.Color.PURPLE : BossBar.Color.RED);
            }
            visuals(w, boss, st, now);
            LivingEntity target = boss.getTarget();
            if (target == null || !target.isAlive()) {
                PlayerEntity near = w.getClosestPlayer(boss, 32);
                if (near != null && !near.isCreative() && !near.isSpectator()) boss.setTarget(near);
                continue;
            }
            if (now >= st.nextAttack) {
                st.nextAttack = now + (phase == 1 ? 70 : phase == 2 ? 55 : 40) + Fx.random().nextInt(20);
                attack(w, boss, target, phase);
            }
        }
        for (WitherSkeletonEntity b : done) BOSSES.remove(b);
    }

    private static void visuals(ServerWorld w, WitherSkeletonEntity boss, State st, long now) {
        Vec3d pos = boss.getEntityPos();
        float h = boss.getHeight();
        double yaw = Math.toRadians(boss.getBodyYaw());
        Vec3d fwd = new Vec3d(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3d shoulders = pos.add(0, h * 0.72, 0).subtract(fwd.multiply(0.45));
        for (int i = 0; i < st.wings.length; i++) {
            if (st.wings[i] == null || st.wings[i].isRemoved()) {
                st.wings[i] = Vfx.sprite(w, shoulders, Vfx.Sprite.WING, i < 2 ? GOLD : DARK, DisplayEntity.BillboardMode.FIXED, 0.01f, 1_000_000);
                if (st.wings[i] != null) ((DisplayEntityInvoker) st.wings[i]).pa$setTeleportDuration(1);
            }
            Vfx.moveTo(st.wings[i], shoulders.add(0, i < 2 ? 0 : -0.4, 0));
        }
        if (st.halo == null || st.halo.isRemoved()) {
            st.halo = Vfx.sprite(w, pos, Vfx.Sprite.RING, GOLD, DisplayEntity.BillboardMode.FIXED, 0.01f, 1_000_000);
            if (st.halo != null) ((DisplayEntityInvoker) st.halo).pa$setTeleportDuration(1);
        }
        Vfx.moveTo(st.halo, pos.add(0, h + 0.4, 0));
        if (now % 2 == 0) {
            float flap = (float) (Math.sin(now * 0.12) * 0.3 + 0.2);
            for (int i = 0; i < st.wings.length; i++) {
                boolean right = i % 2 == 0;
                float size = i < 2 ? 3.6f : 2.6f;
                float off = i < 2 ? 0f : -0.5f;
                Quaternionf rot = right
                        ? new Quaternionf().rotateY((float) (Math.PI - yaw)).rotateY((float) Math.toRadians(-30)).rotateZ(flap + off)
                        : new Quaternionf().rotateY((float) -yaw).rotateY((float) Math.toRadians(30)).rotateZ(flap + off);
                Vfx.scaleTo(st.wings[i], new Vector3f(size), rot, 2);
            }
            Vfx.scaleTo(st.halo, new Vector3f(1.1f, 1, 1.1f), new Quaternionf().rotateX(0.25f).rotateY(now * 0.08f), 2);
        }
        if (now % 3 == 0) {
            Fx.p(w, ParticleTypes.REVERSE_PORTAL, pos.add(0, h * 0.5, 0), 3, 0.5, 0.02);
            Fx.p(w, Fx.dust(GOLD, 1.2f), pos.add(0, Fx.random().nextDouble() * h, 0), 2, 0.6, 0);
        }
    }

    private static void phaseChange(ServerWorld w, WitherSkeletonEntity boss, int phase) {
        Vec3d at = boss.getEntityPos().add(0, 1.5, 0);
        Fx.sphereVel(w, Fx.dust(phase == 3 ? 0xFF3030 : DARK, 2f), at, 0.5, 160, 0.9);
        Fx.sound(w, at, SoundEvents.ENTITY_WITHER_AMBIENT, 3f, 0.5f);
        Fx.sound(w, at, ModSounds.SUPERNOVA_BLAST, 2f, 0.6f);
        boss.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, -1, phase - 1, true, false));
        boss.heal(40);
        String msg = phase == 2 ? "The Fallen Ascendant spreads its dark wings..." : "The Fallen Ascendant is ENRAGED!";
        for (ServerPlayerEntity p : w.getPlayers()) {
            if (p.squaredDistanceTo(boss) < 64 * 64) p.sendMessage(Text.literal(msg).withColor(phase == 3 ? 0xFF5555 : 0xC76BFF), true);
        }
        Net.shake(w, at, 2.5f, 40);
    }

    private static void hurt(ServerWorld w, WitherSkeletonEntity boss, LivingEntity t, float dmg) {
        t.damage(w, w.getDamageSources().mobAttack(boss), dmg);
    }

    private static void attack(ServerWorld w, WitherSkeletonEntity boss, LivingEntity target, int phase) {
        int roll = Fx.random().nextInt(phase == 1 ? 3 : phase == 2 ? 4 : 5);
        switch (roll) {
            case 0 -> fallenJudgment(w, boss, target, phase);
            case 1 -> spikeEruption(w, boss, target);
            case 2 -> shadowBlink(w, boss, target);
            case 3 -> summonMinions(w, boss);
            default -> fallenNova(w, boss);
        }
    }

    /** Golden rings mark the ground around you; a moment later dark pillars of light strike them. */
    private static void fallenJudgment(ServerWorld w, WitherSkeletonEntity boss, LivingEntity t, int phase) {
        int count = 3 + phase * 2;
        Fx.sound(w, boss.getEntityPos(), SoundEvents.BLOCK_BELL_USE, 3f, 0.5f);
        for (int i = 0; i < count; i++) {
            Vec3d spot = i == 0 ? t.getEntityPos() : t.getEntityPos().add(Fx.rand(-6, 6), 0, Fx.rand(-6, 6));
            Vec3d ground = dev.powerascension.util.Targets.ground(w, spot);
            DisplayEntity ring = Vfx.sprite(w, ground.add(0, 0.1, 0), Vfx.Sprite.RING, GOLD, DisplayEntity.BillboardMode.FIXED, 0.5f, 34);
            Vfx.next(boss, () -> Vfx.scaleTo(ring, new Vector3f(5f), new Quaternionf(), 6));
            Scheduler.later(boss, 26, () -> {
                DisplayEntity pillar = Vfx.glow(w, ground, Vfx.Sprite.PILLAR, DARK, 0.5f, 14);
                Vfx.next(boss, () -> Vfx.set(pillar, new Vector3f(0, 20, 0), new Quaternionf(), new Vector3f(3.5f, 40f, 3.5f), 2));
                DisplayEntity core = Vfx.glow(w, ground, Vfx.Sprite.PILLAR, GOLD, 0.5f, 14);
                Vfx.next(boss, () -> Vfx.set(core, new Vector3f(0, 20, 0), new Quaternionf(), new Vector3f(1.2f, 40f, 1.2f), 2));
                Fx.p(w, ParticleTypes.REVERSE_PORTAL, ground.add(0, 1, 0), 40, 0.8, 0.2);
                Fx.sound(w, ground, ModSounds.SMITE, 1.6f, 0.6f);
                for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, net.minecraft.util.math.Box.of(ground.add(0, 1, 0), 5, 4, 5),
                        e -> e instanceof PlayerEntity && e.getEntityPos().distanceTo(ground) < 2.6)) {
                    hurt(w, boss, e, 14);
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 60, 1));
                }
            });
        }
    }

    /** A line of golden spikes bursts out of the ground toward you. */
    private static void spikeEruption(ServerWorld w, WitherSkeletonEntity boss, LivingEntity t) {
        Vec3d from = boss.getEntityPos();
        Vec3d dir = t.getEntityPos().subtract(from).multiply(1, 0, 1).normalize();
        Fx.sound(w, from, SoundEvents.ENTITY_EVOKER_PREPARE_ATTACK, 2f, 0.6f);
        for (int i = 1; i <= 12; i++) {
            int step = i;
            Scheduler.later(boss, i * 2, () -> {
                Vec3d at = dev.powerascension.util.Targets.ground(w, from.add(dir.multiply(step * 1.6)));
                DisplayEntity spike = Vfx.sprite(w, at, Vfx.Sprite.SPIKE, step % 2 == 0 ? GOLD : 0xFFE9A0, DisplayEntity.BillboardMode.FIXED, 0.01f, 22);
                float len = 3.5f + Fx.random().nextFloat();
                Quaternionf tilt = new Quaternionf().rotateX((float) Fx.rand(-0.25, 0.25)).rotateZ((float) Fx.rand(-0.25, 0.25));
                Vfx.next(boss, () -> Vfx.set(spike, new Vector3f(0, len / 2 - 0.4f, 0), tilt, new Vector3f(1.6f, len, 1.6f), 2));
                Scheduler.later(boss, 16, () -> Vfx.set(spike, new Vector3f(0, -0.5f, 0), tilt, new Vector3f(0.01f, 0.01f, 0.01f), 4));
                Fx.p(w, Fx.block(Blocks.GOLD_BLOCK.getDefaultState()), at, 12, 0.4, 0.2);
                Fx.sound(w, at, SoundEvents.BLOCK_POINTED_DRIPSTONE_LAND, 1f, 0.7f);
                for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, net.minecraft.util.math.Box.of(at.add(0, 1, 0), 3, 3, 3),
                        e -> e instanceof PlayerEntity)) {
                    hurt(w, boss, e, 12);
                    e.addVelocity(0, 0.9, 0);
                    e.velocityDirty = true;
                }
            });
        }
    }

    private static void shadowBlink(ServerWorld w, WitherSkeletonEntity boss, LivingEntity t) {
        Vec3d behind = t.getEntityPos().subtract(t.getRotationVector().multiply(2.2));
        Fx.p(w, ParticleTypes.REVERSE_PORTAL, boss.getEntityPos().add(0, 1.5, 0), 60, 0.6, 0.2);
        boss.requestTeleport(behind.x, t.getY(), behind.z);
        Fx.p(w, ParticleTypes.REVERSE_PORTAL, boss.getEntityPos().add(0, 1.5, 0), 60, 0.6, 0.2);
        Fx.sound(w, boss.getEntityPos(), SoundEvents.ENTITY_ENDERMAN_TELEPORT, 2f, 0.5f);
        Scheduler.later(boss, 6, () -> {
            if (!boss.isAlive() || !t.isAlive()) return;
            if (boss.squaredDistanceTo(t) < 5 * 5) {
                hurt(w, boss, t, 11);
                t.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 50, 0));
                Fx.p(w, ParticleTypes.SWEEP_ATTACK, t.getEntityPos().add(0, 1, 0), 3, 0.4, 0);
                Fx.sound(w, t.getEntityPos(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.5f, 0.6f);
            }
        });
    }

    private static void summonMinions(ServerWorld w, WitherSkeletonEntity boss) {
        Fx.sound(w, boss.getEntityPos(), SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, 2f, 0.6f);
        for (int i = 0; i < 3; i++) {
            Vec3d at = dev.powerascension.util.Targets.ground(w, boss.getEntityPos().add(Fx.rand(-5, 5), 0, Fx.rand(-5, 5)));
            var mob = (i % 2 == 0 ? EntityType.ZOMBIE : EntityType.SKELETON).create(w, SpawnReason.MOB_SUMMONED);
            if (mob == null) continue;
            mob.refreshPositionAndAngles(at.x, at.y, at.z, 0, 0);
            mob.addCommandTag(Awakened.CHECKED);
            if (mob instanceof MobEntity me) {
                Awakened.awaken(me, Awakened.Kind.values()[Fx.random().nextInt(Awakened.Kind.values().length)], false);
                me.setTarget(boss.getTarget());
            }
            w.spawnEntity(mob);
            Fx.column(w, Fx.dust(DARK, 1.5f), at, 3, 0.6, 30);
            Fx.p(w, ParticleTypes.REVERSE_PORTAL, at.add(0, 1, 0), 30, 0.5, 0.2);
        }
    }

    private static void fallenNova(ServerWorld w, WitherSkeletonEntity boss) {
        Vec3d at = boss.getEntityPos().add(0, 1, 0);
        Fx.sound(w, at, SoundEvents.BLOCK_BEACON_POWER_SELECT, 3f, 0.4f);
        Scheduler.repeat(boss, 20, age -> Fx.sphereVel(w, Fx.dust(age % 2 == 0 ? GOLD : DARK, 1.6f), at, 5 - age * 0.2, 30, -0.3));
        Scheduler.later(boss, 20, () -> {
            DisplayEntity ring = Vfx.sprite(w, at.add(0, -0.7, 0), Vfx.Sprite.RING, GOLD, DisplayEntity.BillboardMode.FIXED, 0.5f, 14);
            Vfx.next(boss, () -> Vfx.scaleTo(ring, new Vector3f(26f), new Quaternionf(), 10));
            Fx.sound(w, at, ModSounds.SUPERNOVA_BLAST, 3f, 0.7f);
            for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, boss.getBoundingBox().expand(12),
                    e -> e instanceof PlayerEntity && e.squaredDistanceTo(boss) < 12 * 12)) {
                hurt(w, boss, e, 16);
                Vec3d d = e.getEntityPos().subtract(boss.getEntityPos()).multiply(1, 0, 1).normalize();
                e.addVelocity(d.x * 1.6, 0.7, d.z * 1.6);
                e.velocityDirty = true;
            }
        });
    }

    // ------------------------------------------------------------------ death

    public static void onDeath(LivingEntity victim, DamageSource source) {
        if (!isBoss(victim) || !(victim.getEntityWorld() instanceof ServerWorld w)) return;
        Vec3d at = victim.getEntityPos().add(0, 1.5, 0);
        State st = BOSSES.remove((WitherSkeletonEntity) victim);
        if (st != null) {
            st.bar.clearPlayers();
            for (DisplayEntity d : st.wings) Vfx.kill(d);
            Vfx.kill(st.halo);
        }
        Fx.sphereVel(w, Fx.dust(GOLD, 2.2f), at, 0.5, 300, 1.2);
        Fx.p(w, ParticleTypes.TOTEM_OF_UNDYING, at, 300, 1, 1.2);
        Fx.sound(w, at, ModSounds.SUPERNOVA_BLAST, 4f, 0.8f);
        Fx.sound(w, at, ModSounds.HOLY_CHOIR, 4f, 1.2f);
        drop(w, at, new ItemStack(ModItems.COSMIC_SINGULARITY, 1));
        drop(w, at, new ItemStack(ModItems.ASCENDED_HEART, 2));
        drop(w, at, new ItemStack(ModItems.INFUSED_CORE, 4));
        drop(w, at, new ItemStack(ModItems.POWER_SHARD, 24));
        drop(w, at, new ItemStack(ModItems.AMPLIFIERS[3], 1));
        net.minecraft.entity.ExperienceOrbEntity.spawn(w, at, 800);
        for (ServerPlayerEntity p : w.getPlayers()) {
            if (p.squaredDistanceTo(victim) < 80 * 80) {
                p.sendMessage(Text.literal("The Fallen Ascendant has been defeated!").withColor(0xFFD54F).formatted(Formatting.BOLD), false);
                ModAdvancements.grant(p, "boss");
            }
        }
    }

    private static void drop(ServerWorld w, Vec3d at, ItemStack stack) {
        ItemEntity item = new ItemEntity(w, at.x, at.y, at.z, stack);
        item.setVelocity(Fx.rand(-0.2, 0.2), 0.4, Fx.rand(-0.2, 0.2));
        item.setNeverDespawn();
        w.spawnEntity(item);
    }

    public static void clear() {
        for (State st : BOSSES.values()) st.bar.clearPlayers();
        BOSSES.clear();
    }
}
