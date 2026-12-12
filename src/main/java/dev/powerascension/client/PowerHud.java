package dev.powerascension.client;

import dev.powerascension.power.Mastery;
import dev.powerascension.power.Power;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;

/** Bottom-left panel: selected power, level, Mastery, and all four ability cooldowns. */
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

        int rows = 0;
        for (int s = 0; s < Power.SLOTS; s++) if (power.has(s)) rows++;
        dev.powerascension.power.PowerTraits.Traits traits = dev.powerascension.power.PowerTraits.of(power);
        boolean empowered = traits.affinity().active(mc.player);
        int x = 4, w = 200, h = 34 + rows * 12 + 12;
        // left side, a bit below the middle: clear of the chat box and the hotbar
        int y = Math.max(4, Math.min(sh - h - 4, sh / 2 - h / 2 + 10));
        int col = opaque(power.color);
        ctx.fill(x, y, x + w, y + h, 0x99000000);
        ctx.fill(x, y, x + 2, y + h, col);

        // name, level stars, tier
        StringBuilder stars = new StringBuilder();
        for (int i = 1; i <= 5; i++) stars.append(i <= e.level ? '★' : '☆');
        ctx.drawText(tr, Text.literal(power.name), x + 6, y + 4, col, true);
        int nameW = tr.getWidth(power.name);
        ctx.drawText(tr, Text.literal(" " + stars), x + 6 + nameW, y + 4, 0xFFFFD54F, true);
        ctx.drawText(tr, Text.literal(power.tier.label), x + w - 4 - tr.getWidth(power.tier.label), y + 4, opaque(power.tier.color), true);

        // mastery bar
        int m = e.mastery();
        int mCol = opaque(Mastery.titleColor(m));
        String mLabel = "Mastery " + m + " " + Mastery.title(m);
        ctx.drawText(tr, Text.literal(mLabel), x + 6, y + 15, mCol, true);
        int bx = x + 10 + tr.getWidth(mLabel), bw = x + w - 6 - bx;
        ctx.fill(bx, y + 18, bx + bw, y + 21, 0xFF222222);
        float f = m >= Mastery.MAX ? 1f : Mastery.progress(e.masteryXp) / (float) Mastery.xpForNext(m);
        ctx.fill(bx, y + 18, bx + Math.round(bw * Math.max(0f, Math.min(1f, f))), y + 21, mCol);

        int ry = y + 28;
        for (int s = 0; s < Power.SLOTS; s++) {
            if (!power.has(s)) continue;
            String key = PowerAscensionClient.slotKey(s).getBoundKeyLocalizedText().getString();
            drawAbility(ctx, tr, x + 6, ry, w - 12, key, power.names[s], e.rem[s], e.total[s], col,
                    Power.unlocked(s, e.level) ? 0 : Power.UNLOCK_LEVEL[s]);
            ry += 12;
        }
        // passive, empowered and unspent skill points
        String passive = "Passive: " + traits.passive().name();
        ctx.drawText(tr, Text.literal(passive), x + 6, ry + 1, 0xFFB0B0B0, true);
        if (empowered) {
            String emp = "\u2600 Empowered";
            ctx.drawText(tr, Text.literal(emp), x + w - 6 - tr.getWidth(emp), ry + 1, 0xFF55FFFF, true);
        } else if (e.skillPointsLeft() > 0) {
            String sp = "\u2605 " + e.skillPointsLeft() + " skill pts";
            ctx.drawText(tr, Text.literal(sp), x + w - 6 - tr.getWidth(sp), ry + 1, 0xFFFFD54F, true);
        }

        // charge bar under the crosshair while holding an ability key
        int slot = PowerAscensionClient.chargingSlot;
        if (slot >= 0 && power.has(slot)) {
            int sw = ctx.getScaledWindowWidth();
            float cf = Math.min(1f, PowerAscensionClient.chargingTicks / (float) PowerAscensionClient.FULL_CHARGE);
            int cbw = 80, cbx = sw / 2 - cbw / 2, cby = sh / 2 + 14;
            ctx.fill(cbx - 1, cby - 1, cbx + cbw + 1, cby + 6, 0xAA000000);
            ctx.fill(cbx, cby, cbx + Math.round(cbw * cf), cby + 5, cf >= 1f ? 0xFFFFFFFF : col);
            String label = power.names[slot] + (cf >= 1f ? "  MAX!" : "  " + Math.round(cf * 100) + "%");
            ctx.drawCenteredTextWithShadow(tr, Text.literal(label), sw / 2, cby + 8, cf >= 1f ? 0xFFFFD54F : 0xFFFFFFFF);
        }
    }

    private static void drawAbility(DrawContext ctx, TextRenderer tr, int x, int y, int width, String key,
                                    String name, int rem, int total, int col, int lockedUntil) {
        String label = "[" + key + "] " + name;
        int maxLabel = width - 48;
        if (tr.getWidth(label) > maxLabel) label = tr.trimToWidth(label, maxLabel - 6) + "..";
        int barW = 44;
        int bx = x + width - barW;
        int by = y - 1;
        if (lockedUntil > 0) {
            ctx.drawText(tr, Text.literal(label), x, y, 0xFF666666, true);
            ctx.fill(bx, by, bx + barW, by + 10, 0xFF1A1A1A);
            String lock = "Lv " + lockedUntil;
            ctx.drawText(tr, Text.literal(lock), bx + (barW - tr.getWidth(lock)) / 2, y, 0xFF777777, true);
            return;
        }
        ctx.drawText(tr, Text.literal(label), x, y, rem > 0 ? 0xFFAAAAAA : 0xFFFFFFFF, true);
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
