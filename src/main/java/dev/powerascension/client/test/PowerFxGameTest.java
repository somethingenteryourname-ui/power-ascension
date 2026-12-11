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

    @Override
    public void runTest(ClientGameTestContext ctx) {
        // keep the CI machine (software rendering) fast enough to load the world
        ctx.runOnClient(mc -> {
            mc.options.getViewDistance().setValue(5);
            mc.options.getSimulationDistance().setValue(5);
        });
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            sp.getServer().runCommand("time set noon");
            sp.getServer().runCommand("weather clear");
            sp.getServer().runCommand("gamemode creative @a");
            sp.getServer().runOnServer(server -> PowerManager.toggleNoCooldown(player(server)));
            grant(sp, "ember");
            ctx.waitTicks(5);
            ctx.setScreen(() -> null);
            place(sp, 0, 0, 10);
            ctx.waitTicks(10);
            ctx.setScreen(() -> null);
            ctx.waitTicks(2);

            // 0. probe: raw effect sprites in front of the camera + a vanilla item display to compare
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                ServerWorld w = (ServerWorld) p.getEntityWorld();
                Vec3d eye = p.getEyePos();
                Vfx.glow(w, eye.add(-3, 0, 7), Vfx.Sprite.FLARE, 0xFF3020, 3f, 400);
                Vfx.glow(w, eye.add(0, 0, 7), Vfx.Sprite.STAR, 0x40FFB0, 3f, 400);
                Vfx.glow(w, eye.add(3, 0, 7), Vfx.Sprite.SHELL, 0xFF40FF, 3f, 400);
                Vfx.sprite(w, eye.add(0, -1.4, 7), Vfx.Sprite.RING, 0x40C0FF, net.minecraft.entity.decoration.DisplayEntity.BillboardMode.FIXED, 4f, 400);
                Vfx.block(w, eye.add(-3, 2.2, 7), net.minecraft.block.Blocks.MAGMA_BLOCK.getDefaultState(), 1.5f, 400);
                server.getCommandManager().parseAndExecute(server.getCommandSource(),
                        String.format("summon item_display %.1f %.1f %.1f {item:{id:\"minecraft:diamond\"},transformation:{scale:[2f,2f,2f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f]}}",
                                eye.x + 3, eye.y + 2.2, eye.z + 7));
            });
            ctx.waitTicks(5);
            ctx.takeScreenshot("00_probe");
            sp.getServer().runOnServer(server -> Vfx.clearAll());
            sp.getServer().runCommand("kill @e[type=item_display]");

            // 1. Ascension
            grant(sp, "ascendant");
            place(sp, 0, 0, 10);
            ctx.waitTicks(3);
            use(sp, 0);
            view(ctx, Perspective.THIRD_PERSON_BACK);
            ctx.waitTicks(12);
            ctx.takeScreenshot("01_ascension_pillar");
            ctx.waitTicks(30);
            ctx.takeScreenshot("02_ascension_wings_back");
            view(ctx, Perspective.THIRD_PERSON_FRONT);
            ctx.waitTicks(4);
            ctx.takeScreenshot("03_ascension_wings_front");
            view(ctx, Perspective.FIRST_PERSON);

            // 2. Judgment on a few husks
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3;
                    server.getCommandManager().parseAndExecute(server.getCommandSource(),
                            String.format("summon husk %.1f %.1f %.1f {PersistenceRequired:1b}", p.getX() + Math.sin(a) * 9 + 0.5, p.getY(), p.getZ() + 9 + Math.cos(a) * 3));
                }
            });
            ctx.waitTicks(5);
            use(sp, 1);
            ctx.waitTicks(13);
            ctx.takeScreenshot("04_judgment_strike");
            ctx.waitTicks(10);
            ctx.takeScreenshot("05_judgment_after");
            ctx.waitTicks(25);
            ctx.takeScreenshot("06_judgment_loot");

            // 3. Star Aegis
            grant(sp, "supernova");
            place(sp, 160, 0, 10);
            sp.getClientWorld().waitForChunksRender();
            use(sp, 1);
            view(ctx, Perspective.THIRD_PERSON_BACK);
            ctx.waitTicks(20);
            ctx.takeScreenshot("07_star_aegis");
            view(ctx, Perspective.FIRST_PERSON);
            ctx.waitTicks(5);

            // 4. Earth Rend
            grant(sp, "cataclysm");
            place(sp, 320, 0, 20);
            sp.getClientWorld().waitForChunksRender();
            ctx.waitTicks(2);
            use(sp, 1);
            ctx.waitTicks(10);
            ctx.takeScreenshot("08_earth_rend");
            ctx.waitTicks(20);
            ctx.takeScreenshot("09_earth_rend_end");

            // 5. Meteor Storm
            place(sp, 480, 0, 8);
            sp.getClientWorld().waitForChunksRender();
            ctx.waitTicks(2);
            use(sp, 0);
            ctx.waitTicks(45);
            ctx.takeScreenshot("10_meteors");
            ctx.waitTicks(40);
            ctx.takeScreenshot("11_meteors_more");
            ctx.waitTicks(55);
            ctx.takeScreenshot("12_extinction");

            // 6. Supernova
            grant(sp, "supernova");
            place(sp, 640, 0, 5);
            sp.getClientWorld().waitForChunksRender();
            view(ctx, Perspective.THIRD_PERSON_BACK);
            use(sp, 0);
            ctx.waitTicks(30);
            ctx.takeScreenshot("13_supernova_charge");
            ctx.waitTicks(22);
            ctx.takeScreenshot("14_supernova_blast");
            ctx.waitTicks(8);
            ctx.takeScreenshot("15_supernova_shells");
            view(ctx, Perspective.FIRST_PERSON);
        }
    }
}
