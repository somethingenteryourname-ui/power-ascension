package dev.powerascension.net;

import dev.powerascension.PowerAscension;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record ChooseStarterC2S(String powerId) implements CustomPayload {

    public static final CustomPayload.Id<ChooseStarterC2S> ID = new CustomPayload.Id<>(PowerAscension.id("choose_starter"));

    public static final PacketCodec<RegistryByteBuf, ChooseStarterC2S> CODEC =
            PacketCodec.tuple(PacketCodecs.STRING, ChooseStarterC2S::powerId, ChooseStarterC2S::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
