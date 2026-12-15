package com.nohackplayer.sophisticatedbackpacks;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.EnumSet;
import java.util.Set;

/**
 * Reads and writes backpack inventory, upgrades, stored XP, and settings to/from ItemStack CustomData.
 */
public final class BackpackData {
    public static final String KEY_ITEMS = "BPItems";
    public static final String KEY_UPGRADES = "BPUpgrades";
    public static final String KEY_XP = "BPStoredXp";
    public static final String KEY_SLOT = "Slot";
    public static final String KEY_ITEM = "Item";

    private BackpackData() {}

    public static CompoundTag getTag(ItemStack stack) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        return cd != null ? cd.copyTag() : new CompoundTag();
    }

    public static void setTag(ItemStack stack, CompoundTag tag) {
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static NonNullList<ItemStack> loadItems(ItemStack backpack, int size, HolderLookup.Provider provider) {
        NonNullList<ItemStack> list = NonNullList.withSize(size, ItemStack.EMPTY);
        CompoundTag root = getTag(backpack);
        ListTag items = root.getListOrEmpty(KEY_ITEMS);
        var ops = provider.createSerializationContext(NbtOps.INSTANCE);
        for (int i = 0; i < items.size(); i++) {
            CompoundTag entry = items.getCompoundOrEmpty(i);
            int slot = entry.getIntOr(KEY_SLOT, -1);
            if (slot >= 0 && slot < size && entry.contains(KEY_ITEM)) {
                Tag itemTag = entry.get(KEY_ITEM);
                if (itemTag != null) {
                    ItemStack.CODEC.parse(ops, itemTag).result().ifPresent(s -> list.set(slot, s));
                }
            }
        }
        return list;
    }

    public static void saveItems(ItemStack backpack, NonNullList<ItemStack> list, HolderLookup.Provider provider) {
        CompoundTag root = getTag(backpack);
        ListTag items = new ListTag();
        var ops = provider.createSerializationContext(NbtOps.INSTANCE);
        for (int i = 0; i < list.size(); i++) {
            ItemStack s = list.get(i);
            if (!s.isEmpty()) {
                final int slotIdx = i;
                ItemStack.CODEC.encodeStart(ops, s).result().ifPresent(encoded -> {
                    CompoundTag entry = new CompoundTag();
                    entry.putInt(KEY_SLOT, slotIdx);
                    entry.put(KEY_ITEM, encoded);
                    items.add(entry);
                });
            }
        }
        root.put(KEY_ITEMS, items);
        setTag(backpack, root);
    }

    public static NonNullList<ItemStack> loadUpgrades(ItemStack backpack, int upgradeSlots, HolderLookup.Provider provider) {
        NonNullList<ItemStack> list = NonNullList.withSize(upgradeSlots, ItemStack.EMPTY);
        CompoundTag root = getTag(backpack);
        ListTag upgrades = root.getListOrEmpty(KEY_UPGRADES);
        var ops = provider.createSerializationContext(NbtOps.INSTANCE);
        for (int i = 0; i < upgrades.size(); i++) {
            CompoundTag entry = upgrades.getCompoundOrEmpty(i);
            int slot = entry.getIntOr(KEY_SLOT, -1);
            if (slot >= 0 && slot < upgradeSlots && entry.contains(KEY_ITEM)) {
                Tag itemTag = entry.get(KEY_ITEM);
                if (itemTag != null) {
                    ItemStack.CODEC.parse(ops, itemTag).result().ifPresent(s -> list.set(slot, s));
                }
            }
        }
        return list;
    }

    public static void saveUpgrades(ItemStack backpack, NonNullList<ItemStack> list, HolderLookup.Provider provider) {
        CompoundTag root = getTag(backpack);
        ListTag upgrades = new ListTag();
        var ops = provider.createSerializationContext(NbtOps.INSTANCE);
        for (int i = 0; i < list.size(); i++) {
            ItemStack s = list.get(i);
            if (!s.isEmpty()) {
                final int slotIdx = i;
                ItemStack.CODEC.encodeStart(ops, s).result().ifPresent(encoded -> {
                    CompoundTag entry = new CompoundTag();
                    entry.putInt(KEY_SLOT, slotIdx);
                    entry.put(KEY_ITEM, encoded);
                    upgrades.add(entry);
                });
            }
        }
        root.put(KEY_UPGRADES, upgrades);
        setTag(backpack, root);
    }

    public static Set<UpgradeType> getInstalledUpgrades(ItemStack backpack, HolderLookup.Provider provider) {
        Set<UpgradeType> set = EnumSet.noneOf(UpgradeType.class);
        if (!(backpack.getItem() instanceof BackpackItem bi)) return set;
        NonNullList<ItemStack> list = loadUpgrades(backpack, bi.getTier().upgradeSlots, provider);
        for (ItemStack s : list) {
            if (s.getItem() instanceof UpgradeItem ui) {
                set.add(ui.getUpgradeType());
            }
        }
        return set;
    }

    public static boolean hasUpgrade(ItemStack backpack, UpgradeType type, HolderLookup.Provider provider) {
        return getInstalledUpgrades(backpack, provider).contains(type);
    }

    public static int getStoredXp(ItemStack backpack) {
        return getTag(backpack).getIntOr(KEY_XP, 0);
    }

    public static void setStoredXp(ItemStack backpack, int xp) {
        CompoundTag root = getTag(backpack);
        root.putInt(KEY_XP, Math.max(0, xp));
        setTag(backpack, root);
    }

    public static int countUsedSlots(ItemStack backpack, HolderLookup.Provider provider) {
        if (!(backpack.getItem() instanceof BackpackItem bi)) return 0;
        NonNullList<ItemStack> items = loadItems(backpack, bi.getTier().slots, provider);
        int count = 0;
        for (ItemStack s : items) {
            if (!s.isEmpty()) count++;
        }
        return count;
    }

    /**
     * Tries to insert an ItemStack into the backpack's stored items. Returns remaining stack.
     */
    public static ItemStack insertItem(ItemStack backpack, ItemStack toInsert, HolderLookup.Provider provider) {
        if (toInsert.isEmpty() || !(backpack.getItem() instanceof BackpackItem bi)) return toInsert;
        // Prevent nesting backpacks unless Inception Upgrade is installed
        if (toInsert.getItem() instanceof BackpackItem && !hasUpgrade(backpack, UpgradeType.INCEPTION, provider)) {
            return toInsert;
        }
        NonNullList<ItemStack> items = loadItems(backpack, bi.getTier().slots, provider);
        ItemStack remaining = toInsert.copy();
        boolean changed = false;

        // First pass: merge with existing stacks
        for (int i = 0; i < items.size() && !remaining.isEmpty(); i++) {
            ItemStack slot = items.get(i);
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, remaining)) {
                int max = slot.getMaxStackSize();
                int space = max - slot.getCount();
                if (space > 0) {
                    int add = Math.min(space, remaining.getCount());
                    slot.grow(add);
                    remaining.shrink(add);
                    changed = true;
                }
            }
        }
        // Second pass: empty slots
        for (int i = 0; i < items.size() && !remaining.isEmpty(); i++) {
            if (items.get(i).isEmpty()) {
                int add = Math.min(remaining.getMaxStackSize(), remaining.getCount());
                items.set(i, remaining.split(add));
                changed = true;
            }
        }
        if (changed) {
            saveItems(backpack, items, provider);
        }
        return remaining;
    }
}
