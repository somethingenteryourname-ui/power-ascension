package dev.powerascension.block;

import dev.powerascension.fx.Vfx;
import dev.powerascension.item.AmplifierItem;
import dev.powerascension.item.PowerCrystalItem;
import dev.powerascension.mixin.DisplayEntityInvoker;
import dev.powerascension.net.Net;
import dev.powerascension.power.ModAdvancements;
import dev.powerascension.power.Power;
import dev.powerascension.power.PowerData;
import dev.powerascension.power.PowerManager;
import dev.powerascension.power.Powers;
import dev.powerascension.sound.ModSounds;
import dev.powerascension.util.Fx;
import dev.powerascension.util.Scheduler;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * The altar ritual: you rise above the altar and are held there while pillars of light, spinning rings and
 * the item orbit you. After 5 seconds the upgrade (or new power) happens, with +250 bonus Mastery.
 */
public final class AltarRitual {

    private static final Set<UUID> BUSY = new HashSet<>();
    private static final int LENGTH = 100;

    private AltarRitual() {
    }

    public static boolean start(ServerPlayerEntity p, BlockPos altar, ItemStack stack) {
        if (BUSY.contains(p.getUuid())) return false;
        String problem;
        String powerId;
        int tier = 0;
        if (stack.getItem() instanceof AmplifierItem amp) {
            tier = amp.tier();
            problem = PowerManager.upgradeProblem(p, tier);
            powerId = PowerData.get(p).selected();
        } else if (stack.getItem() instanceof PowerCrystalItem crystal) {
            powerId = crystal.powerId();
            problem = PowerManager.learnProblem(p, powerId);
        } else {
            return false;
        }
        if (problem != null) {
            p.sendMessage(Text.literal(problem).formatted(Formatting.YELLOW), true);
            return false;
        }
        Power power = Powers.get(powerId);
        if (power == null) return false;
        ItemStack offering = stack.copyWithCount(1);
        stack.decrementUnlessCreative(1, p);
        BUSY.add(p.getUuid());
        run(p, altar, offering, power, tier);
        return true;
    }

