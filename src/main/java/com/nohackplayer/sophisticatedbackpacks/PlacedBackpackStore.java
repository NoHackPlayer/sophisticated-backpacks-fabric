package com.nohackplayer.sophisticatedbackpacks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Persists backpacks placed in the world as blocks, preserving all contents, upgrades, and colors.
 */
public final class PlacedBackpackStore {
    private static final Map<String, ItemStack> PLACED = new ConcurrentHashMap<>();
    private static Path dataFile;

    private PlacedBackpackStore() {}

    private static String key(Level level, BlockPos pos) {
        return level.dimension().identifier().toString() + "|" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    public static void load(MinecraftServer server) {
        PLACED.clear();
        dataFile = server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("sophisticatedbackpacks_placed.dat");
        if (!Files.exists(dataFile)) return;
        try {
            CompoundTag root = NbtIo.readCompressed(dataFile, NbtAccounter.unlimitedHeap());
            ListTag list = root.getListOrEmpty("Entries");
            var ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag e = list.getCompoundOrEmpty(i);
                String k = e.getStringOr("Key", "");
                Tag itemTag = e.get("Stack");
                if (!k.isEmpty() && itemTag != null) {
                    ItemStack.CODEC.parse(ops, itemTag).result().ifPresent(s -> PLACED.put(k, s));
                }
            }
        } catch (Exception ignored) {
        }
    }

    public static void save(HolderLookup.Provider provider) {
        if (dataFile == null) return;
        try {
            Files.createDirectories(dataFile.getParent());
            CompoundTag root = new CompoundTag();
            ListTag list = new ListTag();
            var ops = provider.createSerializationContext(NbtOps.INSTANCE);
            for (Map.Entry<String, ItemStack> entry : PLACED.entrySet()) {
                if (entry.getValue().isEmpty()) continue;
                ItemStack.CODEC.encodeStart(ops, entry.getValue()).result().ifPresent(encoded -> {
                    CompoundTag e = new CompoundTag();
                    e.putString("Key", entry.getKey());
                    e.put("Stack", encoded);
                    list.add(e);
                });
            }
            root.put("Entries", list);
            NbtIo.writeCompressed(root, dataFile);
        } catch (Exception ignored) {
        }
    }

    public static void put(Level level, BlockPos pos, ItemStack stack) {
        PLACED.put(key(level, pos), stack.copy());
        save(level.registryAccess());
    }

    public static ItemStack get(Level level, BlockPos pos) {
        return PLACED.getOrDefault(key(level, pos), ItemStack.EMPTY);
    }

    public static ItemStack remove(Level level, BlockPos pos) {
        ItemStack removed = PLACED.remove(key(level, pos));
        save(level.registryAccess());
        return removed != null ? removed : ItemStack.EMPTY;
    }
}
