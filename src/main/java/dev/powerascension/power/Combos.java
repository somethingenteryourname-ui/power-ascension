package dev.powerascension.power;

import dev.powerascension.power.PowerTraits.Element;
import dev.powerascension.util.Fx;
import dev.powerascension.util.Targets;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Elemental combos. A power hit marks a monster with that power's element for 5 seconds.
 * Hit it with a power of a different element before the mark fades (switch powers with V!) and a
 * combo goes off: Melt, Shatter, Electrocute, Firestorm, Overload, Eclipse...
 */
public final class Combos {

    private record Mark(Element element, long until) {
    }

    private static final Map<LivingEntity, Mark> MARKS = new WeakHashMap<>();
    private static boolean reacting;

    private Combos() {
    }

    private static boolean pair(Element a, Element b, Element x, Element y) {
        return (a == x && b == y) || (a == y && b == x);
    }

    private static boolean pairAny(Element a, Element b, Element x, Element... ys) {
        for (Element y : ys) if (pair(a, b, x, y)) return true;
        return false;
    }

    public static void onHit(Ctx c, LivingEntity e, float amount) {
        if (reacting) return;
        Element el = PowerTraits.of(c.power()).element();
        long now = PowerManager.now();
        Mark m = MARKS.get(e);
        if (m != null && m.until() >= now && m.element() != el) {
            MARKS.remove(e);
            reacting = true;
            try {
                react(c, e, m.element(), el, Math.max(4f, amount));
            } catch (Throwable t) {
                dev.powerascension.PowerAscension.LOG.warn("Combo failed", t);
            } finally {
                reacting = false;
            }
            return;
        }
        if (m == null || m.until() < now) {
            // a small ring in the element's color shows the monster is marked
            Fx.ring(c.w(), Fx.dust(el.color, 1.0f), e.getEntityPos().add(0, 0.15, 0), Math.max(0.6, e.getWidth()), 12, 0);
        }
        MARKS.put(e, new Mark(el, now + 100));
    }

