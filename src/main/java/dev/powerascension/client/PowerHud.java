package dev.powerascension.client;

import dev.powerascension.power.Power;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;

/** Bottom-left panel: selected power, level, and both ability cooldowns. */
public final class PowerHud {

    private PowerHud() {
    }

    private static int opaque(int rgb) {
        return 0xFF000000 | (rgb & 0xFFFFFF);
    }

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden || !ClientPowers.received) return;
        TextRenderer tr = mc.textRenderer;
        int sh = ctx.getScaledWindowHeight();

        Power power = ClientPowers.selectedPower();
        if (power == null) {
            if (!ClientPowers.starterChosen) {
                boolean blink = (System.currentTimeMillis() / 500) % 2 == 0;
                String msg = "Press " + PowerAscensionClient.menuKey.getBoundKeyLocalizedText().getString() + " to awaken your power!";
                int w = tr.getWidth(msg) + 8;
                ctx.fill(4, sh - 26, 4 + w, sh - 12, 0x99000000);
                ctx.drawText(tr, Text.literal(msg), 8, sh - 23, blink ? 0xFFFFD54F : 0xFFFFFFFF, true);
            }
            return;
        }
        ClientPowers.Entry e = ClientPowers.OWNED.get(power.id);
        if (e == null) return;

        int x = 4, w = 196, h = 50;
        int y = sh - h - 4;
        int col = opaque(power.color);
        ctx.fill(x, y, x + w, y + h, 0x99000000);
        ctx.fill(x, y, x + 2, y + h, col);

        StringBuilder stars = new StringBuilder();
        for (int i = 1; i <= 5; i++) stars.append(i <= e.level ? '★' : '☆');
        ctx.drawText(tr, Text.literal(power.name), x + 6, y + 4, col, true);
        int nameW = tr.getWidth(power.name);
        ctx.drawText(tr, Text.literal(" " + stars), x + 6 + nameW, y + 4, 0xFFFFD54F, true);
        ctx.drawText(tr, Text.literal(power.tier.label), x + w - 4 - tr.getWidth(power.tier.label), y + 4, opaque(power.tier.color), true);

        drawAbility(ctx, tr, x + 6, y + 16, w - 12, PowerAscensionClient.primaryKey.getBoundKeyLocalizedText().getString(),
                power.primaryName, e.remPrimary, e.totalPrimary, col);
        drawAbility(ctx, tr, x + 6, y + 28, w - 12, PowerAscensionClient.secondaryKey.getBoundKeyLocalizedText().getString(),
                power.secondaryName, e.remSecondary, e.totalSecondary, col);

        String hint = PowerAscensionClient.cycleKey.getBoundKeyLocalizedText().getString() + ": switch ("
                + ClientPowers.OWNED.size() + ")   " + PowerAscensionClient.menuKey.getBoundKeyLocalizedText().getString() + ": powers";
        ctx.drawText(tr, Text.literal(hint), x + 6, y + 40, 0xFF8A8A8A, false);
    }

    private static void drawAbility(DrawContext ctx, TextRenderer tr, int x, int y, int width, String key,
                                    String name, int rem, int total, int col) {
        String label = "[" + key + "] " + name;
        int maxLabel = width - 48;
        if (tr.getWidth(label) > maxLabel) label = tr.trimToWidth(label, maxLabel - 6) + "..";
        ctx.drawText(tr, Text.literal(label), x, y, rem > 0 ? 0xFFAAAAAA : 0xFFFFFFFF, true);
        int barW = 44;
        int bx = x + width - barW;
        int by = y - 1;
        ctx.fill(bx, by, bx + barW, by + 10, 0xFF222222);
        if (rem <= 0) {
            ctx.fill(bx, by, bx + barW, by + 10, col);
            ctx.drawText(tr, Text.literal("READY"), bx + (barW - tr.getWidth("READY")) / 2, y, 0xFFFFFFFF, true);
        } else {
            float f = total <= 0 ? 1f : Math.max(0f, Math.min(1f, 1f - rem / (float) total));
            ctx.fill(bx, by, bx + Math.round(barW * f), by + 10, 0xFF5A5A5A);
            String secs = String.format("%.1fs", rem / 20f);
            ctx.drawText(tr, Text.literal(secs), bx + (barW - tr.getWidth(secs)) / 2, y, 0xFFFF8080, true);
        }
    }
}
