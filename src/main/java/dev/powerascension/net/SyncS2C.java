package dev.powerascension.net;

import dev.powerascension.PowerAscension;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record SyncS2C(String data) implements CustomPayload {

    public static final CustomPayload.Id<SyncS2C> ID = new CustomPayload.Id<>(PowerAscension.id("sync"));

    public static final PacketCodec<RegistryByteBuf, SyncS2C> CODEC =
            PacketCodec.tuple(PacketCodecs.STRING, SyncS2C::data, SyncS2C::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
