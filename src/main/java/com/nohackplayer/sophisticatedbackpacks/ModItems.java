package com.nohackplayer.sophisticatedbackpacks;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class ModItems {
    public static final List<Item> ALL_ITEMS = new ArrayList<>();
    public static final Map<BackpackTier, BackpackItem> BACKPACKS = new EnumMap<>(BackpackTier.class);
    public static final Map<UpgradeType, UpgradeItem> UPGRADES = new EnumMap<>(UpgradeType.class);

    public static final BackpackItem BACKPACK = registerBackpack(BackpackTier.LEATHER);
    public static final BackpackItem COPPER_BACKPACK = registerBackpack(BackpackTier.COPPER);
    public static final BackpackItem IRON_BACKPACK = registerBackpack(BackpackTier.IRON);
    public static final BackpackItem GOLD_BACKPACK = registerBackpack(BackpackTier.GOLD);
    public static final BackpackItem DIAMOND_BACKPACK = registerBackpack(BackpackTier.DIAMOND);
    public static final BackpackItem NETHERITE_BACKPACK = registerBackpack(BackpackTier.NETHERITE);

    public static final Item UPGRADE_BASE = registerSimple("upgrade_base", new Item.Properties().rarity(Rarity.COMMON).stacksTo(64));

    static {
        for (UpgradeType type : UpgradeType.values()) {
            registerUpgrade(type);
        }
    }

    private ModItems() {}

    private static BackpackItem registerBackpack(BackpackTier tier) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath(SophisticatedBackpacksMod.MOD_ID, tier.id));
        Item.Properties props = new Item.Properties().setId(key).stacksTo(1).rarity(tier.rarity);
        if (tier.fireResistant) {
            props = props.fireResistant();
        }
        BackpackItem item = Registry.register(BuiltInRegistries.ITEM, key, new BackpackItem(tier, props));
        BACKPACKS.put(tier, item);
        ALL_ITEMS.add(item);
        return item;
    }

    private static UpgradeItem registerUpgrade(UpgradeType type) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath(SophisticatedBackpacksMod.MOD_ID, type.id));
        Item.Properties props = new Item.Properties().setId(key).stacksTo(16).rarity(type.rarity);
        if (type == UpgradeType.EVERLASTING) {
            props = props.fireResistant();
        }
        UpgradeItem item = Registry.register(BuiltInRegistries.ITEM, key, new UpgradeItem(type, props));
        UPGRADES.put(type, item);
        ALL_ITEMS.add(item);
        return item;
    }

    private static Item registerSimple(String name, Item.Properties props) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath(SophisticatedBackpacksMod.MOD_ID, name));
        Item item = Registry.register(BuiltInRegistries.ITEM, key, new Item(props.setId(key)));
        ALL_ITEMS.add(item);
        return item;
    }

    public static final ResourceKey<CreativeModeTab> MOD_TAB_KEY = ResourceKey.create(
            BuiltInRegistries.CREATIVE_MODE_TAB.key(),
            Identifier.fromNamespaceAndPath(SophisticatedBackpacksMod.MOD_ID, "main")
    );

    public static final CreativeModeTab MOD_TAB = FabricCreativeModeTab.builder()
            .icon(() -> new ItemStack(NETHERITE_BACKPACK))
            .title(Component.translatable("itemGroup.sophisticatedbackpacks"))
            .displayItems((params, output) -> {
                for (Item item : ALL_ITEMS) output.accept(item);
            })
            .build();

    public static void initialize() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, MOD_TAB_KEY, MOD_TAB);
    }
}
