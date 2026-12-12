package dev.powerascension.client;

import dev.powerascension.Config;
import dev.powerascension.PowerAscension;
import dev.powerascension.net.ChooseStarterC2S;
import dev.powerascension.net.DoubleJumpC2S;
import dev.powerascension.net.SelectPowerC2S;
import dev.powerascension.net.ShakeS2C;
import dev.powerascension.net.SyncS2C;
import dev.powerascension.net.UseAbilityC2S;
import dev.powerascension.power.Mastery;
import dev.powerascension.power.Power;
import dev.powerascension.power.PowerTraits;
import dev.powerascension.power.Skills;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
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

    /** Ticks each ability key has been held (hold to charge). */
    private static final int[] HOLD = new int[Power.SLOTS];
    public static final int FULL_CHARGE = 40;
    /** The slot being charged right now, or -1. */
    public static int chargingSlot = -1;
    public static int chargingTicks = 0;

    private static boolean jumpWasDown;
    private static boolean usedDoubleJump;
    private static int airTicks;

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
        ClientPlayNetworking.registerGlobalReceiver(ShakeS2C.ID, (payload, context) -> CameraShake.start(payload.strength(), payload.ticks()));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ClientPowers.reset();
            starterPromptShown = false;
        });

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);

        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, PowerAscension.id("power_hud"), PowerHud::render);
    }

    private void onTick(MinecraftClient client) {
        ClientPowers.tick();
        CameraShake.tick();
        if (client.player == null) {
            chargingSlot = -1;
            return;
        }
        ClientPlayerEntity player = client.player;

        // ---- ability keys: tap to use, hold to charge (up to 2 seconds)
        Power power = ClientPowers.selectedPower();
        ClientPowers.Entry entry = power == null ? null : ClientPowers.OWNED.get(power.id);
        chargingSlot = -1;
        for (int slot = 0; slot < Power.SLOTS; slot++) {
            KeyBinding key = slotKey(slot);
            int clicks = 0;
            while (key.wasPressed()) clicks++;
            boolean down = key.isPressed() && client.currentScreen == null;
            boolean canCharge = Config.get().holdToCharge && power != null && entry != null && power.has(slot)
                    && Power.unlocked(slot, entry.level) && entry.rem[slot] <= 0;
            if (!canCharge) {
                if (clicks > 0) ClientPlayNetworking.send(new UseAbilityC2S(slot, 0));
                HOLD[slot] = 0;
                continue;
            }
            if (down) {
                HOLD[slot]++;
                chargingSlot = slot;
                chargingTicks = HOLD[slot];
                chargeEffects(client, power, entry, slot, HOLD[slot]);
            } else if (HOLD[slot] > 0) {
                ClientPlayNetworking.send(new UseAbilityC2S(slot, Math.min(FULL_CHARGE, HOLD[slot])));
                HOLD[slot] = 0;
            } else if (clicks > 0) {
                ClientPlayNetworking.send(new UseAbilityC2S(slot, 0));
            }
        }

        while (cycleKey.wasPressed()) {
            String next = ClientPowers.next(player.isSneaking() ? -1 : 1);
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

        // ---- double jump passive
        boolean jumpDown = client.options.jumpKey.isPressed() && client.currentScreen == null;
        if (player.isOnGround() || player.isClimbing() || player.isTouchingWater()) {
            usedDoubleJump = false;
            airTicks = 0;
        } else {
            airTicks++;
        }
        if (jumpDown && !jumpWasDown && !player.isOnGround() && !usedDoubleJump && airTicks > 2
                && !player.getAbilities().flying && power != null
                && PowerTraits.of(power).passive().has(PowerTraits.Flag.DOUBLE_JUMP)) {
            usedDoubleJump = true;
            Vec3d v = player.getVelocity();
            Vec3d look = player.getRotationVector();
            Vec3d flat = new Vec3d(look.x, 0, look.z);
            if (flat.lengthSquared() > 1e-4) flat = flat.normalize();
            player.setVelocity(v.x * 0.6 + flat.x * 0.35, 0.62, v.z * 0.6 + flat.z * 0.35);
            player.fallDistance = 0;
            ClientPlayNetworking.send(DoubleJumpC2S.INSTANCE);
        }
        jumpWasDown = jumpDown;

        ClientAuras.tick(client);
    }

    /** Swirling particles while charging, a rising tone, and the target preview ring. */
    private static void chargeEffects(MinecraftClient client, Power power, ClientPowers.Entry entry, int slot, int ticks) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) return;
        float f = Math.min(1f, ticks / (float) FULL_CHARGE);
        Vec3d c = player.getEntityPos().add(0, player.getHeight() * 0.55, 0);
        int n = 2 + (int) (f * 6);
        for (int i = 0; i < n; i++) {
            double a = Math.random() * Math.PI * 2;
            double r = 1.6 - f * 0.6;
            double y = (Math.random() - 0.5) * 1.6;
            Vec3d from = c.add(Math.cos(a) * r, y, Math.sin(a) * r);
            Vec3d vel = c.subtract(from).multiply(0.12);
            client.world.addParticleClient(new DustParticleEffect(power.color, 0.8f + f), false, false,
                    from.x, from.y, from.z, vel.x, vel.y, vel.z);
        }
        if (ticks % 8 == 0 && ticks <= FULL_CHARGE) {
            player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.6f, 0.6f + f);
        }
        if (ticks == FULL_CHARGE) {
            player.playSound(SoundEvents.BLOCK_BEACON_POWER_SELECT, 0.6f, 1.6f);
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI * 2 / 24;
                client.world.addParticleClient(ParticleTypes.END_ROD, false, false, c.x, c.y, c.z,
                        Math.cos(a) * 0.2, 0.02, Math.sin(a) * 0.2);
            }
        }
        // target preview: where the ability will land and how big it is
        double aim = power.aim[slot];
        if (aim != 0 && Config.get().targetPreview && ticks % 2 == 0) {
            int[] skills = entry.skills;
            boolean empowered = PowerTraits.of(power).affinity().active(player);
            double radius = Math.abs(aim) * (1.0 + 0.12 * (entry.level - 1)) * Mastery.rangeMultiplier(entry.mastery())
                    * Skills.rangeMul(skills) * (empowered ? 1.15 : 1.0) * (1.0 + 0.35 * f);
            Vec3d center;
            if (aim > 0) {
                HitResult hit = player.raycast(120, 1f, false);
                center = hit.getType() == HitResult.Type.MISS ? null : hit.getPos();
            } else {
                center = player.getEntityPos();
            }
            if (center != null) previewRing(client, center.add(0, 0.15, 0), Math.min(radius, 40), power.color, ticks);
        }
    }

    private static void previewRing(MinecraftClient client, Vec3d c, double r, int color, int ticks) {
        int points = (int) Math.max(16, Math.min(90, r * 6));
        for (int i = 0; i < points; i++) {
            double a = ticks * 0.05 + i * Math.PI * 2 / points;
            client.world.addParticleClient(new DustParticleEffect(color, 1.2f), true, false,
                    c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r, 0, 0, 0);
        }
        for (int i = 0; i < 8; i++) {
            double a = -ticks * 0.1 + i * Math.PI * 2 / 8;
            client.world.addParticleClient(new DustParticleEffect(0xFFFFFF, 0.9f), true, false,
                    c.x + Math.cos(a) * r * 0.5, c.y, c.z + Math.sin(a) * r * 0.5, 0, 0, 0);
        }
        client.world.addParticleClient(ParticleTypes.END_ROD, true, false, c.x, c.y + 0.1, c.z, 0, 0.05, 0);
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
