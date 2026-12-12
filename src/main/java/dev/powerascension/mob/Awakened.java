package dev.powerascension.mob;

import dev.powerascension.Config;
import dev.powerascension.PowerAscension;
import dev.powerascension.item.ModItems;
import dev.powerascension.power.ModAdvancements;
import dev.powerascension.util.Fx;
import dev.powerascension.util.Scheduler;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Awakened mobs: rare zombies, skeletons and spiders that spawn with a small power of their own
 * (fire, frost, storm, shadow or stone). They are tougher, glow with their element and drop Power Shards.
 * Temple Guardians are big Awakened wither skeletons that guard the ruined temples.
 */
public final class Awakened {

    public static final String CHECKED = "pa_checked";
    public static final String TAG = "pa_awakened";
    public static final String GUARDIAN = "pa_guardian";

    public enum Kind {
        FIRE("Blazing", 0xFF7A1A, ParticleTypes.FLAME),
        FROST("Frozen", 0x9FE8FF, ParticleTypes.SNOWFLAKE),
        STORM("Stormcalled", 0xC8B8FF, ParticleTypes.ELECTRIC_SPARK),
        SHADOW("Shadowed", 0x7A3FB8, ParticleTypes.REVERSE_PORTAL),
        STONE("Stoneheart", 0xA0804F, ParticleTypes.ASH);

        final String prefix;
        final int color;
        final ParticleEffect particle;

        Kind(String prefix, int color, ParticleEffect particle) {
            this.prefix = prefix;
            this.color = color;
            this.particle = particle;
        }
    }

    private static final Set<MobEntity> ACTIVE = Collections.newSetFromMap(new WeakHashMap<>());
    private static final java.util.Map<MobEntity, Long> NEXT_CAST = new WeakHashMap<>();
    private static final Identifier HEALTH = PowerAscension.id("awakened_health");
    private static final Identifier DAMAGE = PowerAscension.id("awakened_damage");
    private static final Identifier SPEED = PowerAscension.id("awakened_speed");
    private static final Identifier SCALE = PowerAscension.id("awakened_scale");

    private Awakened() {
    }

    private static boolean eligible(Entity e) {
        return e instanceof ZombieEntity || e instanceof AbstractSkeletonEntity || e instanceof SpiderEntity;
    }

    public static Kind kindOf(MobEntity m) {
        for (Kind k : Kind.values()) if (m.getCommandTags().contains("pa_kind_" + k.name())) return k;
        return Kind.FIRE;
    }

    /** Every mob that loads: maybe awaken it (only once, ever, per mob). */
    public static void onLoad(Entity entity, ServerWorld world) {
        if (!(entity instanceof MobEntity mob)) return;
        if (mob.getCommandTags().contains(TAG)) {
            ACTIVE.add(mob);
            return;
        }
        if (mob.getCommandTags().contains(GUARDIAN)) {
            awaken(mob, Kind.values()[world.getRandom().nextInt(Kind.values().length)], true);
            return;
        }
        if (!eligible(mob) || mob.getCommandTags().contains(CHECKED)) return;
        mob.addCommandTag(CHECKED);
        if (mob.isPersistent() || mob.isBaby()) return;
        if (world.getRandom().nextDouble() * 100 >= Config.get().awakenedChance) return;
        awaken(mob, Kind.values()[world.getRandom().nextInt(Kind.values().length)], false);
    }

    public static void awaken(MobEntity mob, Kind kind, boolean guardian) {
        mob.addCommandTag(TAG);
        mob.addCommandTag(CHECKED);
        mob.addCommandTag("pa_kind_" + kind.name());
        mob.removeCommandTag(GUARDIAN);
        if (guardian) mob.addCommandTag("pa_temple_guardian");
        boolean isGuardian = mob.getCommandTags().contains("pa_temple_guardian");
        addMod(mob, EntityAttributes.MAX_HEALTH, HEALTH, isGuardian ? 140 : mob.getMaxHealth() * 1.5, EntityAttributeModifier.Operation.ADD_VALUE);
        addMod(mob, EntityAttributes.ATTACK_DAMAGE, DAMAGE, isGuardian ? 8 : 3, EntityAttributeModifier.Operation.ADD_VALUE);
        addMod(mob, EntityAttributes.MOVEMENT_SPEED, SPEED, 0.12, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        if (isGuardian) addMod(mob, EntityAttributes.SCALE, SCALE, 0.45, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        mob.setHealth(mob.getMaxHealth());
        String base = mob.getType().getName().getString();
        mob.setCustomName(Text.literal(isGuardian ? "Temple Guardian" : kind.prefix + " " + base).withColor(kind.color));
        mob.setCustomNameVisible(isGuardian);
        if (isGuardian) mob.setPersistent();
        mob.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, -1, 0, true, false));
        ACTIVE.add(mob);
    }

