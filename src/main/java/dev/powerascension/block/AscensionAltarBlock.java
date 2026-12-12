package dev.powerascension.block;

import dev.powerascension.item.AmplifierItem;
import dev.powerascension.item.PowerCrystalItem;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * Ascension Altar: use an Amplifier or a Power Crystal on it for a ritual (a short cutscene) that
 * also blesses the power with bonus Mastery.
 */
public class AscensionAltarBlock extends Block {

    private static final VoxelShape SHAPE = VoxelShapes.union(
            Block.createCuboidShape(0, 0, 0, 16, 4, 16),
            Block.createCuboidShape(3, 4, 3, 13, 10, 13),
            Block.createCuboidShape(1, 10, 1, 15, 14, 15));

    public AscensionAltarBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player,
                                         Hand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof AmplifierItem) && !(stack.getItem() instanceof PowerCrystalItem)) {
            return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        }
        if (player instanceof ServerPlayerEntity sp) {
            return AltarRitual.start(sp, pos, stack) ? ActionResult.SUCCESS_SERVER : ActionResult.FAIL;
        }
        return ActionResult.SUCCESS;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (player instanceof ServerPlayerEntity sp) {
            sp.sendMessage(Text.literal("Ascension Altar: use an Amplifier or a Power Crystal on me for a ritual that also gives +250 Mastery.")
                    .withColor(0xFFD54F), true);
        }
        return ActionResult.SUCCESS;
    }
}
