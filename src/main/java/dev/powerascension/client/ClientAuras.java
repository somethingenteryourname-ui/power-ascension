package dev.powerascension.client;

import dev.powerascension.Config;
import dev.powerascension.power.Power;
import dev.powerascension.power.PowerTraits;
import dev.powerascension.power.PowerTraits.Element;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Your power shows on your body: small element particles around you, and more as your Mastery grows.
 * Master (30): orbiting sparks. Grandmaster (40): a rune circle at your feet and a trail when sprinting.
 * Transcendent (50): glowing eyes, a halo and a shimmering, color-shifting aura.
 */
public final class ClientAuras {

    private static int t;

    private ClientAuras() {
    }

    private static ParticleEffect elementParticle(Element el) {
        return switch (el) {
            case FIRE -> ParticleTypes.SMALL_FLAME;
            case ICE -> ParticleTypes.SNOWFLAKE;
            case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
            case WIND -> ParticleTypes.WHITE_ASH;
            case WATER -> ParticleTypes.DRIPPING_WATER;
            case NATURE -> ParticleTypes.HAPPY_VILLAGER;
            case LIGHT -> ParticleTypes.END_ROD;
            case DARK -> ParticleTypes.SMOKE;
            case COSMIC -> ParticleTypes.REVERSE_PORTAL;
            case ARCANE, TIME -> ParticleTypes.ENCHANT;
            case POISON -> ParticleTypes.ITEM_SLIME;
            case SOUND -> ParticleTypes.NOTE;
            case METAL -> ParticleTypes.CRIT;
            case ILLUSION -> ParticleTypes.WITCH;
            case SPIRIT -> ParticleTypes.SOUL;
            case BLOOD -> ParticleTypes.DAMAGE_INDICATOR;
            default -> ParticleTypes.ASH;
        };
    }

    private static int hueShift(int rgb, float amount) {
        float[] hsb = java.awt.Color.RGBtoHSB((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, null);
        return java.awt.Color.HSBtoRGB((hsb[0] + amount) % 1f, Math.max(0.35f, hsb[1]), Math.max(0.8f, hsb[2])) & 0xFFFFFF;
    }

    public static void tick(MinecraftClient mc) {
        t++;
        ClientPlayerEntity p = mc.player;
        ClientWorld w = mc.world;
        if (p == null || w == null || !Config.get().bodyAuras || p.isInvisible() || p.isSpectator()) return;
        Power power = ClientPowers.selectedPower();
        if (power == null) return;
        ClientPowers.Entry e = ClientPowers.OWNED.get(power.id);
        if (e == null) return;
        int m = e.mastery();
        boolean firstPerson = mc.options.getPerspective().isFirstPerson();
        Element el = PowerTraits.of(power).element();
        int color = m >= 50 ? hueShift(power.color, (t % 120) / 120f * 0.25f) : power.color;
        Vec3d base = p.getEntityPos();
        double h = p.getHeight();
        var rnd = p.getRandom();

        // basic aura: a few motes and element particles around the body (only low around you in first person)
        int every = m >= 30 ? 2 : 4;
        if (t % every == 0) {
            double y = firstPerson ? rnd.nextDouble() * 0.6 : rnd.nextDouble() * h;
            double a = rnd.nextDouble() * Math.PI * 2;
            double r = 0.45 + rnd.nextDouble() * 0.25;
            w.addParticleClient(new DustParticleEffect(color, 0.7f), false, false,
                    base.x + Math.cos(a) * r, base.y + y, base.z + Math.sin(a) * r, 0, 0.01, 0);
            if (t % (every * 3) == 0) {
                double a2 = rnd.nextDouble() * Math.PI * 2;
                w.addParticleClient(elementParticle(el), false, false,
                        base.x + Math.cos(a2) * 0.5, base.y + (firstPerson ? 0.2 : rnd.nextDouble() * h), base.z + Math.sin(a2) * 0.5,
                        0, 0.02, 0);
            }
        }
        // Master: sparks orbiting your waist
        if (m >= 30 && t % 2 == 0) {
            for (int i = 0; i < 2; i++) {
                double a = t * 0.18 + i * Math.PI;
                w.addParticleClient(new DustParticleEffect(color, 0.9f), false, false,
                        base.x + Math.cos(a) * 0.85, base.y + 0.9 + Math.sin(t * 0.1 + i) * 0.15, base.z + Math.sin(a) * 0.85, 0, 0, 0);
            }
        }
        // Grandmaster: rune circle at your feet, and a trail when sprinting
        if (m >= 40) {
            if (t % 8 == 0) {
                for (int i = 0; i < 14; i++) {
                    double a = t * 0.02 + i * Math.PI * 2 / 14;
                    w.addParticleClient(new DustParticleEffect(color, 0.6f), false, false,
                            base.x + Math.cos(a) * 1.1, base.y + 0.05, base.z + Math.sin(a) * 1.1, 0, 0, 0);
                }
            }
            if (p.isSprinting() && t % 1 == 0) {
                w.addParticleClient(new DustParticleEffect(color, 1.1f), false, false,
                        base.x + (rnd.nextDouble() - 0.5) * 0.4, base.y + 0.2 + rnd.nextDouble() * 0.6, base.z + (rnd.nextDouble() - 0.5) * 0.4, 0, 0, 0);
            }
        }
        // Transcendent: halo and glowing eyes (you see them in third person)
        if (m >= 50 && t % 3 == 0) {
            for (int i = 0; i < 10; i++) {
                double a = t * 0.05 + i * Math.PI * 2 / 10;
                w.addParticleClient(new DustParticleEffect(hueShift(color, i / 30f), 0.55f), false, false,
                        base.x + Math.cos(a) * 0.38, base.y + h + 0.35, base.z + Math.sin(a) * 0.38, 0, 0, 0);
            }
            if (!firstPerson) {
                Vec3d eye = p.getEyePos();
                float yaw = p.getYaw() * MathHelper.RADIANS_PER_DEGREE;
                Vec3d fwd = new Vec3d(-Math.sin(yaw), 0, Math.cos(yaw)).multiply(0.3);
                Vec3d side = new Vec3d(Math.cos(yaw), 0, Math.sin(yaw)).multiply(0.11);
                for (int s = -1; s <= 1; s += 2) {
                    Vec3d at = eye.add(fwd).add(side.multiply(s)).add(0, 0.02, 0);
                    w.addParticleClient(new DustParticleEffect(color, 0.45f), true, false, at.x, at.y, at.z, 0, 0, 0);
                }
            }
        }
    }
}
