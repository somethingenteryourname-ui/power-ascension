package dev.powerascension;

import dev.powerascension.item.ModItems;
import dev.powerascension.net.Net;
import dev.powerascension.power.PowerData;
import dev.powerascension.power.PowerManager;
import dev.powerascension.power.Powers;
import dev.powerascension.util.Scheduler;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PowerAscension implements ModInitializer {

    public static final String MOD_ID = "powerascension";
    public static final Logger LOG = LoggerFactory.getLogger("Power Ascension");

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        Powers.init();
        PowerData.init();
        ModItems.init();
        Net.initCommon();
        Net.initServerReceivers();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                PowerCommands.register(dispatcher));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Scheduler.tick();
            PowerManager.tick(server);
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                PowerManager.onJoin(handler.getPlayer(), server));

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                PowerManager.onLeave(handler.getPlayer()));

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
                PowerManager.sync(newPlayer));

        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity player) {
                return !PowerManager.tryRebirth(player);
            }
            return true;
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            PowerManager.onServerStopping(server);
            Scheduler.clear();
        });

        LOG.info("Power Ascension loaded with {} powers.", Powers.all().size());
    }
}