    private static void addMod(MobEntity m, net.minecraft.registry.entry.RegistryEntry<net.minecraft.entity.attribute.EntityAttribute> attr,
                               Identifier id, double value, EntityAttributeModifier.Operation op) {
        EntityAttributeInstance inst = m.getAttributeInstance(attr);
        if (inst == null) return;
        inst.removeModifier(id);
        inst.addPersistentModifier(new EntityAttributeModifier(id, value, op));
    }

    public static boolean isAwakened(Entity e) {
        return e instanceof MobEntity m && m.getCommandTags().contains(TAG);
    }

    // ------------------------------------------------------------------ behaviour

    public static void tick(MinecraftServer server, long now) {
        if (ACTIVE.isEmpty()) return;
        List<MobEntity> list = new ArrayList<>(ACTIVE);
        for (MobEntity m : list) {
            if (m.isRemoved() || !m.isAlive()) {
                ACTIVE.remove(m);
                continue;
            }
            if (!(m.getEntityWorld() instanceof ServerWorld w)) continue;
            Kind kind = kindOf(m);
            boolean guardian = m.getCommandTags().contains("pa_temple_guardian");
            if (now % 4 == 0) {
                Vec3d at = m.getEntityPos().add(0, m.getHeight() * Fx.random().nextFloat(), 0);
                Fx.p(w, kind.particle, at, guardian ? 3 : 1, m.getWidth() * 0.4, 0.01);
                Fx.p(w, Fx.dust(kind.color, guardian ? 1.4f : 0.9f), at, 1, m.getWidth() * 0.5, 0);
            }
            LivingEntity target = m.getTarget();
            if (target == null || !target.isAlive() || m.squaredDistanceTo(target) > 18 * 18) continue;
            long next = NEXT_CAST.getOrDefault(m, now + 40);
            if (!NEXT_CAST.containsKey(m)) NEXT_CAST.put(m, next);
            if (now < next) continue;
            NEXT_CAST.put(m, now + (guardian ? 50 : 80) + Fx.random().nextInt(40));
            cast(w, m, target, kind, guardian);
        }
    }

    private static void hurt(ServerWorld w, MobEntity m, LivingEntity t, float dmg) {
        DamageSource src = w.getDamageSources().mobAttack(m);
        t.damage(w, src, dmg);
    }

