package com.nohackplayer.sophisticatedbackpacks;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Executes all active Sophisticated Backpacks upgrades every 10 ticks per player.
 */
public final class UpgradeEngine {
    private static int tickCounter = 0;

    private static final Map<Item, Item> COMPACT_9_TO_1 = Map.ofEntries(
            Map.entry(Items.IRON_NUGGET, Items.IRON_INGOT),
            Map.entry(Items.GOLD_NUGGET, Items.GOLD_INGOT),
            Map.entry(Items.IRON_INGOT, Items.IRON_BLOCK),
            Map.entry(Items.GOLD_INGOT, Items.GOLD_BLOCK),
            Map.entry(Items.COPPER_INGOT, Items.COPPER_BLOCK),
            Map.entry(Items.DIAMOND, Items.DIAMOND_BLOCK),
            Map.entry(Items.EMERALD, Items.EMERALD_BLOCK),
            Map.entry(Items.COAL, Items.COAL_BLOCK),
            Map.entry(Items.REDSTONE, Items.REDSTONE_BLOCK),
            Map.entry(Items.LAPIS_LAZULI, Items.LAPIS_BLOCK),
            Map.entry(Items.RAW_IRON, Items.RAW_IRON_BLOCK),
            Map.entry(Items.RAW_GOLD, Items.RAW_GOLD_BLOCK),
            Map.entry(Items.RAW_COPPER, Items.RAW_COPPER_BLOCK),
            Map.entry(Items.WHEAT, Items.HAY_BLOCK),
            Map.entry(Items.SLIME_BALL, Items.SLIME_BLOCK),
            Map.entry(Items.BONE_MEAL, Items.BONE_BLOCK)
    );

    private static final Map<Item, Item> SMELT_MAP = Map.ofEntries(
            Map.entry(Items.RAW_IRON, Items.IRON_INGOT),
            Map.entry(Items.RAW_GOLD, Items.GOLD_INGOT),
            Map.entry(Items.RAW_COPPER, Items.COPPER_INGOT),
            Map.entry(Items.BEEF, Items.COOKED_BEEF),
            Map.entry(Items.PORKCHOP, Items.COOKED_PORKCHOP),
            Map.entry(Items.CHICKEN, Items.COOKED_CHICKEN),
            Map.entry(Items.MUTTON, Items.COOKED_MUTTON),
            Map.entry(Items.COD, Items.COOKED_COD),
            Map.entry(Items.SALMON, Items.COOKED_SALMON),
            Map.entry(Items.POTATO, Items.BAKED_POTATO),
            Map.entry(Items.SAND, Items.GLASS),
            Map.entry(Items.COBBLESTONE, Items.STONE)
    );

    private static final Set<Item> VOID_JUNK = Set.of(
            Items.COBBLESTONE, Items.COBBLED_DEEPSLATE, Items.DIRT, Items.GRAVEL,
            Items.NETHERRACK, Items.TUFF, Items.ANDESITE, Items.DIORITE, Items.GRANITE
    );

    private UpgradeEngine() {}

