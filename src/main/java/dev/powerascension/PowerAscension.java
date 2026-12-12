package dev.powerascension;

import dev.powerascension.fx.FxItems;
import dev.powerascension.fx.Vfx;
import dev.powerascension.item.ModItems;
import dev.powerascension.sound.ModSounds;
import dev.powerascension.net.Net;
import dev.powerascension.power.Passives;
import dev.powerascension.power.PowerData;
import dev.powerascension.power.PowerManager;
import dev.powerascension.power.Powers;
import dev.powerascension.util.Scheduler;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.registry.tag.DamageTypeTags;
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
        Config.load();
        Powers.init();
        PowerData.init();
        ModItems.init();
        dev.powerascension.block.ModBlocks.init();
        FxItems.init();
        ModSounds.init();
        Net.initCommon();
        Net.initServerReceivers();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                PowerCommands.register(dispatcher));

        // ruined Ascension temples in the overworld
        net.minecraft.registry.Registry.register(net.minecraft.registry.Registries.FEATURE, id("ascension_temple"),
                new dev.powerascension.world.TempleFeature());
        net.fabricmc.fabric.api.biome.v1.BiomeModifications.addFeature(
                net.fabricmc.fabric.api.biome.v1.BiomeSelectors.foundInOverworld(),
                net.minecraft.world.gen.GenerationStep.Feature.SURFACE_STRUCTURES,
                net.minecraft.registry.RegistryKey.of(net.minecraft.registry.RegistryKeys.PLACED_FEATURE, id("ascension_temple")));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Scheduler.tick();
            Vfx.tick();
            PowerManager.tick(server);
            long now = PowerManager.now();
            dev.powerascension.mob.Awakened.tick(server, now);
            dev.powerascension.mob.FallenAscendant.tick(server, now);
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                PowerManager.onJoin(handler.getPlayer(), server));

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                PowerManager.onLeave(handler.getPlayer()));

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
                PowerManager.sync(newPlayer));

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayerEntity player)) return true;
            if (PowerManager.isBlastImmune(player) && (source.isIn(DamageTypeTags.IS_EXPLOSION) || source.isIn(DamageTypeTags.IS_FIRE)
                    || source.isIn(DamageTypeTags.IS_LIGHTNING))) return false;
            return Passives.allowDamage(player, source);
        });

        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damage, blocked) ->
                Passives.afterDamage(entity, source, damage));

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            Passives.afterDeath(entity, source);
            dev.powerascension.mob.Awakened.onDeath(entity, source);
            dev.powerascension.mob.FallenAscendant.onDeath(entity, source);
        });

        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity player) {
                return !PowerManager.tryRebirth(player);
            }
            return true;
        });

        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            Vfx.onEntityLoad(entity);
            dev.powerascension.mob.Awakened.onLoad(entity, world);
            dev.powerascension.mob.FallenAscendant.onLoad(entity);
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            PowerManager.onServerStopping(server);
            Scheduler.clear();
            Vfx.clearAll();
            dev.powerascension.mob.FallenAscendant.clear();
        });

        LOG.info("Power Ascension loaded with {} powers.", Powers.all().size());
    }
}
