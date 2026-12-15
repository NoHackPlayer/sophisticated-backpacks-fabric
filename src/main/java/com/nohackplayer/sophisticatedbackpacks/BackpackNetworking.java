package com.nohackplayer.sophisticatedbackpacks;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public final class BackpackNetworking {
    public static final int ACTION_OPEN_STORAGE = 0;
    public static final int ACTION_OPEN_UPGRADES = 1;

    public record OpenBackpackPayload(int action) implements CustomPacketPayload {
        public static final Type<OpenBackpackPayload> TYPE = new Type<>(
                Identifier.fromNamespaceAndPath(SophisticatedBackpacksMod.MOD_ID, "open_backpack")
        );
        public static final StreamCodec<FriendlyByteBuf, OpenBackpackPayload> CODEC = StreamCodec.of(
                (buf, payload) -> buf.writeVarInt(payload.action()),
                buf -> new OpenBackpackPayload(buf.readVarInt())
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private BackpackNetworking() {}

    public static void registerServer() {
        PayloadTypeRegistry.serverboundPlay().register(OpenBackpackPayload.TYPE, OpenBackpackPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(OpenBackpackPayload.TYPE, (payload, ctx) -> {
            ctx.server().execute(() -> {
                var player = ctx.player();
                ItemStack bp = UpgradeEngine.findPrimaryBackpack(player);
                if (bp.isEmpty()) {
                    player.sendSystemMessage(Component.translatable("message.sophisticatedbackpacks.no_backpack")
                            .withStyle(ChatFormatting.YELLOW));
                    return;
                }
                if (payload.action() == ACTION_OPEN_UPGRADES) {
                    BackpackMenus.openUpgrades(player, bp, updated -> {});
                } else {
                    BackpackMenus.openStorage(player, bp, 0, updated -> {});
                }
            });
        });
    }
}
