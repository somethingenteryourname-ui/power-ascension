package dev.powerascension.net;

import dev.powerascension.power.PowerManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class Net {

    private Net() {
    }

    /** Payload types must be registered on both client and server. */
    public static void initCommon() {
        PayloadTypeRegistry.playC2S().register(UseAbilityC2S.ID, UseAbilityC2S.CODEC);
        PayloadTypeRegistry.playC2S().register(SelectPowerC2S.ID, SelectPowerC2S.CODEC);
        PayloadTypeRegistry.playC2S().register(ChooseStarterC2S.ID, ChooseStarterC2S.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncS2C.ID, SyncS2C.CODEC);
    }

    public static void initServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(UseAbilityC2S.ID,
                (payload, context) -> PowerManager.use(context.player(), payload.slot()));
        ServerPlayNetworking.registerGlobalReceiver(SelectPowerC2S.ID,
                (payload, context) -> PowerManager.select(context.player(), payload.powerId()));
        ServerPlayNetworking.registerGlobalReceiver(ChooseStarterC2S.ID,
                (payload, context) -> PowerManager.chooseStarter(context.player(), payload.powerId()));
    }
}
