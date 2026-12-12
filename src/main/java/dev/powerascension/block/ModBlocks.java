package dev.powerascension.block;

import dev.powerascension.PowerAscension;
import dev.powerascension.item.ModItems;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Rarity;

public final class ModBlocks {

    public static Block ASCENSION_ALTAR;

    private ModBlocks() {
    }

    public static void init() {
        RegistryKey<Block> key = RegistryKey.of(RegistryKeys.BLOCK, PowerAscension.id("ascension_altar"));
        ASCENSION_ALTAR = Registry.register(Registries.BLOCK, key, new AscensionAltarBlock(AbstractBlock.Settings.create()
                .registryKey(key).mapColor(MapColor.GOLD).strength(6f, 1200f).requiresTool().nonOpaque()
                .luminance(s -> 11).sounds(BlockSoundGroup.NETHERITE)));
        RegistryKey<Item> itemKey = RegistryKey.of(RegistryKeys.ITEM, PowerAscension.id("ascension_altar"));
        Item item = Registry.register(Registries.ITEM, itemKey, new BlockItem(ASCENSION_ALTAR,
                new Item.Settings().registryKey(itemKey).useBlockPrefixedTranslationKey().rarity(Rarity.EPIC).fireproof()));
        ModItems.ALL.add(item);
    }
}
