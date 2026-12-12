package dev.powerascension.power;

import dev.powerascension.PowerAscension;
import dev.powerascension.power.PowerTraits.Cond;
import dev.powerascension.power.PowerTraits.Eff;
import dev.powerascension.power.PowerTraits.Flag;
import dev.powerascension.power.PowerTraits.Passive;
import dev.powerascension.util.Fx;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Passive perks: only the selected power's passive is active. */
public final class Passives {

    private static final Identifier REACH_BLOCK = PowerAscension.id("passive_reach_block");
    private static final Identifier REACH_ENTITY = PowerAscension.id("passive_reach_entity");

    private Passives() {
    }

    public static Passive of(ServerPlayerEntity p) {
        PowerData d = PowerData.get(p);
        Power sel = Powers.get(d.selected());
        if (sel == null || !d.has(sel.id)) return null;
        return PowerTraits.of(sel).passive();
    }

    public static boolean has(ServerPlayerEntity p, Flag f) {
        Passive pa = of(p);
        return pa != null && pa.has(f);
    }

    private static boolean cond(ServerPlayerEntity p, Cond c) {
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        BlockPos below = p.getBlockPos().down();
        return switch (c) {
            case ALWAYS -> true;
            case IN_WATER -> p.isTouchingWater();
            case IN_RAIN -> w.hasRain(p.getBlockPos().up()) || p.isTouchingWater();
            case ON_SAND -> w.getBlockState(below).isIn(BlockTags.SAND) || w.getBlockState(p.getBlockPos()).isIn(BlockTags.SAND);
            case IN_SUN -> PowerTraits.Affinity.DAY.active(p);
            case AT_NIGHT -> w.isNight();
            case BURNING -> p.isOnFire();
            case SNEAKING -> p.isSneaking();
            case ON_GRASS -> {
                BlockState st = w.getBlockState(below);
                yield st.isOf(Blocks.GRASS_BLOCK) || st.isOf(Blocks.MOSS_BLOCK) || st.isOf(Blocks.PODZOL) || st.isIn(BlockTags.LEAVES);
            }
        };
    }

