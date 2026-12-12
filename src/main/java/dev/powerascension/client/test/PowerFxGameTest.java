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

            int x = 200;
            showcase(ctx, sp, x += 160, "ascendant", 0, Perspective.THIRD_PERSON_BACK, 4, "a1_ascension", 22, 60);
            showcase(ctx, sp, x += 160, "ascendant", 1, Perspective.FIRST_PERSON, 6, "a2_judgment", 26, 39, 47);
            showcase(ctx, sp, x += 160, "ascendant", 2, Perspective.THIRD_PERSON_BACK, 4, "a3_aegis", 15);
            showcase(ctx, sp, x += 160, "ascendant", 3, Perspective.FIRST_PERSON, 5, "a4_seraphs_wrath", 30, 60);
            shotPitch = 3;
            sp.getServer().runCommand("clear @a");
            beforeUse = "execute as @a at @s run fill ~-2 ~-3 ~27 ~2 ~-1 ~29 minecraft:diamond_ore"
                    + "|execute as @a at @s run fill ~-2 ~-3 ~30 ~2 ~-1 ~31 minecraft:iron_ore"
                    + "|execute as @a at @s run fill ~-2 ~-3 ~32 ~2 ~-1 ~32 minecraft:nether_gold_ore"
                    + "|execute as @a at @s run fill ~-2 ~-3 ~25 ~2 ~-1 ~26 minecraft:amethyst_block"
                    + "|execute as @a at @s run fill ~5 ~0 ~28 ~7 ~3 ~30 minecraft:oak_log"
                    + "|execute as @a at @s run fill ~-2 ~0 ~34 ~2 ~3 ~34 minecraft:birch_log";
            showcase(ctx, sp, x += 160, "ascendant", 4, Perspective.FIRST_PERSON, 3, "a5_rapture", 30, 56, 100);
            beforeUse = null;
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                java.util.Map<String, Integer> got = new java.util.TreeMap<>();
                for (int i = 0; i < p.getInventory().size(); i++) {
                    net.minecraft.item.ItemStack st = p.getInventory().getStack(i);
                    if (!st.isEmpty()) got.merge(net.minecraft.registry.Registries.ITEM.getId(st.getItem()).getPath(), st.getCount(), Integer::sum);
                }
                System.out.println("RAPTURE_TEST inventory=" + got);
                System.out.println("RAPTURE_TEST harvested=" + dev.powerascension.power.list.AscendantPower.LAST_HARVEST);
                int diamonds = got.getOrDefault("diamond", 0);
                int onGround = 0;
                for (net.minecraft.entity.ItemEntity it : ((ServerWorld) p.getEntityWorld()).getEntitiesByClass(net.minecraft.entity.ItemEntity.class,
                        p.getBoundingBox().expand(6), e -> true)) onGround += it.getStack().getCount();
                System.out.println("RAPTURE_TEST diamonds_in_inventory=" + diamonds + " items_left_at_feet=" + onGround);
            });
            shotPitch = 8;
            showcase(ctx, sp, x += 160, "blacksun", 0, Perspective.FIRST_PERSON, 4, "02_eclipse_beam", 15);
            showcase(ctx, sp, x += 160, "blacksun", 3, Perspective.FIRST_PERSON, 5, "03_black_sun_collapse", 40, 70);
            showcase(ctx, sp, x += 160, "leviathan", 2, Perspective.FIRST_PERSON, 5, "04_tsunami", 10);
            showcase(ctx, sp, x += 160, "leviathan", 3, Perspective.FIRST_PERSON, 6, "05_wrath_of_the_deep", 20);
            showcase(ctx, sp, x += 160, "stormlord", 3, Perspective.FIRST_PERSON, 6, "06_ragnarok", 30);
            showcase(ctx, sp, x += 160, "dragonheart", 3, Perspective.THIRD_PERSON_BACK, 4, "07_dragon_form", 30);
            showcase(ctx, sp, x += 160, "dragonheart", 0, Perspective.FIRST_PERSON, 4, "08_dragon_breath", 14);
            showcase(ctx, sp, x += 160, "absolutezero", 3, Perspective.FIRST_PERSON, 6, "09_absolute_zero", 12);
            showcase(ctx, sp, x += 160, "absolutezero", 0, Perspective.FIRST_PERSON, 4, "10_glacial_spike", 12);
            showcase(ctx, sp, x += 160, "nebula", 3, Perspective.FIRST_PERSON, 6, "11_big_bang", 30, 50);
            showcase(ctx, sp, x += 160, "reaper", 3, Perspective.FIRST_PERSON, 6, "12_deaths_door", 10);
            showcase(ctx, sp, x += 160, "genesis", 3, Perspective.FIRST_PERSON, 5, "13_world_tree", 30);
            showcase(ctx, sp, x += 160, "reality", 0, Perspective.FIRST_PERSON, 4, "14_reality_slash", 3);
            showcase(ctx, sp, x += 160, "phoenix", 3, Perspective.FIRST_PERSON, 4, "15_firebird", 15);
            showcase(ctx, sp, x += 160, "quake", 2, Perspective.FIRST_PERSON, 4, "16_stone_spikes", 8);
            showcase(ctx, sp, x += 160, "titan", 3, Perspective.THIRD_PERSON_BACK, 0, "17_colossus", 20);
        }
    }
}
