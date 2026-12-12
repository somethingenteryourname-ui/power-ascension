package dev.powerascension.power;

import dev.powerascension.Config;
import dev.powerascension.mixin.CreeperAccessor;
import dev.powerascension.power.PowerTraits.Element;
import dev.powerascension.util.Fx;
import net.minecraft.block.AbstractCandleBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.Fertilizable;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Powers react with the world: fire melts snow and ice and lights campfires and candles, frost freezes water
 * and puts out fire, water puts out fire and turns lava to obsidian, lightning charges creepers,
 * and nature makes plants grow.
 */
public final class WorldReactions {

    private static final Map<LivingEntity, Long> LAST = new WeakHashMap<>();

    private WorldReactions() {
    }

    /** Around a point (where an ability was used). */
    public static void around(Ctx c, Vec3d at, int r) {
        if (!Config.get().worldReactions) return;
        Element el = PowerTraits.of(c.power()).element();
        apply(c.w(), el, BlockPos.ofFloored(at), r);
    }

    /** Where a power hit something. */
    public static void onHit(Ctx c, LivingEntity e) {
        if (!Config.get().worldReactions) return;
        long now = PowerManager.now();
        Long last = LAST.get(e);
        if (last != null && now - last < 10) return;
        LAST.put(e, now);
        Element el = PowerTraits.of(c.power()).element();
        if (el == Element.LIGHTNING && e instanceof CreeperEntity creeper && !creeper.isCharged()) {
            creeper.getDataTracker().set(CreeperAccessor.pa$charged(), true);
            Fx.p(c.w(), ParticleTypes.ELECTRIC_SPARK, creeper.getEntityPos().add(0, 1, 0), 30, 0.5, 0.3);
            Fx.sound(c.w(), creeper.getEntityPos(), SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, 1f, 1.6f);
        }
        if ((el == Element.WATER || el == Element.ICE) && e.isOnFire()) e.extinguish();
        apply(c.w(), el, e.getBlockPos(), 2);
    }

    private static void apply(ServerWorld w, Element el, BlockPos center, int r) {
        if (el != Element.FIRE && el != Element.ICE && el != Element.WATER && el != Element.NATURE && el != Element.LIGHT) return;
        int grown = 0;
        for (BlockPos bp : BlockPos.iterate(center.add(-r, -2, -r), center.add(r, 2, r))) {
            if (bp.getSquaredDistance(center) > r * r + 2) continue;
            BlockState st = w.getBlockState(bp);
            if (st.isAir()) continue;
            BlockPos pos = bp.toImmutable();
            switch (el) {
                case FIRE, LIGHT -> {
                    if (st.isOf(Blocks.SNOW) || st.isOf(Blocks.POWDER_SNOW)) {
                        w.setBlockState(pos, Blocks.AIR.getDefaultState());
                        steam(w, pos);
                    } else if (st.isOf(Blocks.ICE) || st.isOf(Blocks.FROSTED_ICE)) {
                        w.setBlockState(pos, Blocks.WATER.getDefaultState());
                        steam(w, pos);
                    } else if (el == Element.FIRE && (st.getBlock() instanceof CampfireBlock || st.getBlock() instanceof AbstractCandleBlock)
                            && st.contains(Properties.LIT) && !st.get(Properties.LIT)
                            && !(st.contains(Properties.WATERLOGGED) && st.get(Properties.WATERLOGGED))) {
                        w.setBlockState(pos, st.with(Properties.LIT, true));
                        Fx.p(w, ParticleTypes.FLAME, Vec3d.ofCenter(pos), 6, 0.2, 0.02);
                    }
                }
                case ICE -> {
                    if (st.isOf(Blocks.WATER) && st.getFluidState().isStill() && w.getBlockState(pos.up()).isAir()) {
                        w.setBlockState(pos, Blocks.FROSTED_ICE.getDefaultState());
                        w.scheduleBlockTick(pos, Blocks.FROSTED_ICE, 60 + Fx.random().nextInt(60));
                    } else if (st.isIn(BlockTags.FIRE)) {
                        w.setBlockState(pos, Blocks.AIR.getDefaultState());
                        steam(w, pos);
                    } else if (st.getFluidState().isOf(Fluids.LAVA) && st.isOf(Blocks.LAVA)) {
                        w.setBlockState(pos, (st.getFluidState().isStill() ? Blocks.OBSIDIAN : Blocks.COBBLESTONE).getDefaultState());
                        steam(w, pos);
                    }
                }
                case WATER -> {
                    if (st.isIn(BlockTags.FIRE)) {
                        w.setBlockState(pos, Blocks.AIR.getDefaultState());
                        steam(w, pos);
                    } else if (st.isOf(Blocks.LAVA)) {
                        w.setBlockState(pos, (st.getFluidState().isStill() ? Blocks.OBSIDIAN : Blocks.COBBLESTONE).getDefaultState());
                        steam(w, pos);
                    } else if ((st.getBlock() instanceof CampfireBlock || st.getBlock() instanceof AbstractCandleBlock)
                            && st.contains(Properties.LIT) && st.get(Properties.LIT)) {
                        w.setBlockState(pos, st.with(Properties.LIT, false));
                        steam(w, pos);
                    }
                }
                case NATURE -> {
                    if (grown < 6 && st.getBlock() instanceof Fertilizable f && !st.isOf(Blocks.GRASS_BLOCK)
                            && f.isFertilizable(w, pos, st) && Fx.random().nextInt(3) == 0) {
                        f.grow(w, w.getRandom(), pos, st);
                        grown++;
                        Fx.p(w, ParticleTypes.HAPPY_VILLAGER, Vec3d.ofCenter(pos), 6, 0.4, 0);
                    }
                }
                default -> {
                }
            }
        }
    }

    private static void steam(ServerWorld w, BlockPos pos) {
        Fx.p(w, ParticleTypes.CLOUD, Vec3d.ofCenter(pos), 3, 0.3, 0.03);
        if (Fx.random().nextInt(4) == 0) Fx.sound(w, Vec3d.ofCenter(pos), SoundEvents.BLOCK_FIRE_EXTINGUISH, 0.5f, 1.2f);
    }
}
