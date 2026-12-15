package com.nohackplayer.sophisticatedbackpacks;

import net.minecraft.world.item.Rarity;

public enum BackpackTier {
    LEATHER("backpack", 27, 1, Rarity.COMMON, false, 0x8B5A2B),
    COPPER("copper_backpack", 45, 1, Rarity.COMMON, false, 0xC8754A),
    IRON("iron_backpack", 54, 2, Rarity.UNCOMMON, false, 0xD8D8D8),
    GOLD("gold_backpack", 81, 3, Rarity.UNCOMMON, false, 0xF5D033),
    DIAMOND("diamond_backpack", 108, 5, Rarity.RARE, false, 0x4AEDD9),
    NETHERITE("netherite_backpack", 120, 7, Rarity.EPIC, true, 0x4C4448);

    public final String id;
    public final int slots;
    public final int upgradeSlots;
    public final Rarity rarity;
    public final boolean fireResistant;
    public final int defaultColor;

    BackpackTier(String id, int slots, int upgradeSlots, Rarity rarity, boolean fireResistant, int defaultColor) {
        this.id = id;
        this.slots = slots;
        this.upgradeSlots = upgradeSlots;
        this.rarity = rarity;
        this.fireResistant = fireResistant;
        this.defaultColor = defaultColor;
    }

    public int getPages() {
        // Each page shows up to 45 storage slots + 9 control bar slots (6x9 chest GUI)
        return Math.max(1, (int) Math.ceil(slots / 45.0));
    }
}
