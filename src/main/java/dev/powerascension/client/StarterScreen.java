package dev.powerascension.client;

import dev.powerascension.power.Power;
import dev.powerascension.power.Powers;
import dev.powerascension.power.Tier;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;

/** Shown the first time you join: pick one of the starter powers. */
public class StarterScreen extends Screen {

    public StarterScreen() {
        super(Text.literal("Choose Your Starter Power"));
    }

    static Text details(Power p) {
        return Text.literal("")
                .append(Text.literal(p.name).withColor(p.color))
                .append(Text.literal("  " + p.tier.label + " Power\n").withColor(p.tier.color))
                .append(Text.literal(p.blurb + "\n\n").withColor(0xCCCCCC))
                .append(Text.literal("[R] " + p.primaryName + "\n").withColor(p.color))
                .append(Text.literal(p.primaryDesc + " (" + p.primaryCooldown / 20 + "s)\n\n").withColor(0xAAAAAA))
                .append(Text.literal("[G] " + p.secondaryName + "\n").withColor(p.color))
                .append(Text.literal(p.secondaryDesc + " (" + p.secondaryCooldown / 20 + "s)").withColor(0xAAAAAA));
    }

    @Override
    protected void init() {
        List<Power> starters = Powers.ofTier(Tier.STARTER);
        int bw = 200, bh = 20, gap = 5;
        int x = (this.width - bw) / 2;
        int y = 56;
        for (Power p : starters) {
            ButtonWidget b = ButtonWidget.builder(Text.literal(p.name + "  -  " + p.primaryName + " / " + p.secondaryName).withColor(p.color), btn -> {
                        PowerAscensionClient.chooseStarter(p.id);
                        this.close();
                    })
                    .dimensions(x, y, bw, bh)
                    .tooltip(Tooltip.of(details(p)))
                    .build();
            this.addDrawableChild(b);
            y += bh + gap;
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("✦ Choose Your Starter Power ✦").withColor(0xFFD54F), this.width / 2, 18, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Starters are weak. Craft better powers and Amplifiers as you play."), this.width / 2, 32, 0xFFAAAAAA);
        int bottom = 56 + Powers.ofTier(Tier.STARTER).size() * 25 + 6;
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Hover a power to see what it does. R / G use abilities, V switches, K opens your powers."), this.width / 2, bottom, 0xFF888888);
    }
}