    public static void tick(MinecraftServer server, long now) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (!p.isAlive() || p.isSpectator()) continue;
            Passive pa = of(p);
            reach(p, pa != null && pa.has(Flag.REACH));
            if (pa == null) continue;
            try {
                tickPlayer(p, pa, now);
            } catch (Throwable t) {
                PowerAscension.LOG.warn("Passive {} failed", pa.name(), t);
            }
        }
    }

    private static void tickPlayer(ServerPlayerEntity p, Passive pa, long now) {
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        if (now % 10 == 0) {
            for (Eff e : pa.effects()) {
                if (!cond(p, e.cond())) continue;
                boolean nv = e.type() == StatusEffects.NIGHT_VISION;
                int dur = nv ? 260 : 60;
                StatusEffectInstance cur = p.getStatusEffect(e.type());
                if (cur != null && (cur.getAmplifier() > e.amp() || (cur.getAmplifier() == e.amp() && cur.getDuration() > (nv ? 220 : 30)))) continue;
                p.addStatusEffect(new StatusEffectInstance(e.type(), dur, e.amp(), true, false, true));
            }
        }
        if (pa.has(Flag.CLEANSE_POISON)) {
            if (p.hasStatusEffect(StatusEffects.POISON)) p.removeStatusEffect(StatusEffects.POISON);
            if (p.hasStatusEffect(StatusEffects.WITHER)) p.removeStatusEffect(StatusEffects.WITHER);
        }
        if (pa.has(Flag.FREEZE_IMMUNE) && p.getFrozenTicks() > 0) p.setFrozenTicks(0);
        if (pa.has(Flag.NO_FALL) && p.isOnGround()) p.fallDistance = 0;
        if (pa.has(Flag.SLOW_FALL_SNEAK) && p.isSneaking() && !p.isOnGround() && p.getVelocity().y < -0.08) {
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 10, 0, true, false, false));
            if (now % 3 == 0) Fx.p(w, ParticleTypes.END_ROD, p.getEntityPos(), 1, 0.3, 0.01);
        }
        if (pa.has(Flag.FROST_WALK) && p.isOnGround()) frostWalk(w, p);
        if (pa.has(Flag.MAGNET) && now % 2 == 0) magnet(w, p);
        if (pa.has(Flag.NO_HUNGER) && now % 40 == 0) {
            p.getHungerManager().setFoodLevel(20);
            p.getHungerManager().setSaturationLevel(Math.max(5f, p.getHungerManager().getSaturationLevel()));
        }
        if (pa.has(Flag.UNDEAD_IGNORE) && now % 10 == 0) {
            for (MobEntity m : w.getEntitiesByClass(MobEntity.class, Box.of(p.getEntityPos(), 48, 24, 48),
                    m -> m.getTarget() == p && m.getType().isIn(EntityTypeTags.UNDEAD) && m.getAttacker() != p && m.getMaxHealth() < 100)) {
                m.setTarget(null);
            }
        }
        if (pa.has(Flag.MOBS_FORGET) && now % 40 == 0) {
            for (MobEntity m : w.getEntitiesByClass(MobEntity.class, Box.of(p.getEntityPos(), 24, 12, 24),
                    m -> m.getTarget() == p && m instanceof Monster && m.getMaxHealth() < 100)) {
                if (Fx.random().nextInt(3) != 0) continue;
                m.setTarget(null);
                m.getNavigation().stop();
                Fx.p(w, ParticleTypes.WITCH, m.getEntityPos().add(0, m.getHeight() + 0.3, 0), 8, 0.3, 0.02);
            }
        }
        if (pa.has(Flag.PET_BUFF) && now % 20 == 0) {
            for (TameableEntity t : w.getEntitiesByClass(TameableEntity.class, Box.of(p.getEntityPos(), 32, 16, 32), t -> t.getOwner() == p)) {
                t.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 60, 0, true, true));
                t.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 60, 1, true, true));
                t.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 60, 0, true, true));
            }
        }
        if (pa.has(Flag.CROP_GROWTH) && now % 40 == 0) growCrops(w, p, "genesis".equals(PowerData.get(p).selected()) ? 24 : 10);
    }

    private static void frostWalk(ServerWorld w, ServerPlayerEntity p) {
        BlockPos base = p.getBlockPos().down();
        int r = 3;
        for (BlockPos bp : BlockPos.iterate(base.add(-r, 0, -r), base.add(r, 0, r))) {
            if (bp.getSquaredDistance(base) > r * r) continue;
            BlockState st = w.getBlockState(bp);
            if (st.isOf(Blocks.WATER) && st.getFluidState().isStill() && w.getBlockState(bp.up()).isAir()) {
                BlockPos pos = bp.toImmutable();
                w.setBlockState(pos, Blocks.FROSTED_ICE.getDefaultState());
                w.scheduleBlockTick(pos, Blocks.FROSTED_ICE, 60 + Fx.random().nextInt(60));
            }
        }
    }

    private static void magnet(ServerWorld w, ServerPlayerEntity p) {
        Vec3d to = p.getEntityPos().add(0, 0.6, 0);
        Box box = Box.of(to, 20, 12, 20);
        for (Entity e : w.getEntitiesByClass(Entity.class, box, e -> e instanceof ItemEntity || e instanceof ExperienceOrbEntity)) {
            Vec3d d = to.subtract(e.getEntityPos());
            double len = d.length();
            if (len < 0.8 || len > 10) continue;
            e.setVelocity(d.multiply(Math.min(0.45, 0.12 + 1.2 / len) / len));
            e.velocityDirty = true;
            if (Fx.random().nextInt(6) == 0) Fx.p(w, Fx.dust(0xC0C8D0, 0.7f), e.getEntityPos(), 1, 0.05, 0);
        }
    }

    private static void growCrops(ServerWorld w, ServerPlayerEntity p, int tries) {
        BlockPos c = p.getBlockPos();
        for (int i = 0; i < tries; i++) {
            BlockPos bp = c.add(Fx.random().nextInt(13) - 6, Fx.random().nextInt(5) - 2, Fx.random().nextInt(13) - 6);
            BlockState st = w.getBlockState(bp);
            if ((st.getBlock() instanceof CropBlock || st.isIn(BlockTags.SAPLINGS) || st.isOf(Blocks.SUGAR_CANE)
                    || st.isOf(Blocks.CACTUS) || st.isOf(Blocks.BAMBOO) || st.isOf(Blocks.SWEET_BERRY_BUSH)) && st.hasRandomTicks()) {
                st.randomTick(w, bp, w.getRandom());
                Fx.p(w, ParticleTypes.HAPPY_VILLAGER, Vec3d.ofCenter(bp), 2, 0.3, 0);
            }
        }
    }

    private static void reach(ServerPlayerEntity p, boolean on) {
        EntityAttributeInstance b = p.getAttributeInstance(EntityAttributes.BLOCK_INTERACTION_RANGE);
        EntityAttributeInstance e = p.getAttributeInstance(EntityAttributes.ENTITY_INTERACTION_RANGE);
        if (b == null || e == null) return;
        boolean has = b.getModifier(REACH_BLOCK) != null;
        if (on && !has) {
            b.addTemporaryModifier(new EntityAttributeModifier(REACH_BLOCK, 2.5, EntityAttributeModifier.Operation.ADD_VALUE));
            e.addTemporaryModifier(new EntityAttributeModifier(REACH_ENTITY, 1.0, EntityAttributeModifier.Operation.ADD_VALUE));
        } else if (!on && has) {
            b.removeModifier(REACH_BLOCK);
            e.removeModifier(REACH_ENTITY);
        }
    }

    // ------------------------------------------------------------------ damage hooks

    /** Return false to cancel damage to a player (no fall damage, lightning immunity, freezing). */
    public static boolean allowDamage(ServerPlayerEntity p, DamageSource source) {
        Passive pa = of(p);
        if (pa == null) return true;
        if (pa.has(Flag.NO_FALL) && source.isIn(DamageTypeTags.IS_FALL)) return false;
        if (pa.has(Flag.LIGHTNING_IMMUNE) && source.isIn(DamageTypeTags.IS_LIGHTNING)) return false;
        if (pa.has(Flag.FREEZE_IMMUNE) && source.isIn(DamageTypeTags.IS_FREEZING)) return false;
        return true;
    }

    /** After something was hurt: burning / poisonous body, life steal. */
    public static void afterDamage(LivingEntity victim, DamageSource source, float amount) {
        if (victim instanceof ServerPlayerEntity p && source.getAttacker() instanceof LivingEntity attacker && attacker != p) {
            Passive pa = of(p);
            if (pa != null) {
                if (pa.has(Flag.IGNITE_ATTACKERS)) attacker.setOnFireFor(5);
                if (pa.has(Flag.POISON_ATTACKERS)) attacker.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 100, 1));
            }
        }
        if (source.getAttacker() instanceof ServerPlayerEntity p && source.getSource() == p && victim != p) {
            Passive pa = of(p);
            if (pa != null && pa.has(Flag.LIFESTEAL) && amount > 0) {
                p.heal(amount * 0.3f);
                Fx.p((ServerWorld) p.getEntityWorld(), Fx.dust(0xC8102E, 1.0f), victim.getEntityPos().add(0, 1, 0), 6, 0.3, 0.05);
            }
        }
    }

    public static void afterDeath(LivingEntity victim, DamageSource source) {
        if (source.getAttacker() instanceof ServerPlayerEntity p && victim != p) {
            dev.powerascension.power.list.Minions.recordKill(p, victim, PowerManager.now());
            Passive pa = of(p);
            if (pa != null && pa.has(Flag.KILL_HEAL)) {
                p.heal(4f);
                Fx.line((ServerWorld) p.getEntityWorld(), ParticleTypes.SOUL, victim.getEntityPos().add(0, 1, 0), p.getEntityPos().add(0, 1, 0), 0.6, 1, 0.05);
            }
        }
    }

    /** Called when the client says the player double jumped. */
    public static void doubleJump(ServerPlayerEntity p) {
        if (!has(p, Flag.DOUBLE_JUMP)) return;
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        p.fallDistance = 0;
        Vec3d at = p.getEntityPos();
        Fx.ringOut(w, ParticleTypes.CLOUD, at, 0.3, 16, 0.15);
        Power sel = Powers.get(PowerData.get(p).selected());
        if (sel != null) Fx.ring(w, Fx.dust(sel.color, 1.2f), at, 0.8, 16, 0);
        Fx.sound(w, at, SoundEvents.ENTITY_BREEZE_JUMP, 0.8f, 1.2f);
    }
}
