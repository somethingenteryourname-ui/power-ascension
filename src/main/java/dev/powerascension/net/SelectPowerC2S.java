package dev.powerascension.net;

import dev.powerascension.PowerAscension;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record SelectPowerC2S(String powerId) implements CustomPayload {

    public static final CustomPayload.Id<SelectPowerC2S> ID = new CustomPayload.Id<>(PowerAscension.id("select_power"));

    public static final PacketCodec<RegistryByteBuf, SelectPowerC2S> CODEC =
            PacketCodec.tuple(PacketCodecs.STRING, SelectPowerC2S::powerId, SelectPowerC2S::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
