package dev.powerascension.net;

import dev.powerascension.PowerAscension;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Use an ability. {@code charge} = how many ticks the key was held (0 = tap). */
public record UseAbilityC2S(int slot, int charge) implements CustomPayload {

    public static final CustomPayload.Id<UseAbilityC2S> ID = new CustomPayload.Id<>(PowerAscension.id("use_ability"));

    public static final PacketCodec<RegistryByteBuf, UseAbilityC2S> CODEC =
            PacketCodec.tuple(PacketCodecs.VAR_INT, UseAbilityC2S::slot, PacketCodecs.VAR_INT, UseAbilityC2S::charge, UseAbilityC2S::new);

    public UseAbilityC2S(int slot) {
        this(slot, 0);
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
