package dev.powerascension.util;

import dev.powerascension.power.Ctx;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/** World-changing helpers shared by several powers: lightning, mining, wrecking. */
public final class World2 {

    private World2() {
    }

    /** Real lightning (sets fires, hurts things) or cosmetic lightning (just looks and sounds). */
    public static void lightning(Ctx c, Vec3d at, boolean cosmetic) {
        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(c.w(), SpawnReason.TRIGGERED);
        if (bolt == null) return;
        bolt.refreshPositionAfterTeleport(at);
        bolt.setCosmetic(cosmetic);
        if (!cosmetic) bolt.setChanneler(c.p());
        c.w().spawnEntity(bolt);
    }

    /** True for blocks powers must never touch: bedrock-like, containers/block entities, fluids, air. */
    public static boolean protectedBlock(Ctx c, BlockPos pos, BlockState state, float maxHardness) {
        if (state.isAir()) return true;
        if (state.hasBlockEntity()) return true;
        if (!state.getFluidState().isEmpty() && state.getBlock() == state.getFluidState().getBlockState().getBlock()) return true;
        float h = state.getHardness(c.w(), pos);
        return h < 0 || h > maxHardness;
    }

    /**
     * Mines a block like a tool would (uses your held item for Fortune / Silk Touch),
     * and puts the drops straight into your inventory. Returns true if mined.
     */
    public static boolean mineToInventory(Ctx c, BlockPos pos, float maxHardness) {
        BlockState state = c.w().getBlockState(pos);
        if (protectedBlock(c, pos, state, maxHardness)) return false;
        ItemStack tool = c.p().getMainHandStack();
        List<ItemStack> drops = Block.getDroppedStacks(state, c.w(), pos, null, c.p(), tool);
        c.w().syncWorldEvent(2001, pos, Block.getRawIdFromState(state));
        c.w().setBlockState(pos, Blocks.AIR.getDefaultState());
        state.onStacksDropped(c.w(), pos, tool, true);
        for (ItemStack s : drops) c.p().getInventory().offerOrDrop(s);
        return true;
    }

    /** Destroys a block with break particles. Drops items only if {@code drop}. */
    public static boolean wreck(Ctx c, BlockPos pos, float maxHardness, boolean drop) {
        BlockState state = c.w().getBlockState(pos);
        if (protectedBlock(c, pos, state, maxHardness)) return false;
        return c.w().breakBlock(pos, drop, c.p());
    }
}
