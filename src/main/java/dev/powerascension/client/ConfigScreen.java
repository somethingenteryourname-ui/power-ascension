package dev.powerascension.client;

import dev.powerascension.Config;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** Power Ascension settings (also opens from Mod Menu). Saved to config/powerascension.json. */
public class ConfigScreen extends Screen {

    private final Screen parent;

    public ConfigScreen(Screen parent) {
        super(Text.literal("Power Ascension Settings"));
        this.parent = parent;
    }

    private static String onOff(boolean b) {
        return b ? "ON" : "OFF";
    }

    private int row;

    private void add(int col, String tip, Supplier<String> label, Runnable click) {
        int w = 180;
        int x = this.width / 2 + (col == 0 ? -w - 5 : 5);
        int y = 40 + (row / 2) * 24;
        row++;
        ButtonWidget[] holder = new ButtonWidget[1];
        holder[0] = ButtonWidget.builder(Text.literal(label.get()), b -> {
            click.run();
            Config.save();
            holder[0].setMessage(Text.literal(label.get()));
        }).dimensions(x, y, w, 20).tooltip(Tooltip.of(Text.literal(tip))).build();
        this.addDrawableChild(holder[0]);
    }

    private static double cycle(double cur, double[] values) {
        for (int i = 0; i < values.length; i++) if (Math.abs(values[i] - cur) < 1e-6) return values[(i + 1) % values.length];
        return values[0];
    }

    @Override
    protected void init() {
        row = 0;
        Config c = Config.get();
        add(0, "Powers like Rapture, Quarry and craters can break and change blocks.",
                () -> "Block damage: " + onOff(c.blockDamage), () -> c.blockDamage = !c.blockDamage);
        add(1, "Fire melts snow and lights campfires, frost freezes water, water puts out fire, lightning charges creepers, nature grows plants.",
                () -> "World reactions: " + onOff(c.worldReactions), () -> c.worldReactions = !c.worldReactions);
        add(0, "How many particles effects use. Lower it if your game lags during big abilities.",
                () -> "Particles: " + Math.round(c.particleDensity * 100) + "%", () -> c.particleDensity = cycle(c.particleDensity, new double[]{1.0, 0.75, 0.5, 0.25}));
        add(1, "The camera shakes during huge blasts.",
                () -> "Camera shake: " + onOff(c.cameraShake), () -> c.cameraShake = !c.cameraShake);
        add(0, "Particles around your body from your selected power (more with higher Mastery).",
                () -> "Body auras: " + onOff(c.bodyAuras), () -> c.bodyAuras = !c.bodyAuras);
        add(1, "While charging an ability that lands where you aim, a ring shows where and how big it will be.",
                () -> "Target preview: " + onOff(c.targetPreview), () -> c.targetPreview = !c.targetPreview);
        add(0, "Hold an ability key to charge it (up to 2 seconds) for more damage and range. OFF = abilities fire instantly.",
                () -> "Hold to charge: " + onOff(c.holdToCharge), () -> c.holdToCharge = !c.holdToCharge);
        add(1, "How long cooldowns are. 0.5x = twice as often.",
                () -> "Cooldowns: " + c.cooldownMultiplier + "x", () -> c.cooldownMultiplier = cycle(c.cooldownMultiplier, new double[]{1.0, 0.75, 0.5, 0.25, 1.5, 2.0}));
        add(0, "Damage of all powers (higher = easier).",
                () -> "Power damage: " + c.damageMultiplier + "x", () -> c.damageMultiplier = cycle(c.damageMultiplier, new double[]{1.0, 1.5, 2.0, 3.0, 0.5, 0.75}));
        add(1, "How often zombies, skeletons and others spawn as Awakened mobs with powers (they drop Power Shards).",
                () -> "Awakened mobs: " + (c.awakenedChance <= 0 ? "OFF" : c.awakenedChance + "%"),
                () -> c.awakenedChance = cycle(c.awakenedChance, new double[]{3.0, 6.0, 12.0, 0.0, 1.5}));
        add(0, "Ruined Ascension Temples with loot and a guardian generate in new chunks.",
                () -> "Ruined temples: " + onOff(c.temples), () -> c.temples = !c.temples);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> this.close())
                .dimensions(this.width / 2 - 60, this.height - 28, 120, 20).build());
    }

    @Override
    public void close() {
        Config.save();
        if (this.client != null) this.client.setScreen(parent);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("✦ Power Ascension Settings ✦").withColor(0xFFD54F), this.width / 2, 14, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Hover a button to see what it does"), this.width / 2, 26, 0xFFAAAAAA);
    }
}
