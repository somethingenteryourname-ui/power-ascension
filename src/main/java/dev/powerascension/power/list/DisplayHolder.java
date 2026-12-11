package dev.powerascension.power.list;

import dev.powerascension.fx.Vfx;
import dev.powerascension.power.Ctx;
import dev.powerascension.util.Bolt;
import dev.powerascension.util.Fx;
import dev.powerascension.util.Scheduler;
import dev.powerascension.util.Targets;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Bigger effects made of several moving 3D pieces (rifts, the firebird, thrown boulders...). */
final class DisplayHolder {

    private DisplayHolder() {
    }

    /** A small black hole: pulls, damages, then implodes. */
    static void rift(Ctx c, Vec3d at, int dur, int delay) {
        int color = 0x9D4EDD;
        DisplayEntity[] parts = new DisplayEntity[3];
        Scheduler.run(c.p(), age -> {
            if (age < delay) return false;
            int t = age - delay;
            if (t == 0) {
                parts[0] = Vfx.glow(c.w(), at, Vfx.Sprite.SHELL, 0x0A0010, 0.2f, dur + 6);
                parts[1] = Vfx.glow(c.w(), at, Vfx.Sprite.FLARE, color, 0.2f, dur + 6);
                parts[2] = Vfx.sprite(c.w(), at, Vfx.Sprite.RING, 0xFF4DF5, DisplayEntity.BillboardMode.FIXED, 0.2f, dur + 6);
                Vfx.next(c.p(), () -> {
                    Vfx.scaleTo(parts[0], 3.5f, 12);
                    Vfx.scaleTo(parts[1], 7f, 12);
                });
                Fx.sound(c.w(), at, SoundEvents.ENTITY_WARDEN_SONIC_CHARGE, 1.5f, 0.6f);
            }
            if (t % 2 == 0 && t > 0) {
                Quaternionf q = new Quaternionf().rotateXYZ(0.4f, t * 0.12f, 0.2f);
                Vfx.scaleTo(parts[2], new Vector3f(9f), q, 2);
            }
            Fx.sphereVel(c.w(), ParticleTypes.REVERSE_PORTAL, at, 5, 12, -0.35);
            for (Entity e : c.w().getOtherEntities(c.p(), Box.of(at, 24, 24, 24))) {
                boolean ok = (e instanceof LivingEntity le && Targets.isValid(le, c.p()) && !(e instanceof MerchantEntity)) || e instanceof ItemEntity;
                if (!ok) continue;
                Vec3d to = at.subtract(e.getEntityPos().add(0, e.getHeight() / 2, 0));
                double d = to.length();
                if (d > 12 || d < 0.3) continue;
                Targets.setVel(e, e.getVelocity().multiply(0.6).add(to.normalize().multiply(0.12 + 0.25 * (1 - d / 12))));
                if (t % 10 == 0 && d < 3 && e instanceof LivingEntity hurt) Targets.hit(c, hurt, c.dmg(6));
            }
            if (t < dur) return false;
            for (DisplayEntity d : parts) Vfx.kill(d);
            MythicPowers.flash(c, at, Vfx.Sprite.SHELL, color, 18f, 4, 2, 10);
            MythicPowers.ringWave(c, at, 0xFF4DF5, 30f, 10, new Quaternionf());
            for (LivingEntity e : Targets.enemies(c, at, 8)) Targets.hit(c, e, c.dmg(60));
            c.w().createExplosion(c.p(), at.x, at.y, at.z, 4.5f, World.ExplosionSourceType.TNT);
            Fx.sound(c.w(), at, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 2f, 0.6f);
            return true;
        });
    }

