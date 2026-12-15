package com.nohackplayer.sophisticatedbackpacks;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SophisticatedBackpacksMod implements ModInitializer {
    public static final String MOD_ID = "sophisticatedbackpacks";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModBlocks.initialize();
        ModItems.initialize();
        BackpackNetworking.registerServer();

        ServerLifecycleEvents.SERVER_STARTED.register(PlacedBackpackStore::load);
        ServerTickEvents.END_SERVER_TICK.register(UpgradeEngine::onServerTick);

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("bp")
                    .executes(ctx -> {
                        var player = ctx.getSource().getPlayerOrException();
                        ItemStack bp = UpgradeEngine.findPrimaryBackpack(player);
                        if (bp.isEmpty()) {
                            player.sendSystemMessage(Component.translatable("message.sophisticatedbackpacks.no_backpack")
                                    .withStyle(ChatFormatting.YELLOW));
                            return 0;
                        }
                        BackpackMenus.openStorage(player, bp, 0, updated -> {});
                        return 1;
                    })
                    .then(Commands.literal("upgrades").executes(ctx -> {
                        var player = ctx.getSource().getPlayerOrException();
                        ItemStack bp = UpgradeEngine.findPrimaryBackpack(player);
                        if (bp.isEmpty()) {
                            player.sendSystemMessage(Component.translatable("message.sophisticatedbackpacks.no_backpack")
                                    .withStyle(ChatFormatting.YELLOW));
                            return 0;
                        }
                        BackpackMenus.openUpgrades(player, bp, updated -> {});
                        return 1;
                    }))
            );
        });

        LOGGER.info("[SophisticatedBackpacks] Initialized Fabric 26.3 edition ({} backpacks, {} upgrades).",
                ModItems.BACKPACKS.size(), ModItems.UPGRADES.size());
    }
}
