package dev.powerascension.item;

import dev.powerascension.PowerAscension;
import dev.powerascension.power.Power;
import dev.powerascension.power.PowerManager;
import dev.powerascension.power.Powers;
import dev.powerascension.power.Tier;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Rarity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class ModItems {

    public static final List<Item> ALL = new ArrayList<>();

    public static Item POWER_SHARD;
    public static Item INFUSED_CORE;
    public static Item ASCENDED_HEART;
    public static Item COSMIC_SINGULARITY;
    public static Item FALLEN_SIGIL;
    public static final Item[] AMPLIFIERS = new Item[5];

    private ModItems() {
    }

    private static Text gray(String s) {
        return Text.literal(s).styled(st -> st.withItalic(false).withColor(Formatting.GRAY));
    }

    private static Text colored(String s, int rgb) {
        return Text.literal(s).styled(st -> st.withItalic(false).withColor(rgb));
    }

    private static Item register(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, PowerAscension.id(name));
        Item item = factory.apply(settings.registryKey(key));
        Registry.register(Registries.ITEM, key, item);
        ALL.add(item);
        return item;
    }

    public static void init() {
        POWER_SHARD = register("power_shard", Item::new, new Item.Settings().rarity(Rarity.UNCOMMON)
                .component(DataComponentTypes.LORE, new LoreComponent(List.of(gray("Crafting material for powers. Dropped by Awakened mobs.")))));
        INFUSED_CORE = register("infused_core", Item::new, new Item.Settings().rarity(Rarity.RARE)
                .component(DataComponentTypes.LORE, new LoreComponent(List.of(gray("A stronger power material.")))));
        ASCENDED_HEART = register("ascended_heart", Item::new, new Item.Settings().rarity(Rarity.EPIC).fireproof()
                .component(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
                .component(DataComponentTypes.LORE, new LoreComponent(List.of(gray("Pulses with legendary energy.")))));
        COSMIC_SINGULARITY = register("cosmic_singularity", Item::new, new Item.Settings().rarity(Rarity.EPIC).fireproof()
                .component(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
                .component(DataComponentTypes.LORE, new LoreComponent(List.of(gray("A collapsed star. Mythic power material.")))));

        FALLEN_SIGIL = register("fallen_sigil", FallenSigilItem::new, new Item.Settings().rarity(Rarity.EPIC).maxCount(16).fireproof()
                .component(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
                .component(DataComponentTypes.LORE, new LoreComponent(List.of(
                        gray("Right-click at night (any time in the"),
                        gray("Nether or End) to summon the boss:"),
                        colored("The Fallen Ascendant", 0xD9A11E)))));

        for (int tier = 1; tier <= 4; tier++) {
            final int t = tier;
            Rarity rarity = tier == 1 ? Rarity.UNCOMMON : tier == 2 ? Rarity.RARE : Rarity.EPIC;
            AMPLIFIERS[tier] = register("amplifier_" + tier, s -> new AmplifierItem(s, t), new Item.Settings()
                    .rarity(rarity).maxCount(16).component(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
                    .component(DataComponentTypes.LORE, new LoreComponent(List.of(
                            gray("Right-click: upgrade your selected power"),
                            gray("from level " + t + " to level " + (t + 1) + "."),
                            colored("Amplifier " + PowerManager.roman(t), 0xFFD54F)))));
        }

        for (Power power : Powers.all()) {
            List<Text> lore = new ArrayList<>();
            lore.add(colored(power.tier.label + " Power", power.tier.color));
            lore.add(gray(power.blurb));
            String[] keys = {"R", "G", "Z", "H", "X"};
            for (int slot = 0; slot < Power.SLOTS; slot++) {
                if (!power.has(slot)) continue;
                String unlock = Power.UNLOCK_LEVEL[slot] > 1 ? " (Lv " + Power.UNLOCK_LEVEL[slot] + ")" : "";
                lore.add(colored("[" + keys[slot] + "] " + power.names[slot] + unlock, power.color));
            }
            lore.add(colored("Right-click to absorb this power.", 0xFFFFFF));
            Item.Settings settings = new Item.Settings().maxCount(1).rarity(power.tier.rarity)
                    .component(DataComponentTypes.LORE, new LoreComponent(lore));
            if (power.tier.ordinal() >= Tier.MASTER.ordinal()) {
                settings = settings.fireproof().component(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
            }
            register(power.crystalItemId(), s -> new PowerCrystalItem(s, power.id), settings);
        }

        Registry.register(Registries.ITEM_GROUP, PowerAscension.id("main"), FabricItemGroup.builder()
                .icon(() -> new ItemStack(ASCENDED_HEART))
                .displayName(Text.literal("Power Ascension"))
                .entries((context, entries) -> {
                    for (Item item : ALL) entries.add(item);
                })
                .build());
    }
}
