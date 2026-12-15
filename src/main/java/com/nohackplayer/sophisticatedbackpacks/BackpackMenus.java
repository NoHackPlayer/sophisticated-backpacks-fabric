package com.nohackplayer.sophisticatedbackpacks;

import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public final class BackpackMenus {
    private static final int PAGE_SIZE = 45;

    private BackpackMenus() {}

    private static ItemStack makeButton(Item icon, String text, ChatFormatting color) {
        ItemStack s = new ItemStack(icon);
        s.set(DataComponents.CUSTOM_NAME, Component.literal(text).withStyle(color));
        return s;
    }

    public static void openStorage(ServerPlayer player, ItemStack backpack, int requestedPage, Consumer<ItemStack> onSave) {
        if (!(backpack.getItem() instanceof BackpackItem bi)) return;
        BackpackTier tier = bi.getTier();
        int totalPages = tier.getPages();
        int page = Math.max(0, Math.min(requestedPage, totalPages - 1));
        int pageOffset = page * PAGE_SIZE;
        int activeOnPage = Math.min(PAGE_SIZE, tier.slots - pageOffset);

        var provider = player.level().registryAccess();
        NonNullList<ItemStack> allItems = BackpackData.loadItems(backpack, tier.slots, provider);
        Set<UpgradeType> upgrades = BackpackData.getInstalledUpgrades(backpack, provider);

        SimpleContainer container = new SimpleContainer(54);
        for (int i = 0; i < PAGE_SIZE; i++) {
            if (i < activeOnPage) {
                container.setItem(i, allItems.get(pageOffset + i));
            } else {
                container.setItem(i, makeButton(Items.GRAY_STAINED_GLASS_PANE, " ", ChatFormatting.DARK_GRAY));
            }
        }

        // Bottom control bar (slots 45..53)
        for (int i = 45; i < 54; i++) {
            container.setItem(i, makeButton(Items.BLACK_STAINED_GLASS_PANE, " ", ChatFormatting.DARK_GRAY));
        }
        if (totalPages > 1) {
            container.setItem(45, makeButton(Items.ARROW, "◀ Prev Page", ChatFormatting.YELLOW));
            container.setItem(46, makeButton(Items.PAPER, "Page " + (page + 1) + " / " + totalPages, ChatFormatting.WHITE));
            container.setItem(47, makeButton(Items.ARROW, "Next Page ▶", ChatFormatting.YELLOW));
        }
        container.setItem(49, makeButton(Items.NETHER_STAR, "Upgrades (" + upgrades.size() + "/" + tier.upgradeSlots + ")", ChatFormatting.AQUA));
        container.setItem(50, makeButton(Items.HOPPER, "Sort Backpack", ChatFormatting.GREEN));
        if (upgrades.contains(UpgradeType.CRAFTING)) {
            container.setItem(51, makeButton(Items.CRAFTING_TABLE, "Portable Crafting", ChatFormatting.GOLD));
        }
        if (upgrades.contains(UpgradeType.XP_PUMP)) {
            int xp = BackpackData.getStoredXp(backpack);
            container.setItem(52, makeButton(Items.EXPERIENCE_BOTTLE, "Withdraw XP (" + xp + ")", ChatFormatting.GREEN));
        }
        if (upgrades.contains(UpgradeType.JUKEBOX)) {
            container.setItem(53, makeButton(Items.JUKEBOX, "Play Music Disc", ChatFormatting.LIGHT_PURPLE));
        }

        Component title = Component.empty()
                .append(backpack.getHoverName())
                .append(Component.literal(" [" + (page + 1) + "/" + totalPages + "]").withStyle(ChatFormatting.DARK_GRAY));

        player.openMenu(new SimpleMenuProvider((syncId, inv, p) -> new ChestMenu(MenuType.GENERIC_9x6, syncId, inv, container, 6) {
            private void savePage() {
                for (int i = 0; i < activeOnPage; i++) {
                    allItems.set(pageOffset + i, container.getItem(i).copy());
                }
                BackpackData.saveItems(backpack, allItems, provider);
                onSave.accept(backpack);
            }

            @Override
            public void clicked(int slotId, int button, ClickType clickType, Player clickingPlayer) {
                if (slotId >= activeOnPage && slotId < 45) {
                    return; // Locked slot
                }
                if (slotId >= 45 && slotId < 54) {
                    if (!(clickingPlayer instanceof ServerPlayer sp)) return;
                    savePage();
                    if (slotId == 45 && totalPages > 1) {
                        int prev = (page - 1 + totalPages) % totalPages;
                        openStorage(sp, backpack, prev, onSave);
                    } else if (slotId == 47 && totalPages > 1) {
                        int next = (page + 1) % totalPages;
                        openStorage(sp, backpack, next, onSave);
                    } else if (slotId == 49) {
                        openUpgrades(sp, backpack, onSave);
                    } else if (slotId == 50) {
                        sortItems(allItems);
                        BackpackData.saveItems(backpack, allItems, provider);
                        onSave.accept(backpack);
                        openStorage(sp, backpack, page, onSave);
                    } else if (slotId == 51 && upgrades.contains(UpgradeType.CRAFTING)) {
                        openPortableCrafting(sp);
                    } else if (slotId == 52 && upgrades.contains(UpgradeType.XP_PUMP)) {
                        int stored = BackpackData.getStoredXp(backpack);
                        if (stored > 0) {
                            int take = Math.min(stored, 100);
                            BackpackData.setStoredXp(backpack, stored - take);
                            sp.giveExperiencePoints(take);
                            sp.level().playSound(null, sp.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.0F);
                            onSave.accept(backpack);
                            openStorage(sp, backpack, page, onSave);
                        }
                    } else if (slotId == 53 && upgrades.contains(UpgradeType.JUKEBOX)) {
                        sp.level().playSound(null, sp.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.RECORDS, 1.0F, 1.0F);
                        sp.sendSystemMessage(Component.literal("♪ Jukebox Upgrade: Playing melody!").withStyle(ChatFormatting.LIGHT_PURPLE));
                    }
                    return;
                }
                // Prevent putting a backpack inside itself unless Inception upgrade is installed
                if (slotId >= 0 && slotId < activeOnPage) {
                    ItemStack carried = getCarried();
                    if (carried.getItem() instanceof BackpackItem && !upgrades.contains(UpgradeType.INCEPTION)) {
                        return;
                    }
                }
                super.clicked(slotId, button, clickType, clickingPlayer);
                savePage();
            }

            @Override
            public void removed(Player closingPlayer) {
                savePage();
                super.removed(closingPlayer);
            }
        }, title));
    }

    public static void openUpgrades(ServerPlayer player, ItemStack backpack, Consumer<ItemStack> onSave) {
        if (!(backpack.getItem() instanceof BackpackItem bi)) return;
        BackpackTier tier = bi.getTier();
        var provider = player.level().registryAccess();
        NonNullList<ItemStack> upgrades = BackpackData.loadUpgrades(backpack, tier.upgradeSlots, provider);

        SimpleContainer container = new SimpleContainer(9);
        for (int i = 0; i < 8; i++) {
            if (i < tier.upgradeSlots) {
                container.setItem(i, upgrades.get(i));
            } else {
                container.setItem(i, makeButton(Items.RED_STAINED_GLASS_PANE, "Locked Upgrade Slot", ChatFormatting.RED));
            }
        }
        container.setItem(8, makeButton(Items.CHEST, "◀ Back to Backpack", ChatFormatting.YELLOW));

        Component title = Component.empty()
                .append(backpack.getHoverName())
                .append(Component.literal(" - Upgrades").withStyle(ChatFormatting.AQUA));

        player.openMenu(new SimpleMenuProvider((syncId, inv, p) -> new ChestMenu(MenuType.GENERIC_9x1, syncId, inv, container, 1) {
            private void saveUpgrades() {
                for (int i = 0; i < tier.upgradeSlots; i++) {
                    ItemStack s = container.getItem(i);
                    upgrades.set(i, (s.getItem() instanceof UpgradeItem) ? s.copy() : ItemStack.EMPTY);
                }
                BackpackData.saveUpgrades(backpack, upgrades, provider);
                onSave.accept(backpack);
            }

            @Override
            public void clicked(int slotId, int button, ClickType clickType, Player clickingPlayer) {
                if (slotId >= tier.upgradeSlots && slotId < 8) {
                    return; // Locked upgrade slot
                }
                if (slotId == 8) {
                    saveUpgrades();
                    if (clickingPlayer instanceof ServerPlayer sp) {
                        openStorage(sp, backpack, 0, onSave);
                    }
                    return;
                }
                if (slotId >= 0 && slotId < tier.upgradeSlots) {
                    ItemStack carried = getCarried();
                    if (!carried.isEmpty() && !(carried.getItem() instanceof UpgradeItem)) {
                        return; // Only allow UpgradeItems in upgrade slots
                    }
                }
                super.clicked(slotId, button, clickType, clickingPlayer);
                saveUpgrades();
            }

            @Override
            public void removed(Player closingPlayer) {
                saveUpgrades();
                super.removed(closingPlayer);
            }
        }, title));
    }

    public static void openPortableCrafting(ServerPlayer player) {
        player.openMenu(new SimpleMenuProvider(
                (syncId, inv, p) -> new CraftingMenu(syncId, inv, ContainerLevelAccess.create(p.level(), p.blockPosition())) {
                    @Override
                    public boolean stillValid(Player p2) {
                        return true;
                    }
                },
                Component.translatable("container.crafting")
        ));
    }

    private static void sortItems(NonNullList<ItemStack> items) {
        List<ItemStack> merged = new ArrayList<>();
        for (ItemStack s : items) {
            if (s.isEmpty()) continue;
            ItemStack rem = s.copy();
            for (ItemStack existing : merged) {
                if (ItemStack.isSameItemSameComponents(existing, rem)) {
                    int space = existing.getMaxStackSize() - existing.getCount();
                    if (space > 0) {
                        int add = Math.min(space, rem.getCount());
                        existing.grow(add);
                        rem.shrink(add);
                        if (rem.isEmpty()) break;
                    }
                }
            }
            if (!rem.isEmpty()) merged.add(rem);
        }
        merged.sort(Comparator.comparing(s -> s.getItem().toString()));
        for (int i = 0; i < items.size(); i++) {
            items.set(i, i < merged.size() ? merged.get(i) : ItemStack.EMPTY);
        }
    }
}
