package dev.powerascension.power;

import net.minecraft.util.Rarity;

public enum Tier {
    STARTER("Starter", 0xB0B0B0, Rarity.UNCOMMON),
    ADEPT("Adept", 0x55FF7F, Rarity.UNCOMMON),
    MASTER("Master", 0x55B8FF, Rarity.RARE),
    LEGENDARY("Legendary", 0xC76BFF, Rarity.EPIC),
    MYTHIC("Mythic", 0xFF5555, Rarity.EPIC);

    public final String label;
    public final int color;
    public final Rarity rarity;

    Tier(String label, int color, Rarity rarity) {
        this.label = label;
        this.color = color;
        this.rarity = rarity;
    }
}
