package dev.powerascension.client;

import dev.powerascension.PowerAscension;
import dev.powerascension.net.ChooseStarterC2S;
import dev.powerascension.net.SelectPowerC2S;
import dev.powerascension.net.SyncS2C;
import dev.powerascension.net.UseAbilityC2S;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class PowerAscensionClient implements ClientModInitializer {

    private static final KeyBinding.Category CATEGORY = KeyBinding.Category.create(PowerAscension.id("powers"));

    public static KeyBinding primaryKey;
    public static KeyBinding secondaryKey;
    public static KeyBinding thirdKey;
    public static KeyBinding ultimateKey;
    public static KeyBinding fifthKey;
    public static KeyBinding cycleKey;
    public static KeyBinding menuKey;

    private static boolean starterPromptShown;

    @Override
    public void onInitializeClient() {
        primaryKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.powerascension.primary", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY));
        secondaryKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.powerascension.secondary", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY));
        thirdKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.powerascension.third", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORY));
        ultimateKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.powerascension.ultimate", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORY));
        fifthKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.powerascension.fifth", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_X, CATEGORY));
        cycleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.powerascension.cycle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.powerascension.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, CATEGORY));

        ClientPlayNetworking.registerGlobalReceiver(SyncS2C.ID, (payload, context) -> {
            ClientPowers.apply(payload.data());
            MinecraftClient client = context.client();
            if (!ClientPowers.starterChosen && !starterPromptShown && client.currentScreen == null) {
                starterPromptShown = true;
                client.setScreen(new StarterScreen());
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ClientPowers.reset();
            starterPromptShown = false;
        });

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);

        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, PowerAscension.id("power_hud"), PowerHud::render);
    }

    private void onTick(MinecraftClient client) {
        ClientPowers.tick();
        if (client.player == null) return;

        while (primaryKey.wasPressed()) ClientPlayNetworking.send(new UseAbilityC2S(0));
        while (secondaryKey.wasPressed()) ClientPlayNetworking.send(new UseAbilityC2S(1));
        while (thirdKey.wasPressed()) ClientPlayNetworking.send(new UseAbilityC2S(2));
        while (ultimateKey.wasPressed()) ClientPlayNetworking.send(new UseAbilityC2S(3));
        while (fifthKey.wasPressed()) ClientPlayNetworking.send(new UseAbilityC2S(4));
        while (cycleKey.wasPressed()) {
            String next = ClientPowers.next(client.player.isSneaking() ? -1 : 1);
            if (next != null && !next.equals(ClientPowers.selected)) {
                ClientPowers.selected = next;
                ClientPlayNetworking.send(new SelectPowerC2S(next));
            }
        }
        while (menuKey.wasPressed()) {
            if (client.currentScreen == null) {
                client.setScreen(ClientPowers.starterChosen ? new PowerMenuScreen() : new StarterScreen());
            }
        }
    }

    public static KeyBinding slotKey(int slot) {
        return switch (slot) {
            case 0 -> primaryKey;
            case 1 -> secondaryKey;
            case 2 -> thirdKey;
            case 3 -> ultimateKey;
            default -> fifthKey;
        };
    }

    static void chooseStarter(String id) {
        ClientPlayNetworking.send(new ChooseStarterC2S(id));
    }

    static void select(String id) {
        ClientPowers.selected = id;
        ClientPlayNetworking.send(new SelectPowerC2S(id));
    }
}