    private static void run(ServerPlayerEntity p, BlockPos altar, ItemStack offering, Power power, int tier) {
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        Vec3d top = Vec3d.ofCenter(altar).add(0, 0.4, 0);
        Vec3d hold = top.add(0, 1.6, 0);
        int col = power.color;
        Fx.sound(w, top, SoundEvents.BLOCK_BEACON_ACTIVATE, 2f, 0.6f);
        Fx.sound(w, top, ModSounds.HOLY_CHOIR, 2.5f, 0.8f);
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, LENGTH + 20, 4, false, false, false));

        DisplayEntity item = Vfx.sprite(w, top, Vfx.Sprite.STAR, col, DisplayEntity.BillboardMode.CENTER, 0.6f, LENGTH + 4);
        net.minecraft.entity.decoration.DisplayEntity.ItemDisplayEntity offeringDisplay =
                net.minecraft.entity.EntityType.ITEM_DISPLAY.create(w, net.minecraft.entity.SpawnReason.TRIGGERED);
        if (offeringDisplay != null) {
            offeringDisplay.refreshPositionAfterTeleport(top);
            ((dev.powerascension.mixin.ItemDisplayInvoker) offeringDisplay).pa$setItemStack(offering.copy());
            ((DisplayEntityInvoker) offeringDisplay).pa$setBillboardMode(DisplayEntity.BillboardMode.CENTER);
            ((DisplayEntityInvoker) offeringDisplay).pa$setTeleportDuration(2);
            w.spawnEntity(offeringDisplay);
        }
        DisplayEntity[] rings = {
                Vfx.sprite(w, top.add(0, 0.1, 0), Vfx.Sprite.RING, col, DisplayEntity.BillboardMode.FIXED, 0.3f, LENGTH + 10),
                Vfx.sprite(w, hold.add(0, -0.4, 0), Vfx.Sprite.RING, 0xFFFFFF, DisplayEntity.BillboardMode.FIXED, 0.3f, LENGTH + 10),
                Vfx.sprite(w, hold.add(0, 2.4, 0), Vfx.Sprite.RING, col, DisplayEntity.BillboardMode.FIXED, 0.3f, LENGTH + 10)};
        DisplayEntity pillar = Vfx.glow(w, top, Vfx.Sprite.PILLAR, col, 0.01f, LENGTH + 10);

        Scheduler.run(p, age -> {
            if (!p.isAlive()) {
                BUSY.remove(p.getUuid());
                if (offeringDisplay != null) offeringDisplay.discard();
                return true;
            }
            // hold the player in the air above the altar
            Vec3d at = hold.add(0, Math.min(1.0, age / 40.0) - 1.0 + Math.sin(age * 0.1) * 0.05, 0);
            if (age % 2 == 0 || p.getEntityPos().squaredDistanceTo(at) > 0.3) {
                p.networkHandler.requestTeleport(at.x, at.y, at.z, p.getYaw(), p.getPitch());
            }
            p.setVelocity(Vec3d.ZERO);
            p.fallDistance = 0;
            float f = age / (float) LENGTH;
            // the offering orbits you, faster and faster
            double a = age * (0.08 + f * 0.25);
            Vec3d orbit = hold.add(Math.cos(a) * 1.6, 0.6 + Math.sin(age * 0.15) * 0.3, Math.sin(a) * 1.6);
            if (offeringDisplay != null) offeringDisplay.refreshPositionAfterTeleport(orbit);
            Vfx.moveTo(item, orbit);
            if (age % 2 == 0) {
                for (int i = 0; i < rings.length; i++) {
                    float s = (i == 0 ? 3.2f : i == 1 ? 2.4f : 1.4f) * Math.min(1f, age / 15f) * (1 + f * 0.4f);
                    Vfx.scaleTo(rings[i], new Vector3f(s), new Quaternionf().rotateY(age * (i % 2 == 0 ? 0.06f : -0.09f) * (1 + f * 2)), 2);
                }
                Vfx.set(pillar, new Vector3f(0, 20, 0), new Quaternionf(), new Vector3f(0.4f + f * 2.4f, 40f, 0.4f + f * 2.4f), 2);
                Vfx.scaleTo(item, 0.6f + f * 1.2f, 2);
            }
            Fx.spiral(w, Fx.dust(col, 1.1f), top, 2.4 - f * 1.4, 3.5, 2, 18, age * 0.3);
            Fx.spiral(w, ParticleTypes.END_ROD, top, 2.0 - f * 1.2, 3.5, 2, 6, age * 0.3 + Math.PI);
            if (age % 4 == 0) Fx.sphereVel(w, Fx.dust(0xFFFFFF, 0.8f), hold.add(0, 0.5, 0), 3, 10, -0.15);
            if (age % 20 == 0) Fx.sound(w, top, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 1.5f, 0.6f + f);
            if (age >= LENGTH) {
                finish(p, w, hold, power, offering, tier);
                Vfx.kill(item);
                Vfx.kill(pillar);
                for (DisplayEntity d : rings) Vfx.kill(d);
                if (offeringDisplay != null) offeringDisplay.discard();
                BUSY.remove(p.getUuid());
                return true;
            }
            return false;
        });
    }

    private static void finish(ServerPlayerEntity p, ServerWorld w, Vec3d at, Power power, ItemStack offering, int tier) {
        boolean ok;
        if (offering.getItem() instanceof PowerCrystalItem crystal) {
            ok = PowerManager.learn(p, crystal.powerId());
        } else {
            if (!PowerData.get(p).selected().equals(power.id)) PowerManager.select(p, power.id);
            ok = PowerManager.upgrade(p, tier);
        }
        if (!ok) {
            p.giveItemStack(offering);
            return;
        }
        PowerManager.addMastery(p, power, 250);
        PowerManager.sync(p);
        Fx.sphereVel(w, Fx.dust(power.color, 2f), at.add(0, 1, 0), 0.4, 160, 0.8);
        Fx.p(w, ParticleTypes.TOTEM_OF_UNDYING, at.add(0, 1, 0), 150, 0.5, 0.8);
        Fx.sound(w, at, ModSounds.SUPERNOVA_BLAST, 1.5f, 1.4f);
        Net.shake(w, at, 1.5f, 20);
        p.sendMessage(Text.literal("The altar blesses ").withColor(0xFFD54F)
                .append(Text.literal(power.name).withColor(power.color))
                .append(Text.literal(": +250 Mastery!").withColor(0xFFD54F)), false);
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 60, 0));
        ModAdvancements.grant(p, "altar");
    }
}
