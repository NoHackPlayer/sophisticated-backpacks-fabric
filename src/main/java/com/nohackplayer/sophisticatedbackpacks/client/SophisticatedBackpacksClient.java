package com.nohackplayer.sophisticatedbackpacks.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.nohackplayer.sophisticatedbackpacks.BackpackNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;

public class SophisticatedBackpacksClient implements ClientModInitializer {
    private static KeyMapping openBackpackKey;

    @Override
    public void onInitializeClient() {
        openBackpackKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.sophisticatedbackpacks.open_backpack",
                InputConstants.KEY_B,
                KeyMapping.Category.INVENTORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openBackpackKey.consumeClick()) {
                if (client.player != null) {
                    int action = client.player.isShiftKeyDown()
                            ? BackpackNetworking.ACTION_OPEN_UPGRADES
                            : BackpackNetworking.ACTION_OPEN_STORAGE;
                    ClientPlayNetworking.send(new BackpackNetworking.OpenBackpackPayload(action));
                }
            }
        });
    }
}
