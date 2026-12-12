package dev.powerascension.item;

import dev.powerascension.power.PowerManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/** Right-click to raise your selected power by one level. Amplifier N takes a power from level N to N+1. */
public class AmplifierItem extends Item {

    private final int tier;

    public AmplifierItem(Settings settings, int tier) {
        super(settings);
        this.tier = tier;
    }

    public int tier() {
        return tier;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (user instanceof ServerPlayerEntity sp) {
            ItemStack stack = user.getStackInHand(hand);
            if (PowerManager.upgrade(sp, tier)) {
                stack.decrementUnlessCreative(1, user);
                return ActionResult.SUCCESS_SERVER;
            }
            return ActionResult.FAIL;
        }
        return ActionResult.SUCCESS;
    }
}
