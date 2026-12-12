package dev.powerascension.client;

import dev.powerascension.power.Power;
import dev.powerascension.power.PowerManager;
import dev.powerascension.power.Powers;
import dev.powerascension.power.Tier;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;

/** All powers, grouped by tier. Click one you own to select it. */
public class PowerMenuScreen extends Screen {

    private static final int COL_W = 80;
    private static final int GAP = 3;
    private int rowH = 22;
    private static final int TOP = 44;

    public PowerMenuScreen() {
        super(Text.literal("Your Powers"));
    }

    private int left() {
        int cols = Tier.values().length;
        return (this.width - (cols * COL_W + (cols - 1) * GAP)) / 2;
    }

    @Override
    protected void init() {
        int maxRows = 1;
        for (Tier t : Tier.values()) maxRows = Math.max(maxRows, Powers.ofTier(t).size());
        rowH = Math.max(13, Math.min(22, (this.height - TOP - 30) / maxRows));
        int left = left();
        Tier[] tiers = Tier.values();
        for (int col = 0; col < tiers.length; col++) {
            List<Power> powers = Powers.ofTier(tiers[col]);
            int x = left + col * (COL_W + GAP);
            for (int row = 0; row < powers.size(); row++) {
                Power p = powers.get(row);
                ClientPowers.Entry e = ClientPowers.OWNED.get(p.id);
                boolean owned = e != null;
                boolean sel = owned && p.id.equals(ClientPowers.selected);
                Text label = owned
                        ? Text.literal((sel ? "» " : "") + p.name + " " + e.level).withColor(sel ? 0xFFFFFF : p.color)
                        : Text.literal(p.name).withColor(0x555555);
                Text tip = owned
                        ? Text.literal("").append(StarterScreen.details(p))
                            .append(Text.literal("\nMastery " + e.mastery() + " (" + dev.powerascension.power.Mastery.title(e.mastery()) + "): +"
                                    + Math.round((dev.powerascension.power.Mastery.damageMultiplier(e.mastery()) - 1) * 100) + "% damage")
                                    .withColor(dev.powerascension.power.Mastery.titleColor(e.mastery())))
                            .append(Text.literal("\nLevel " + e.level + " / " + Powers.MAX_LEVEL
                                    + (e.level < Powers.MAX_LEVEL ? "  (next: Amplifier " + PowerManager.roman(e.level) + ")" : "  MAX")).withColor(0xFFD54F))
                            .append(Text.literal(sel ? "\nSelected" : "\nClick to select").withColor(0x55FF55))
                        : Text.literal("").append(StarterScreen.details(p))
                            .append(Text.literal("\n\nLOCKED - craft the " + p.name + " Crystal.\nRecipes are in your recipe book.").withColor(0xFF5555));
                ButtonWidget b = ButtonWidget.builder(label, btn -> {
                            PowerAscensionClient.select(p.id);
                            this.clearAndInit();
                        })
                        .dimensions(x, TOP + row * rowH, COL_W, rowH - 2)
                        .tooltip(Tooltip.of(tip))
                        .build();
                b.active = owned;
                this.addDrawableChild(b);
            }
        }
        Power sel = ClientPowers.selectedPower();
        ButtonWidget skills = ButtonWidget.builder(Text.literal(sel == null ? "Skill Tree" : "Skill Tree: " + sel.name), btn -> {
                    Power s2 = ClientPowers.selectedPower();
                    if (s2 != null && this.client != null) this.client.setScreen(new SkillTreeScreen(this, s2.id));
                })
                .dimensions(this.width / 2 - 165, this.height - 28, 130, 20)
                .tooltip(Tooltip.of(Text.literal("Spend Mastery skill points on Might, Reach and Focus for your selected power.")))
                .build();
        skills.active = sel != null;
        this.addDrawableChild(skills);
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Done"), btn -> this.close())
                .dimensions(this.width / 2 - 30, this.height - 28, 60, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Settings"), btn -> {
                    if (this.client != null) this.client.setScreen(new ConfigScreen(this));
                })
                .dimensions(this.width / 2 + 35, this.height - 28, 130, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("✦ Power Ascension ✦").withColor(0xFFD54F), this.width / 2, 10, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("You own " + ClientPowers.OWNED.size() + " of " + Powers.all().size() + " powers  -  hover for details"), this.width / 2, 21, 0xFFAAAAAA);
        int left = left();
        Tier[] tiers = Tier.values();
        for (int col = 0; col < tiers.length; col++) {
            int cx = left + col * (COL_W + GAP) + COL_W / 2;
            ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal(tiers[col].label), cx, TOP - 11, 0xFF000000 | tiers[col].color);
        }
    }
}
