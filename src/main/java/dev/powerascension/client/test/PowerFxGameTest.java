package dev.powerascension.client.test;

import dev.powerascension.fx.Vfx;
import dev.powerascension.power.PowerData;
import dev.powerascension.power.PowerManager;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.option.Perspective;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

/**
 * Automated visual check, only run by the GitHub "visual test" job (never in normal play).
 * Uses each Mythic ability in a real game and takes screenshots.
 */
public class PowerFxGameTest implements FabricClientGameTest {

    private static ServerPlayerEntity player(MinecraftServer server) {
        return server.getPlayerManager().getPlayerList().get(0);
    }

    private static void grant(TestSingleplayerContext sp, String power) {
        sp.getServer().runOnServer(server -> {
            ServerPlayerEntity p = player(server);
            PowerData.set(p, PowerData.get(p).withLevel(power, 1).withSelected(power).withStarterChosen());
            PowerManager.sync(p);
        });
    }

    private static void use(TestSingleplayerContext sp, int slot) {
        sp.getServer().runOnServer(server -> PowerManager.use(player(server), slot));
    }

    private static void view(ClientGameTestContext ctx, Perspective perspective) {
        ctx.runOnClient(mc -> mc.options.setPerspective(perspective));
    }

    /** Moves the player to fresh, untouched ground at x = {@code x}. */
    private static void place(TestSingleplayerContext sp, int x, float yaw, float pitch) {
        sp.getServer().runOnServer(server -> {
            ServerPlayerEntity p = player(server);
            ServerWorld w = (ServerWorld) p.getEntityWorld();
            w.getChunk(x >> 4, 0);
            int y = w.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING, x, 0);
            p.teleport(w, x + 0.5, y, 0.5, java.util.Set.of(), yaw, pitch, false);
        });
    }

    private static void husks(TestSingleplayerContext sp, int count, double dist) {
        sp.getServer().runOnServer(server -> {
            ServerPlayerEntity p = player(server);
            for (int i = 0; i < count; i++) {
                double a = (i - (count - 1) / 2.0) * 0.35;
                server.getCommandManager().parseAndExecute(server.getCommandSource(),
                        String.format("summon husk %.1f %.1f %.1f {PersistenceRequired:1b}", p.getX() + Math.sin(a) * dist, p.getY(), p.getZ() + Math.cos(a) * dist));
            }
        });
    }

    private static void grantLevel(TestSingleplayerContext sp, String power, int level, int mastery) {
        sp.getServer().runOnServer(server -> {
            ServerPlayerEntity p = player(server);
            PowerData d = PowerData.get(p).withLevel(power, level).withSelected(power).withStarterChosen()
                    .withMasteryXp(power, dev.powerascension.power.Mastery.totalFor(mastery));
            PowerData.set(p, d);
            PowerManager.sync(p);
        });
    }

    /** Fresh ground, a power at max level, some husks, use one ability, then take screenshots at the given delays. */
    private static float shotPitch = 8;
    private static String beforeUse = null;

    private static void showcase(ClientGameTestContext ctx, TestSingleplayerContext sp, int x, String power, int slot,
                                 Perspective view, int husks, String name, int... shots) {
        // start each showcase clean: stop effects still running from the last one
        sp.getServer().runOnServer(server -> {
            dev.powerascension.util.Scheduler.clear();
            dev.powerascension.fx.Vfx.clearAll();
        });
        grantLevel(sp, power, 5, 0);
        place(sp, x, 0, shotPitch);
        sp.getClientWorld().waitForChunksRender();
        if (husks > 0) husks(sp, husks, 12);
        view(ctx, view);
        ctx.waitTicks(4);
        if (beforeUse != null) for (String cmd : beforeUse.split("\\|")) sp.getServer().runCommand(cmd.trim());
        use(sp, slot);
        int waited = 0;
        for (int i = 0; i < shots.length; i++) {
            ctx.waitTicks(Math.max(1, shots[i] - waited));
            waited = shots[i];
            ctx.takeScreenshot(name + "_" + shots[i]);
        }
        sp.getServer().runCommand("kill @e[type=husk]");
        view(ctx, Perspective.FIRST_PERSON);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        ctx.runOnClient(mc -> {
            mc.options.getViewDistance().setValue(5);
            mc.options.getSimulationDistance().setValue(5);
        });
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            sp.getServer().runCommand("time set noon");
            sp.getServer().runCommand("weather clear");
            sp.getServer().runCommand("gamemode creative @a");
            grant(sp, "ember");
            ctx.waitTicks(5);
            ctx.setScreen(() -> null);
            sp.getServer().runOnServer(server -> PowerManager.toggleNoCooldown(player(server)));
            place(sp, 0, 0, 8);
            ctx.waitTicks(10);
            ctx.setScreen(() -> null);

            // HUD with four abilities + mastery, and the powers menu
            grantLevel(sp, "blacksun", 5, 23);
            grantLevel(sp, "stormlord", 2, 3);
            grantLevel(sp, "nebula", 5, 50);
            grantLevel(sp, "ascendant", 5, 12);
            ctx.waitTicks(5);
            ctx.takeScreenshot("00_hud");
            ctx.setScreen(() -> new dev.powerascension.client.PowerMenuScreen());
            ctx.waitTicks(3);
            ctx.takeScreenshot("01_menu");
            ctx.setScreen(() -> null);

            // settings + skill tree screens
            ctx.setScreen(() -> new dev.powerascension.client.ConfigScreen(null));
            ctx.waitTicks(3);
            ctx.takeScreenshot("01b_settings");
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                PowerData.set(p, PowerData.get(p).withSkills("nebula", new int[]{12, 25, 8}));
                PowerManager.sync(p);
            });
            ctx.waitTicks(3);
            ctx.setScreen(() -> new dev.powerascension.client.SkillTreeScreen(null, "nebula"));
            ctx.waitTicks(3);
            ctx.takeScreenshot("01c_skill_tree");
            ctx.setScreen(() -> null);

            int x = 200;
            // the ten new powers
            showcase(ctx, sp, x += 160, "mirage", 0, Perspective.THIRD_PERSON_BACK, 4, "n01_mirror_image", 20);
            showcase(ctx, sp, x += 160, "mirage", 3, Perspective.FIRST_PERSON, 6, "n02_hall_of_mirrors", 40);
            showcase(ctx, sp, x += 160, "sandstorm", 3, Perspective.THIRD_PERSON_BACK, 6, "n03_desert_storm", 30);
            showcase(ctx, sp, x += 160, "architect", 0, Perspective.FIRST_PERSON, 3, "n04_raise_wall", 10);
            showcase(ctx, sp, x += 160, "architect", 3, Perspective.THIRD_PERSON_BACK, 6, "n05_fortress", 30);
            showcase(ctx, sp, x += 160, "beastmaster", 0, Perspective.FIRST_PERSON, 4, "n06_spirit_wolves", 30);
            showcase(ctx, sp, x += 160, "beastmaster", 3, Perspective.THIRD_PERSON_BACK, 6, "n07_spirit_steed", 18);
            showcase(ctx, sp, x += 160, "crystal", 3, Perspective.FIRST_PERSON, 6, "n08_geode_burst", 20);
            showcase(ctx, sp, x += 160, "necromancer", 3, Perspective.THIRD_PERSON_BACK, 6, "n09_army_of_the_dead", 40);
            showcase(ctx, sp, x += 160, "puppeteer", 3, Perspective.FIRST_PERSON, 6, "n10_grand_performance", 20);
            showcase(ctx, sp, x += 160, "lunar", 3, Perspective.FIRST_PERSON, 5, "n11_falling_moon", 30, 54);
            showcase(ctx, sp, x += 160, "forge", 3, Perspective.THIRD_PERSON_BACK, 5, "n12_mech_suit", 35);
            showcase(ctx, sp, x += 160, "constellation", 0, Perspective.FIRST_PERSON, 6, "n13_star_link", 22);
            showcase(ctx, sp, x += 160, "constellation", 2, Perspective.THIRD_PERSON_BACK, 6, "n14_celestial_sigil", 40);
            showcase(ctx, sp, x += 160, "constellation", 3, Perspective.FIRST_PERSON, 6, "n15_night_sky_falls", 45, 90);

            // a charged critical ability + an elemental combo (Frost marks, Tempest shatters)
            place(sp, x += 160, 0, 8);
            husks(sp, 4, 6);
            ctx.waitTicks(5);
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                PowerData d = PowerData.get(p).withLevel("frost", 5).withLevel("tempest", 5).withSelected("frost")
                        .withMasteryXp("frost", dev.powerascension.power.Mastery.totalFor(30)).withSkills("frost", new int[]{25, 0, 0});
                PowerData.set(p, d);
                PowerManager.use(p, 1, 40);
            });
            ctx.waitTicks(12);
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                PowerManager.select(p, "tempest");
                PowerManager.resetCooldowns(p);
                PowerManager.use(p, 2, 0);
            });
            ctx.waitTicks(6);
            ctx.takeScreenshot("c01_combo");
            sp.getServer().runOnServer(server -> System.out.println("COMBO_TEST advancement="
                    + player(server).getAdvancementTracker().getProgress(server.getAdvancementLoader().get(
                    dev.powerascension.PowerAscension.id("combo"))).isDone()));

            // world reactions: fire melts snow and lights campfires
            place(sp, x += 160, 0, 30);
            sp.getServer().runCommand("execute as @a at @s run fill ~-3 ~ ~2 ~3 ~ ~6 minecraft:snow");
            sp.getServer().runCommand("execute as @a at @s run setblock ~ ~ ~3 minecraft:campfire[lit=false]");
            ctx.waitTicks(3);
            grantLevel(sp, "inferno", 5, 0);
            use(sp, 0);
            ctx.waitTicks(20);
            ctx.takeScreenshot("c02_world_reaction");

            // Awakened mobs and a Temple Guardian
            place(sp, x += 160, 0, 10);
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                ServerWorld w = (ServerWorld) p.getEntityWorld();
                dev.powerascension.mob.Awakened.Kind[] kinds = dev.powerascension.mob.Awakened.Kind.values();
                for (int i = 0; i < kinds.length; i++) {
                    var z = net.minecraft.entity.EntityType.ZOMBIE.create(w, net.minecraft.entity.SpawnReason.COMMAND);
                    if (z == null) continue;
                    z.refreshPositionAndAngles(p.getX() - 4 + i * 2, p.getY(), p.getZ() + 7, 180, 0);
                    z.setPersistent();
                    z.setAiDisabled(true);
                    w.spawnEntity(z);
                    dev.powerascension.mob.Awakened.awaken(z, kinds[i], false);
                }
                server.getCommandManager().parseAndExecute(server.getCommandSource(), String.format(
                        "summon wither_skeleton %.1f %.1f %.1f {Tags:[\"pa_guardian\"],NoAI:1b}", p.getX(), p.getY(), p.getZ() + 11));
            });
            ctx.waitTicks(20);
            ctx.takeScreenshot("m01_awakened");

            // a ruined temple
            place(sp, x += 160, 0, 25);
            sp.getServer().runCommand("execute as @a at @s run fill ~-8 ~-1 ~6 ~8 ~-1 ~22 minecraft:grass_block");
            sp.getServer().runCommand("execute as @a at @s run fill ~-8 ~ ~6 ~8 ~12 ~22 minecraft:air");
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                ServerWorld w = (ServerWorld) p.getEntityWorld();
                var cf = w.getRegistryManager().getOrThrow(net.minecraft.registry.RegistryKeys.CONFIGURED_FEATURE)
                        .get(dev.powerascension.PowerAscension.id("ascension_temple"));
                boolean ok = cf != null && cf.generate(w, w.getChunkManager().getChunkGenerator(), w.getRandom(), p.getBlockPos().add(0, 0, 14));
                System.out.println("TEMPLE_TEST placed=" + ok + " feature=" + (cf != null));
            });
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                p.teleport((ServerWorld) p.getEntityWorld(), p.getX(), p.getY() + 9, p.getZ() + 3, java.util.Set.of(), 0, 40, false);
            });
            ctx.waitTicks(20);
            ctx.takeScreenshot("m02_temple");

            // the altar ritual
            place(sp, x += 160, 0, 15);
            sp.getServer().runCommand("execute as @a at @s run setblock ~ ~ ~4 powerascension:ascension_altar");
            grantLevel(sp, "solar", 1, 0);
            view(ctx, Perspective.THIRD_PERSON_BACK);
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                net.minecraft.util.math.BlockPos altar = p.getBlockPos().add(0, 0, 4);
                net.minecraft.item.ItemStack amp = new net.minecraft.item.ItemStack(dev.powerascension.item.ModItems.AMPLIFIERS[1]);
                dev.powerascension.block.AltarRitual.start(p, altar, amp);
            });
            ctx.waitTicks(55);
            ctx.takeScreenshot("m03_altar_ritual");
            ctx.waitTicks(55);
            ctx.takeScreenshot("m04_altar_done");
            sp.getServer().runOnServer(server -> System.out.println("ALTAR_TEST solar_level=" + PowerData.get(player(server)).level("solar")
                    + " mastery_xp=" + PowerData.get(player(server)).masteryXp("solar")));

            // the boss
            place(sp, x += 160, 0, 5);
            view(ctx, Perspective.FIRST_PERSON);
            sp.getServer().runCommand("time set night");
            sp.getServer().runCommand("gamemode survival @a");
            sp.getServer().runCommand("effect give @a minecraft:resistance 120 255 true");
            sp.getServer().runCommand("effect give @a minecraft:instant_health 1 10 true");
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                dev.powerascension.mob.FallenAscendant.summon(p, p.getEntityPos().add(0, 0, 9));
            });
            ctx.waitTicks(40);
            ctx.takeScreenshot("b01_boss_summon");
            ctx.waitTicks(60);
            ctx.takeScreenshot("b02_boss");
            ctx.waitTicks(80);
            ctx.takeScreenshot("b03_boss_attack");
            sp.getServer().runCommand("kill @e[tag=pa_fallen_ascendant]");
            ctx.waitTicks(10);
            ctx.takeScreenshot("b04_boss_defeated");
            sp.getServer().runCommand("gamemode creative @a");
        }
    }
}
