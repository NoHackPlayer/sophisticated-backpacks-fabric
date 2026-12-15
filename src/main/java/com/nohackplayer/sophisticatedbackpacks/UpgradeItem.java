package com.nohackplayer.sophisticatedbackpacks;

import net.minecraft.world.item.Item;

public class UpgradeItem extends Item {
    private final UpgradeType upgradeType;

    public UpgradeItem(UpgradeType upgradeType, Properties props) {
        super(props);
        this.upgradeType = upgradeType;
    }

    public UpgradeType getUpgradeType() {
        return upgradeType;
    }
}
