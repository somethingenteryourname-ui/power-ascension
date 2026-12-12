package dev.powerascension.mixin;

import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.mob.CreeperEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lightning powers charge creepers. */
@Mixin(CreeperEntity.class)
public interface CreeperAccessor {

    @Accessor("CHARGED")
    static TrackedData<Boolean> pa$charged() {
        throw new AssertionError();
    }
}