    private static void cast(ServerWorld w, MobEntity m, LivingEntity t, Kind kind, boolean guardian) {
        float mul = guardian ? 1.8f : 1f;
        Vec3d from = m.getEyePos();
        switch (kind) {
            case FIRE -> bolt(w, m, t, kind, ParticleTypes.FLAME, 0.9, hit -> {
                hurt(w, m, hit, 5 * mul);
                hit.setOnFireFor(4);
            });
            case FROST -> {
                if (m.squaredDistanceTo(t) < 6 * 6) {
                    Fx.ringOut(w, ParticleTypes.SNOWFLAKE, m.getEntityPos().add(0, 0.3, 0), 0.5, 40, 0.4);
                    Fx.p(w, Fx.block(Blocks.ICE.getDefaultState()), m.getEntityPos().add(0, 0.5, 0), 30, 1.5, 0.2);
                    Fx.sound(w, m.getEntityPos(), SoundEvents.BLOCK_GLASS_BREAK, 1.2f, 0.7f);
                    for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, m.getBoundingBox().expand(5), e -> e instanceof PlayerEntity)) {
                        hurt(w, m, e, 4 * mul);
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 2));
                        e.setFrozenTicks(Math.max(e.getFrozenTicks(), 160));
                    }
                } else {
                    bolt(w, m, t, kind, ParticleTypes.SNOWFLAKE, 1.0, hit -> {
                        hurt(w, m, hit, 4 * mul);
                        hit.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1));
                    });
                }
            }
            case STORM -> {
                Vec3d to = t.getEntityPos().add(0, t.getHeight() / 2, 0);
                Fx.zigzag(w, ParticleTypes.ELECTRIC_SPARK, from, to, 7, 0.5);
                Fx.zigzag(w, Fx.dust(kind.color, 1.2f), from, to, 7, 0.5);
                Fx.sound(w, to, SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, 1f, 1.5f);
                if (canSee(w, m, t)) hurt(w, m, t, 5 * mul);
            }
            case SHADOW -> {
                Vec3d behind = t.getEntityPos().subtract(t.getRotationVector().multiply(1.8)).add(0, 0.1, 0);
                Fx.p(w, ParticleTypes.REVERSE_PORTAL, m.getEntityPos().add(0, 1, 0), 30, 0.4, 0.1);
                m.requestTeleport(behind.x, t.getY(), behind.z);
                Fx.p(w, ParticleTypes.REVERSE_PORTAL, m.getEntityPos().add(0, 1, 0), 30, 0.4, 0.1);
                Fx.sound(w, m.getEntityPos(), SoundEvents.ENTITY_ENDERMAN_TELEPORT, 1f, 0.7f);
                hurt(w, m, t, 3 * mul);
                t.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 40, 0));
            }
            case STONE -> {
                if (m.squaredDistanceTo(t) < 8 * 8) {
                    Vec3d at = t.getEntityPos();
                    Fx.p(w, Fx.block(Blocks.STONE.getDefaultState()), at, 40, 0.8, 0.3);
                    Fx.sound(w, at, SoundEvents.BLOCK_STONE_BREAK, 1.5f, 0.5f);
                    hurt(w, m, t, 5 * mul);
                    t.addVelocity(0, 0.8, 0);
                    t.velocityDirty = true;
                } else {
                    bolt(w, m, t, kind, Fx.block(Blocks.STONE.getDefaultState()), 0.8, hit -> hurt(w, m, hit, 6 * mul));
                }
            }
        }
    }

    private static boolean canSee(ServerWorld w, MobEntity m, LivingEntity t) {
        Vec3d to = t.getEntityPos().add(0, t.getHeight() / 2, 0);
        return w.raycast(new RaycastContext(m.getEyePos(), to, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, m)).getType() == HitResult.Type.MISS;
    }

    /** A slow, glowing orb the player can dodge. */
    private static void bolt(ServerWorld w, MobEntity m, LivingEntity t, Kind kind, ParticleEffect trail, double speed,
                             java.util.function.Consumer<LivingEntity> onHit) {
        Vec3d start = m.getEyePos();
        Vec3d dir = t.getEntityPos().add(0, t.getHeight() * 0.6, 0).subtract(start).normalize();
        Vec3d[] pos = {start};
        Fx.sound(w, start, SoundEvents.ENTITY_BLAZE_SHOOT, 0.8f, 1.3f);
        Scheduler.run(m, age -> {
            Vec3d to = pos[0].add(dir.multiply(speed));
            var bh = w.raycast(new RaycastContext(pos[0], to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, m));
            Fx.p(w, trail, to, 2, 0.08, 0.01);
            Fx.p(w, Fx.dust(kind.color, 1.3f), to, 1, 0.05, 0);
            for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, net.minecraft.util.math.Box.of(to, 1.4, 1.4, 1.4),
                    e -> e instanceof PlayerEntity && e.isAlive())) {
                onHit.accept(e);
                Fx.p(w, trail, to, 15, 0.3, 0.1);
                return true;
            }
            if (bh.getType() != HitResult.Type.MISS || age > 40) {
                Fx.p(w, trail, pos[0], 10, 0.3, 0.1);
                return true;
            }
            pos[0] = to;
            return false;
        });
    }

    // ------------------------------------------------------------------ death

    public static void onDeath(LivingEntity victim, DamageSource source) {
        if (!(victim instanceof MobEntity m) || !m.getCommandTags().contains(TAG)) return;
        if (!(m.getEntityWorld() instanceof ServerWorld w)) return;
        boolean guardian = m.getCommandTags().contains("pa_temple_guardian");
        int shards = guardian ? 6 + w.getRandom().nextInt(5) : 1 + w.getRandom().nextInt(3);
        drop(w, m.getEntityPos(), new ItemStack(ModItems.POWER_SHARD, shards));
        if (guardian || w.getRandom().nextInt(12) == 0) drop(w, m.getEntityPos(), new ItemStack(ModItems.INFUSED_CORE, guardian ? 2 : 1));
        if (guardian && w.getRandom().nextInt(3) == 0) drop(w, m.getEntityPos(), new ItemStack(ModItems.AMPLIFIERS[1]));
        Kind kind = kindOf(m);
        Fx.sphereVel(w, Fx.dust(kind.color, 1.4f), m.getEntityPos().add(0, 1, 0), 0.3, 40, 0.35);
        Fx.p(w, ParticleTypes.TOTEM_OF_UNDYING, m.getEntityPos().add(0, 1, 0), 20, 0.4, 0.3);
        net.minecraft.entity.ExperienceOrbEntity.spawn(w, m.getEntityPos(), guardian ? 120 : 20);
        if (source.getAttacker() instanceof ServerPlayerEntity p) {
            ModAdvancements.grant(p, "awakened");
            if (guardian) ModAdvancements.grant(p, "guardian");
        }
        ACTIVE.remove(m);
    }

    private static void drop(ServerWorld w, Vec3d at, ItemStack stack) {
        ItemEntity item = new ItemEntity(w, at.x, at.y + 0.5, at.z, stack);
        item.setToDefaultPickupDelay();
        w.spawnEntity(item);
    }
}
