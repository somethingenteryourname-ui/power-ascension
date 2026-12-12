package dev.powerascension.client;

import dev.powerascension.net.SkillC2S;
import dev.powerascension.power.Mastery;
import dev.powerascension.power.Power;
import dev.powerascension.power.Powers;
import dev.powerascension.power.Skills;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Spend Mastery skill points on Might, Reach and Focus for one power. */
public class SkillTreeScreen extends Screen {

    private final Screen parent;
    private final String powerId;

    public SkillTreeScreen(Screen parent, String powerId) {
        super(Text.literal("Skill Tree"));
        this.parent = parent;
        this.powerId = powerId;
    }

    private int colX(int b) {
        int w = 130, gap = 8;
        int left = (this.width - (3 * w + 2 * gap)) / 2;
        return left + b * (w + gap);
    }

    @Override
    protected void init() {
        for (int b = 0; b < 3; b++) {
            final int branch = b;
            int x = colX(b);
            this.addDrawableChild(ButtonWidget.builder(Text.literal("+"), btn -> ClientPlayNetworking.send(new SkillC2S(powerId, branch, 1)))
                    .dimensions(x + 70, 52, 28, 18).build());
            this.addDrawableChild(ButtonWidget.builder(Text.literal("-"), btn -> ClientPlayNetworking.send(new SkillC2S(powerId, branch, -1)))
                    .dimensions(x + 100, 52, 28, 18).build());
        }
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Reset all points"), b -> ClientPlayNetworking.send(new SkillC2S(powerId, -1, 0)))
                .dimensions(this.width / 2 - 125, this.height - 28, 120, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Back"), b -> this.close())
                .dimensions(this.width / 2 + 5, this.height - 28, 120, 20).build());
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(parent);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        Power power = Powers.get(powerId);
        ClientPowers.Entry e = ClientPowers.OWNED.get(powerId);
        if (power == null || e == null) return;
        int m = e.mastery();
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("✦ " + power.name + " Skill Tree ✦").withColor(power.color), this.width / 2, 10, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Mastery " + m + " (" + Mastery.title(m) + ")  -  "
                + e.skillPointsLeft() + " point" + (e.skillPointsLeft() == 1 ? "" : "s") + " to spend (1 per Mastery level)")
                .withColor(e.skillPointsLeft() > 0 ? 0xFFD54F : 0xAAAAAA), this.width / 2, 24, 0xFFFFFFFF);
        for (int b = 0; b < 3; b++) {
            int x = colX(b);
            int col = 0xFF000000 | Skills.COLORS[b];
            ctx.fill(x, 38, x + 130, this.height - 36, 0x66000000);
            ctx.fill(x, 38, x + 130, 40, col);
            ctx.drawText(this.textRenderer, Text.literal(Skills.NAMES[b]), x + 4, 44, col, true);
            ctx.drawText(this.textRenderer, Text.literal(e.skills[b] + "/" + Skills.BRANCH_MAX), x + 4, 57, 0xFFFFFFFF, true);
            // progress bar
            int by = 76;
            ctx.fill(x + 4, by, x + 126, by + 6, 0xFF222222);
            ctx.fill(x + 4, by, x + 4 + Math.round(122f * e.skills[b] / Skills.BRANCH_MAX), by + 6, col);
            for (int k = 0; k < 2; k++) {
                int mx = x + 4 + Math.round(122f * Skills.PERK_AT[k] / Skills.BRANCH_MAX) - 1;
                ctx.fill(mx, by - 2, mx + 2, by + 8, 0xFFFFD54F);
            }
            int ty = 90;
            ty = wrap(ctx, "Each point: " + Skills.PER_POINT[b], x + 4, ty, 0xFFDDDDDD);
            ty += 6;
            int total = (int) Math.round((b == Skills.FOCUS ? (1 - Skills.cooldownMul(e.skills)) : b == Skills.MIGHT
                    ? Skills.damageMul(e.skills) - 1 : Skills.rangeMul(e.skills) - 1) * 100);
            ty = wrap(ctx, "Now: " + (b == Skills.FOCUS ? "-" : "+") + total + "%", x + 4, ty, col);
            ty += 8;
            for (int k = 0; k < 2; k++) {
                boolean got = e.skills[b] >= Skills.PERK_AT[k];
                ty = wrap(ctx, (got ? "✔ " : "✖ ") + "[" + Skills.PERK_AT[k] + "] " + Skills.PERKS[b][k], x + 4, ty,
                        got ? 0xFFFFD54F : 0xFF777777);
                ty += 6;
            }
        }
    }

    private int wrap(DrawContext ctx, String text, int x, int y, int color) {
        for (var line : this.textRenderer.wrapLines(Text.literal(text), 122)) {
            ctx.drawText(this.textRenderer, line, x, y, color, true);
            y += 10;
        }
        return y;
    }
}
