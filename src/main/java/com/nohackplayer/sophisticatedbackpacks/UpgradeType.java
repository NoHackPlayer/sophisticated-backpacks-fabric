package com.nohackplayer.sophisticatedbackpacks;

import net.minecraft.world.item.Rarity;

public enum UpgradeType {
    PICKUP("pickup_upgrade", Rarity.COMMON),
    MAGNET("magnet_upgrade", Rarity.UNCOMMON),
    ADVANCED_MAGNET("advanced_magnet_upgrade", Rarity.RARE),
    FEEDING("feeding_upgrade", Rarity.UNCOMMON),
    ADVANCED_FEEDING("advanced_feeding_upgrade", Rarity.RARE),
    COMPACTING("compacting_upgrade", Rarity.UNCOMMON),
    VOID("void_upgrade", Rarity.COMMON),
    REFILL("refill_upgrade", Rarity.UNCOMMON),
    SMELTING("smelting_upgrade", Rarity.UNCOMMON),
    CRAFTING("crafting_upgrade", Rarity.UNCOMMON),
    TOOL_SWAPPER("tool_swapper_upgrade", Rarity.UNCOMMON),
    STACK_TIER_1("stack_upgrade_tier_1", Rarity.UNCOMMON),
    STACK_TIER_2("stack_upgrade_tier_2", Rarity.RARE),
    STACK_TIER_3("stack_upgrade_tier_3", Rarity.RARE),
    STACK_TIER_4("stack_upgrade_tier_4", Rarity.EPIC),
    EVERLASTING("everlasting_upgrade", Rarity.EPIC),
    XP_PUMP("xp_pump_upgrade", Rarity.RARE),
    INCEPTION("inception_upgrade", Rarity.EPIC),
    JUKEBOX("jukebox_upgrade", Rarity.UNCOMMON);

    public final String id;
    public final Rarity rarity;

    UpgradeType(String id, Rarity rarity) {
        this.id = id;
        this.rarity = rarity;
    }

    public int stackMultiplier() {
        return switch (this) {
            case STACK_TIER_1 -> 2;
            case STACK_TIER_2 -> 4;
            case STACK_TIER_3 -> 8;
            case STACK_TIER_4 -> 16;
            default -> 1;
        };
    }
}