    public static void onServerTick(MinecraftServer server) {
        tickCounter++;
        if (tickCounter % 10 != 0) return;

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.isAlive() || player.isSpectator()) continue;
            tickPlayerBackpacks(player);
        }
    }

    public static ItemStack findPrimaryBackpack(ServerPlayer player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.getItem() instanceof BackpackItem) return chest;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.getItem() instanceof BackpackItem) return s;
        }
        return ItemStack.EMPTY;
    }

    private static void tickPlayerBackpacks(ServerPlayer player) {
        ItemStack bp = findPrimaryBackpack(player);
        if (bp.isEmpty() || !(bp.getItem() instanceof BackpackItem bi)) return;

        var provider = player.level().registryAccess();
        Set<UpgradeType> upgrades = BackpackData.getInstalledUpgrades(bp, provider);
        if (upgrades.isEmpty()) return;

        // 1. Magnet / Advanced Magnet / Pickup Upgrade
        double magnetRadius = 0.0;
        if (upgrades.contains(UpgradeType.ADVANCED_MAGNET)) magnetRadius = 12.0;
        else if (upgrades.contains(UpgradeType.MAGNET)) magnetRadius = 5.0;
        else if (upgrades.contains(UpgradeType.PICKUP)) magnetRadius = 2.0;

        if (magnetRadius > 0.0) {
            AABB box = player.getBoundingBox().inflate(magnetRadius);
            List<ItemEntity> drops = player.level().getEntitiesOfClass(ItemEntity.class, box,
                    e -> e.isAlive() && !e.hasPickUpDelay() && !e.getItem().isEmpty());
            for (ItemEntity drop : drops) {
                ItemStack rem = BackpackData.insertItem(bp, drop.getItem(), provider);
                if (rem.isEmpty()) {
                    drop.discard();
                } else if (rem.getCount() != drop.getItem().getCount()) {
                    drop.setItem(rem);
                }
            }
        }

        // 2. XP Pump Upgrade
        if (upgrades.contains(UpgradeType.XP_PUMP)) {
            AABB xpBox = player.getBoundingBox().inflate(6.0);
            List<ExperienceOrb> orbs = player.level().getEntitiesOfClass(ExperienceOrb.class, xpBox, ExperienceOrb::isAlive);
            int gained = 0;
            for (ExperienceOrb orb : orbs) {
                gained += orb.getValue();
                orb.discard();
            }
            if (gained > 0) {
                BackpackData.setStoredXp(bp, BackpackData.getStoredXp(bp) + gained);
            }
        }

        // Load items once for internal upgrades
        NonNullList<ItemStack> items = BackpackData.loadItems(bp, bi.getTier().slots, provider);
        boolean modified = false;

        // 3. Feeding / Advanced Feeding Upgrade
        boolean advFeed = upgrades.contains(UpgradeType.ADVANCED_FEEDING);
        boolean feed = advFeed || upgrades.contains(UpgradeType.FEEDING);
        if (feed && (player.getFoodData().getFoodLevel() <= 16 || (advFeed && player.getHealth() < player.getMaxHealth() && player.getFoodData().needsFood()))) {
            for (int i = 0; i < items.size(); i++) {
                ItemStack s = items.get(i);
                FoodProperties fp = s.get(DataComponents.FOOD);
                if (!s.isEmpty() && fp != null) {
                    player.getFoodData().eat(fp);
                    s.shrink(1);
                    if (s.isEmpty()) items.set(i, ItemStack.EMPTY);
                    player.level().playSound(null, player.blockPosition(), SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 0.5F, 1.0F);
                    modified = true;
                    break;
                }
            }
        }

        // 4. Compacting Upgrade (every 40 ticks)
        if (tickCounter % 40 == 0 && upgrades.contains(UpgradeType.COMPACTING)) {
            for (int i = 0; i < items.size(); i++) {
                ItemStack s = items.get(i);
                if (!s.isEmpty() && s.getCount() >= 9 && COMPACT_9_TO_1.containsKey(s.getItem())) {
                    Item target = COMPACT_9_TO_1.get(s.getItem());
                    int crafts = s.getCount() / 9;
                    s.shrink(crafts * 9);
                    if (s.isEmpty()) items.set(i, ItemStack.EMPTY);
                    insertIntoList(items, new ItemStack(target, crafts));
                    modified = true;
                }
            }
        }

        // 5. Smelting Upgrade (every 60 ticks)
        if (tickCounter % 60 == 0 && upgrades.contains(UpgradeType.SMELTING)) {
            int fuelSlot = -1;
            for (int i = 0; i < items.size(); i++) {
                Item it = items.get(i).getItem();
                if (it == Items.COAL || it == Items.CHARCOAL) {
                    fuelSlot = i;
                    break;
                }
            }
            if (fuelSlot >= 0) {
                for (int i = 0; i < items.size(); i++) {
                    ItemStack s = items.get(i);
                    if (!s.isEmpty() && SMELT_MAP.containsKey(s.getItem())) {
                        Item result = SMELT_MAP.get(s.getItem());
                        int amt = Math.min(8, s.getCount());
                        s.shrink(amt);
                        if (s.isEmpty()) items.set(i, ItemStack.EMPTY);
                        items.get(fuelSlot).shrink(1);
                        if (items.get(fuelSlot).isEmpty()) items.set(fuelSlot, ItemStack.EMPTY);
                        insertIntoList(items, new ItemStack(result, amt));
                        modified = true;
                        break;
                    }
                }
            }
        }

        // 6. Refill Upgrade
        if (upgrades.contains(UpgradeType.REFILL)) {
            ItemStack main = player.getMainHandItem();
            if (!main.isEmpty() && main.isStackable() && main.getCount() <= 8) {
                for (int i = 0; i < items.size(); i++) {
                    ItemStack s = items.get(i);
                    if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, main)) {
                        int need = main.getMaxStackSize() - main.getCount();
                        int take = Math.min(need, s.getCount());
                        main.grow(take);
                        s.shrink(take);
                        if (s.isEmpty()) items.set(i, ItemStack.EMPTY);
                        modified = true;
                        break;
                    }
                }
            }
        }

        // 7. Void Upgrade (clears junk when >85% full)
        if (tickCounter % 40 == 0 && upgrades.contains(UpgradeType.VOID)) {
            int used = 0;
            for (ItemStack s : items) if (!s.isEmpty()) used++;
            if (used >= (int) (items.size() * 0.85)) {
                for (int i = 0; i < items.size(); i++) {
                    if (!items.get(i).isEmpty() && VOID_JUNK.contains(items.get(i).getItem())) {
                        items.set(i, ItemStack.EMPTY);
                        modified = true;
                    }
                }
            }
        }

        if (modified) {
            BackpackData.saveItems(bp, items, provider);
        }
    }

    private static void insertIntoList(NonNullList<ItemStack> items, ItemStack toInsert) {
        ItemStack rem = toInsert.copy();
        for (int i = 0; i < items.size() && !rem.isEmpty(); i++) {
            ItemStack s = items.get(i);
            if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, rem)) {
                int space = s.getMaxStackSize() - s.getCount();
                if (space > 0) {
                    int add = Math.min(space, rem.getCount());
                    s.grow(add);
                    rem.shrink(add);
                }
            }
        }
        for (int i = 0; i < items.size() && !rem.isEmpty(); i++) {
            if (items.get(i).isEmpty()) {
                items.set(i, rem.split(Math.min(rem.getMaxStackSize(), rem.getCount())));
            }
        }
    }
}
