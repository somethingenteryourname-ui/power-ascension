package dev.powerascension.net;

import dev.powerascension.power.Passives;
import dev.powerascension.power.PowerManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

public final class Net {

    private Net() {
    }

    /** Payload types must be registered on both client and server. */
    public static void initCommon() {
        PayloadTypeRegistry.playC2S().register(UseAbilityC2S.ID, UseAbilityC2S.CODEC);
        PayloadTypeRegistry.playC2S().register(SelectPowerC2S.ID, SelectPowerC2S.CODEC);
        PayloadTypeRegistry.playC2S().register(ChooseStarterC2S.ID, ChooseStarterC2S.CODEC);
        PayloadTypeRegistry.playC2S().register(DoubleJumpC2S.ID, DoubleJumpC2S.CODEC);
        PayloadTypeRegistry.playC2S().register(SkillC2S.ID, SkillC2S.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncS2C.ID, SyncS2C.CODEC);
        PayloadTypeRegistry.playS2C().register(ShakeS2C.ID, ShakeS2C.CODEC);
    }

    public static void initServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(UseAbilityC2S.ID,
                (payload, context) -> PowerManager.use(context.player(), payload.slot(), payload.charge()));
        ServerPlayNetworking.registerGlobalReceiver(SelectPowerC2S.ID,
                (payload, context) -> PowerManager.select(context.player(), payload.powerId()));
        ServerPlayNetworking.registerGlobalReceiver(ChooseStarterC2S.ID,
                (payload, context) -> PowerManager.chooseStarter(context.player(), payload.powerId()));
        ServerPlayNetworking.registerGlobalReceiver(DoubleJumpC2S.ID,
                (payload, context) -> Passives.doubleJump(context.player()));
        ServerPlayNetworking.registerGlobalReceiver(SkillC2S.ID,
                (payload, context) -> PowerManager.spendSkill(context.player(), payload.powerId(), payload.branch(), payload.delta()));
    }

    /** Camera shake for everyone near a big blast. */
    public static void shake(ServerWorld w, Vec3d at, float strength, double radius) {
        for (ServerPlayerEntity p : w.getPlayers()) {
            double d = p.getEntityPos().distanceTo(at);
            if (d > radius) continue;
            float s = (float) (strength * (1.0 - d / radius * 0.7));
            if (s < 0.15f) continue;
            if (ServerPlayNetworking.canSend(p, ShakeS2C.ID)) {
                ServerPlayNetworking.send(p, new ShakeS2C(s, (int) (10 + strength * 6)));
            }
        }
    }
}
