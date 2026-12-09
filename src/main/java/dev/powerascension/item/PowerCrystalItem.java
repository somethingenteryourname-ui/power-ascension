package dev.powerascension.item;

import dev.powerascension.power.PowerManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/** Right-click to absorb the power inside. */
public class PowerCrystalItem extends Item {

    private final String powerId;

    public PowerCrystalItem(Settings settings, String powerId) {
        super(settings);
        this.powerId = powerId;
    }

    public String powerId() {
        return powerId;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (user instanceof ServerPlayerEntity sp) {
            ItemStack stack = user.getStackInHand(hand);
            if (PowerManager.learn(sp, powerId)) {
                stack.decrementUnlessCreative(1, user);
                return ActionResult.SUCCESS_SERVER;
            }
            return ActionResult.FAIL;
        }
        return ActionResult.SUCCESS;
    }
}
