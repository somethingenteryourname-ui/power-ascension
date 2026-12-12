package dev.powerascension.item;

import dev.powerascension.mob.FallenAscendant;
import dev.powerascension.util.Targets;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Right-click at night (or any time in the Nether / End) to summon the Fallen Ascendant. */
public class FallenSigilItem extends Item {

    public FallenSigilItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (!(user instanceof ServerPlayerEntity sp) || !(world instanceof ServerWorld w)) return ActionResult.SUCCESS;
        if (world.getRegistryKey() == World.OVERWORLD && !world.isNight()) {
            sp.sendMessage(Text.literal("The Fallen Ascendant only answers at night.").formatted(Formatting.DARK_PURPLE), true);
            return ActionResult.FAIL;
        }
        Vec3d look = sp.getRotationVector().multiply(1, 0, 1);
        if (look.lengthSquared() < 1e-4) look = new Vec3d(0, 0, 1);
        Vec3d at = Targets.ground(w, sp.getEntityPos().add(look.normalize().multiply(7)));
        ItemStack stack = user.getStackInHand(hand);
        stack.decrementUnlessCreative(1, user);
        FallenAscendant.summon(sp, at);
        return ActionResult.SUCCESS_SERVER;
    }
}
