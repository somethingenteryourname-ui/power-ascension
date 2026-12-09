package dev.powerascension.net;

import dev.powerascension.PowerAscension;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record UseAbilityC2S(int slot) implements CustomPayload {

    public static final CustomPayload.Id<UseAbilityC2S> ID = new CustomPayload.Id<>(PowerAscension.id("use_ability"));

    public static final PacketCodec<RegistryByteBuf, UseAbilityC2S> CODEC =
            PacketCodec.tuple(PacketCodecs.VAR_INT, UseAbilityC2S::slot, UseAbilityC2S::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