    private static void react(Ctx c, LivingEntity e, Element a, Element b, float amount) {
        ServerWorld w = c.w();
        Vec3d at = e.getEntityPos().add(0, e.getHeight() / 2, 0);
        String name;
        int color;
        if (pair(a, b, Element.FIRE, Element.ICE)) {
            name = "Melt";
            color = 0xFFB070;
            Targets.hit(c, e, amount * 1.6f);
            Fx.p(w, ParticleTypes.CLOUD, at, 40, 0.8, 0.15);
            Fx.p(w, ParticleTypes.FALLING_WATER, at, 30, 0.6, 0.1);
            Fx.sound(w, at, SoundEvents.BLOCK_FIRE_EXTINGUISH, 1.5f, 0.8f);
        } else if (pairAny(a, b, Element.ICE, Element.LIGHTNING, Element.WIND, Element.EARTH, Element.METAL, Element.SOUND)) {
            name = "Shatter";
            color = 0x9FE8FF;
            Targets.hit(c, e, amount * 1.3f);
            for (LivingEntity o : Targets.enemies(c, at, 4)) if (o != e) Targets.hit(c, o, amount * 0.6f);
            Fx.p(w, Fx.block(Blocks.ICE.getDefaultState()), at, 60, 0.7, 0.3);
            Fx.p(w, ParticleTypes.SNOWFLAKE, at, 40, 1.2, 0.2);
            Fx.sound(w, at, SoundEvents.BLOCK_GLASS_BREAK, 2f, 0.6f);
        } else if (pair(a, b, Element.WATER, Element.LIGHTNING)) {
            name = "Electrocute";
            color = 0x8AD8FF;
            Targets.hit(c, e, amount);
            int n = 0;
            for (LivingEntity o : Targets.enemies(c, at, 9)) {
                if (o == e || n++ >= 6) continue;
                Fx.zigzag(w, ParticleTypes.ELECTRIC_SPARK, at, o.getEntityPos().add(0, o.getHeight() / 2, 0), 6, 0.4);
                Targets.hit(c, o, amount * 0.8f);
            }
            Fx.p(w, ParticleTypes.ELECTRIC_SPARK, at, 40, 0.6, 0.3);
            Fx.sound(w, at, SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, 1.5f, 1.4f);
        } else if (pairAny(a, b, Element.FIRE, Element.WIND, Element.NATURE)) {
            name = a == Element.NATURE || b == Element.NATURE ? "Wildfire" : "Firestorm";
            color = 0xFF8A1A;
            for (LivingEntity o : Targets.enemies(c, at, 6)) {
                o.setOnFireFor(12);
                Targets.hit(c, o, amount * 0.7f);
                Fx.line(w, ParticleTypes.FLAME, at, o.getEntityPos().add(0, 1, 0), 0.4, 1, 0.05);
            }
            Fx.sphereVel(w, ParticleTypes.FLAME, at, 0.5, 80, 0.4);
            Fx.sound(w, at, SoundEvents.ITEM_FIRECHARGE_USE, 2f, 0.6f);
        } else if (pairAny(a, b, Element.LIGHTNING, Element.FIRE, Element.EARTH, Element.COSMIC)) {
            name = "Overload";
            color = 0xFFD54F;
            for (LivingEntity o : Targets.enemies(c, at, 5)) {
                Targets.hit(c, o, amount * 1.1f);
                Targets.knockFrom(o, at, 1.6, 0.7);
            }
            Fx.p(w, ParticleTypes.EXPLOSION_EMITTER, at, 1, 0, 0);
            Fx.sound(w, at, SoundEvents.ENTITY_GENERIC_EXPLODE, 2f, 1.1f);
        } else if (pair(a, b, Element.LIGHT, Element.DARK)) {
            name = "Eclipse";
            color = 0xFFFFFF;
            Targets.hit(c, e, amount * 2f);
            if (e.isAlive()) {
                e.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 100, 0));
                e.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 80, 1));
            }
            Fx.sphereVel(w, Fx.dust(0xFFFFFF, 1.6f), at, 0.3, 60, 0.5);
            Fx.sphereVel(w, Fx.dust(0x3A1060, 1.6f), at, 0.3, 60, 0.35);
            Fx.sound(w, at, SoundEvents.BLOCK_BEACON_DEACTIVATE, 2f, 0.5f);
        } else if (pairAny(a, b, Element.POISON, Element.FIRE, Element.NATURE, Element.DARK)) {
            name = "Toxic Bloom";
            color = 0x7FD12B;
            for (LivingEntity o : Targets.enemies(c, at, 5)) {
                o.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 140, 2));
                Targets.hit(c, o, amount * 0.6f);
            }
            Fx.p(w, Fx.dust(0x7FD12B, 2f), at, 80, 2.0, 0.05);
            Fx.sound(w, at, SoundEvents.ENTITY_SLIME_SQUISH, 2f, 0.5f);
        } else if (pair(a, b, Element.NATURE, Element.WATER)) {
            name = "Overgrowth";
            color = 0x6BE36B;
            Targets.hit(c, e, amount);
            if (e.isAlive()) e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 5));
            c.p().heal(6f);
            Fx.p(w, ParticleTypes.HAPPY_VILLAGER, at, 40, 1.0, 0.1);
            Fx.sound(w, at, SoundEvents.BLOCK_GRASS_BREAK, 2f, 0.6f);
        } else {
            boolean arcane = a == Element.ARCANE || b == Element.ARCANE || a == Element.COSMIC || b == Element.COSMIC;
            name = arcane ? "Arcane Burst" : "Combo";
            color = arcane ? 0xE36BFF : 0xFFFFFF;
            Targets.hit(c, e, amount * (arcane ? 1.0f : 0.6f));
            Fx.sphereVel(w, Fx.dust(a.color, 1.4f), at, 0.3, 40, 0.4);
            Fx.sphereVel(w, Fx.dust(b.color, 1.4f), at, 0.3, 40, 0.4);
            Fx.sound(w, at, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 2f, 0.7f);
        }
        Fx.ring(w, Fx.dust(a.color, 1.6f), at, 1.4, 24, 0);
        Fx.ring(w, Fx.dust(b.color, 1.6f), at, 1.8, 24, 0.5);
        Fx.p(w, ParticleTypes.ENCHANTED_HIT, at, 25, 0.5, 0.4);
        // shown a tick later so the ability's own name doesn't cover it
        Text msg = Text.literal("⚡ COMBO: " + name + "! ⚡").withColor(color).formatted(Formatting.BOLD);
        dev.powerascension.util.Scheduler.later(c.p(), 1, () -> c.p().sendMessage(msg, true));
        ModAdvancements.grant(c.p(), "combo");
        PowerManager.addMastery(c.p(), c.power(), 3);
    }

    /** Elements of powers that can react with the world. */
    public static List<Element> reactive() {
        return List.of(Element.FIRE, Element.ICE, Element.WATER, Element.LIGHTNING, Element.NATURE);
    }
}
