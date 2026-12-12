package dev.powerascension.power.list;

import dev.powerascension.power.Ctx;
import dev.powerascension.util.Fx;
import dev.powerascension.util.Scheduler;
import dev.powerascension.util.Targets;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Summoned allies (Necromancer, Beastmaster) and controlled monsters (Puppeteer): they fight
 * the nearest monster, never you, and your powers don't hit them.
 */
public final class Minions {

    public static final String MINION = "pa_minion";
    public static final String PUPPET = "pa_puppet";

    public record Kill(net.minecraft.entity.EntityType<?> type, Vec3d pos, long time) {
    }

    private static final Map<UUID, ArrayDeque<Kill>> KILLS = new HashMap<>();

    private Minions() {
    }

    public static boolean isAlly(Entity e) {
        return e.getCommandTags().contains(MINION) || e.getCommandTags().contains(PUPPET);
    }

    /** Remember monsters the player killed (Necromancer raises them). */
    public static void recordKill(ServerPlayerEntity p, LivingEntity victim, long now) {
        if (!(victim instanceof Monster) || isAlly(victim) || victim.getMaxHealth() >= 100) return;
        ArrayDeque<Kill> q = KILLS.computeIfAbsent(p.getUuid(), u -> new ArrayDeque<>());
        q.addLast(new Kill(victim.getType(), victim.getEntityPos(), now));
        while (q.size() > 20) q.removeFirst();
    }

    public static List<Kill> recentKills(ServerPlayerEntity p, long now, double range) {
        ArrayDeque<Kill> q = KILLS.get(p.getUuid());
        if (q == null) return List.of();
        return q.stream().filter(k -> now - k.time() < 600 && k.pos().distanceTo(p.getEntityPos()) < range).toList();
    }

    public static void clearKills(ServerPlayerEntity p) {
        KILLS.remove(p.getUuid());
    }

    /** The nearest monster that is not on your side. */
    static LivingEntity nearestFoe(ServerWorld w, Entity from, ServerPlayerEntity owner, double r) {
        List<LivingEntity> list = w.getEntitiesByClass(LivingEntity.class, Box.of(from.getEntityPos(), r * 2, r, r * 2),
                e -> e != from && e.isAlive() && e instanceof Monster && !isAlly(e) && Targets.isValid(e, owner));
        return list.stream().min(Comparator.comparingDouble(e -> e.squaredDistanceTo(from))).orElse(null);
    }

    /** Makes a mob fight for you for {@code life} ticks, then it fades away (or is released). */
    public static void ally(Ctx c, MobEntity m, int life, int color, ParticleEffect particle, boolean summoned) {
        m.addCommandTag(summoned ? MINION : PUPPET);
        m.setGlowing(true);
        if (summoned) {
            m.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, life + 20, 0, true, false));
            m.setPersistent();
        }
        ServerWorld w = c.w();
        ServerPlayerEntity owner = c.p();
        Scheduler.run(m, age -> {
            if (age >= life || !m.isAlive() || !owner.isAlive()) {
                if (m.isAlive()) {
                    Fx.p(w, particle, m.getEntityPos().add(0, 1, 0), 25, 0.4, 0.1);
                    if (summoned) {
                        Fx.sound(w, m.getEntityPos(), SoundEvents.ENTITY_ALLAY_DEATH, 0.8f, 0.6f);
                        m.discard();
                    } else {
                        m.removeCommandTag(PUPPET);
                        m.setGlowing(false);
                        m.setTarget(null);
                    }
                }
                return true;
            }
            if (age % 10 == 0) {
                LivingEntity t = m.getTarget();
                if (t == null || !t.isAlive() || t == owner || isAlly(t) || t instanceof net.minecraft.entity.player.PlayerEntity) {
                    LivingEntity foe = nearestFoe(w, m, owner, 24);
                    m.setTarget(foe);
                    if (foe == null && m.squaredDistanceTo(owner) > 10 * 10) {
                        m.getNavigation().startMovingTo(owner, 1.2);
                    }
                }
            }
            if (age % 5 == 0) Fx.p(w, Fx.dust(color, 0.9f), m.getEntityPos().add(0, m.getHeight() * 0.6, 0), 2, 0.3, 0.01);
            if (!summoned && age % 4 == 0) {
                // puppet strings from above
                Fx.line(w, Fx.dust(color, 0.6f), m.getEntityPos().add(0, m.getHeight() + 0.2, 0),
                        m.getEntityPos().add(0, m.getHeight() + 6, 0), 0.5, 1, 0.01);
            }
            return false;
        });
    }

    /** Spawns a summoned ally at a spot. */
    static MobEntity summon(Ctx c, net.minecraft.entity.EntityType<? extends MobEntity> type, Vec3d at, int life, int color, ParticleEffect particle) {
        MobEntity m = type.create(c.w(), net.minecraft.entity.SpawnReason.MOB_SUMMONED);
        if (m == null) return null;
        m.refreshPositionAndAngles(at.x, at.y, at.z, Fx.random().nextFloat() * 360, 0);
        m.addCommandTag("pa_checked");
        c.w().spawnEntity(m);
        ally(c, m, life, color, particle, true);
        Fx.column(c.w(), particle, at, 2.2, 0.5, 20);
        Fx.p(c.w(), ParticleTypes.SOUL, at.add(0, 0.5, 0), 10, 0.4, 0.05);
        return m;
    }
}
