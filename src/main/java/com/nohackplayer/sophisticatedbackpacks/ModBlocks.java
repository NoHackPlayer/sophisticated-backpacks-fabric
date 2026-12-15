package com.nohackplayer.sophisticatedbackpacks;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public final class ModBlocks {
    public static final Block BACKPACK_BLOCK = registerBackpackBlock();

    private ModBlocks() {}

    private static Block registerBackpackBlock() {
        Identifier id = Identifier.fromNamespaceAndPath(SophisticatedBackpacksMod.MOD_ID, "backpack_block");
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id);
        Block block = new BackpackBlock(BlockBehaviour.Properties.of()
                .setId(key)
                .strength(0.8F, 6.0F)
                .sound(SoundType.WOOL)
                .mapColor(MapColor.COLOR_BROWN)
                .noOcclusion());
        return Registry.register(BuiltInRegistries.BLOCK, key, block);
    }

    public static void initialize() {}
}
