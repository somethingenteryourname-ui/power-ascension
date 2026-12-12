package dev.powerascension.net;

import dev.powerascension.PowerAscension;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Spend a skill point on a branch (delta 1), take one back (-1), or reset the whole tree (branch -1). */
public record SkillC2S(String powerId, int branch, int delta) implements CustomPayload {

    public static final CustomPayload.Id<SkillC2S> ID = new CustomPayload.Id<>(PowerAscension.id("skill"));

    public static final PacketCodec<RegistryByteBuf, SkillC2S> CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, SkillC2S::powerId, PacketCodecs.VAR_INT, SkillC2S::branch, PacketCodecs.VAR_INT, SkillC2S::delta, SkillC2S::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