    /** A giant fiery bird that hunts enemies and explodes on each one it hits. */
    static void firebird(Ctx c) {
        int life = c.dur(240);
        Vec3d start = c.eye().add(c.look().multiply(2));
        DisplayEntity body = Vfx.glow(c.w(), start, Vfx.Sprite.FLARE, 0xFF6A00, 0.3f, life + 4);
        DisplayEntity core = Vfx.glow(c.w(), start, Vfx.Sprite.FLARE, 0xFFE08A, 0.3f, life + 4);
        DisplayEntity[] wings = {
                Vfx.sprite(c.w(), start, Vfx.Sprite.WING, 0xFF7A1F, DisplayEntity.BillboardMode.FIXED, 0.01f, life + 4),
                Vfx.sprite(c.w(), start, Vfx.Sprite.WING, 0xFF7A1F, DisplayEntity.BillboardMode.FIXED, 0.01f, life + 4)};
        Vfx.next(c.p(), () -> {
            Vfx.scaleTo(body, 4f, 6);
            Vfx.scaleTo(core, 1.8f, 6);
        });
        Vec3d[] pos = {start};
        Vec3d[] vel = {c.look().multiply(0.8)};
        int[] hits = {0};
        int maxHits = c.n(6, 1);
        Fx.sound(c.w(), start, SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 1.5f, 1.6f);
        Scheduler.run(c.p(), age -> {
            List<LivingEntity> foes = Targets.enemies(c, pos[0], 40);
            LivingEntity target = null;
            double best = Double.MAX_VALUE;
            for (LivingEntity f : foes) {
                double d = f.squaredDistanceTo(pos[0]);
                if (d < best) {
                    best = d;
                    target = f;
                }
            }
            Vec3d goal = target != null ? target.getEntityPos().add(0, target.getHeight() / 2, 0) : c.p().getEyePos().add(c.p().getRotationVector().multiply(6));
            Vec3d want = goal.subtract(pos[0]).normalize().multiply(1.0);
            vel[0] = vel[0].multiply(0.8).add(want.multiply(0.3));
            pos[0] = pos[0].add(vel[0]);
            Vfx.moveTo(body, pos[0]);
            Vfx.moveTo(core, pos[0]);
            double yaw = Math.atan2(-vel[0].x, vel[0].z);
            float flap = (float) (Math.sin(age * 0.5) * 0.5);
            for (int i = 0; i < 2; i++) {
                Vfx.moveTo(wings[i], pos[0]);
                Quaternionf q = new Quaternionf().rotateY((float) (i == 0 ? Math.PI - yaw : -yaw)).rotateZ(flap);
                Vfx.scaleTo(wings[i], new Vector3f(3.5f), q, 1);
            }
            Fx.p(c.w(), ParticleTypes.FLAME, pos[0], 8, 0.6, 0.05);
            Fx.p(c.w(), ParticleTypes.LAVA, pos[0], 1, 0.4, 0);
            if (target != null && pos[0].squaredDistanceTo(goal) < 4) {
                hits[0]++;
                MythicPowers.flash(c, pos[0], Vfx.Sprite.SHELL, 0xFF6A00, 9f, 3, 1, 8);
                for (LivingEntity e : Targets.enemies(c, pos[0], 4.5)) {
                    Targets.hit(c, e, c.dmg(30));
                    e.setOnFireFor(10);
                }
                Fx.sound(c.w(), pos[0], SoundEvents.ENTITY_GENERIC_EXPLODE, 1f, 1.2f);
                vel[0] = new Vec3d(Fx.rand(-1, 1), 1.0, Fx.rand(-1, 1));
            }
            boolean done = age >= life || hits[0] >= maxHits;
            if (done) {
                Vfx.kill(body);
                Vfx.kill(core);
                for (DisplayEntity w : wings) Vfx.kill(w);
                MythicPowers.flash(c, pos[0], Vfx.Sprite.FLARE, 0xFFB000, 6f, 2, 1, 8);
            }
            return done;
        });
    }

    /** Rip a boulder out of the ground, hold it up, then throw it. */
    static void boulder(Ctx c) {
        BlockState ground = c.w().getBlockState(c.p().getBlockPos().down());
        if (ground.isAir() || !ground.getFluidState().isEmpty() || ground.hasBlockEntity()) ground = Blocks.STONE.getDefaultState();
        BlockState rock = ground;
        float size = 2.2f;
        Vec3d above = c.pos().add(0, c.p().getHeight() + 1.6, 0);
        DisplayEntity d = Vfx.block(c.w(), c.pos(), rock, size, 80);
        Vfx.moveTo(d, above);
        MythicPowers.debris(c, c.pos(), 8, 0.8);
        Fx.sound(c.w(), c.pos(), SoundEvents.BLOCK_STONE_BREAK, 1.5f, 0.5f);
        Scheduler.repeat(c.p(), 12, age -> {
            Vfx.moveTo(d, c.p().getEntityPos().add(0, c.p().getHeight() + 1.6, 0));
            Vfx.blockTo(d, size, new Quaternionf().rotateXYZ(age * 0.1f, age * 0.05f, 0), 2);
        });
        Scheduler.later(c.p(), 12, () -> {
            Fx.sound(c.w(), c.p().getEntityPos(), SoundEvents.ENTITY_IRON_GOLEM_ATTACK, 1.5f, 0.5f);
            Vec3d start = c.p().getEntityPos().add(0, c.p().getHeight() + 1.6, 0);
            int[] spin = {0};
            Bolt.fire(c, start, c.p().getRotationVector(), 1.3, 40, 1.0,
                    at -> {
                        Vfx.moveTo(d, at);
                        if (spin[0]++ % 3 == 0) Vfx.blockTo(d, size, new Quaternionf().rotateXYZ(spin[0] * 0.2f, spin[0] * 0.1f, 0), 2);
                        Fx.p(c.w(), Fx.block(rock), at, 2, 0.6, 0.05);
                    },
                    (at, target) -> {
                        Vfx.kill(d);
                        for (LivingEntity e : Targets.enemies(c, at, c.r(3.5))) {
                            Targets.hit(c, e, c.dmg(30));
                            Targets.knockFrom(e, at, 1.5, 0.6);
                        }
                        if (target != null && !Targets.isEnemy(target, c.p())) Targets.hit(c, target, c.dmg(30));
                        MythicPowers.debris(c, at, 12, 1.0);
                        Fx.p(c.w(), Fx.block(rock), at, 120, 1.5, 0.4);
                        Fx.sound(c.w(), at, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.2f, 0.7f);
                        Fx.sound(c.w(), at, SoundEvents.BLOCK_ANVIL_LAND, 1.0f, 0.5f);
                    });
        });
    }

    static List<BlockPos> sphere(BlockPos center, int r) {
        List<BlockPos> out = new ArrayList<>();
        for (int x = -r; x <= r; x++) for (int y = -r; y <= r; y++) for (int z = -r; z <= r; z++) {
            if (x * x + y * y + z * z <= r * r + 1) out.add(center.add(x, y, z));
        }
        return out;
    }
}
