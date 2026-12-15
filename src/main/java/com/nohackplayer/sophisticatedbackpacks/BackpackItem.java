package com.nohackplayer.sophisticatedbackpacks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class BackpackItem extends Item {
    private final BackpackTier tier;

    public BackpackItem(BackpackTier tier, Properties props) {
        super(props);
        this.tier = tier;
    }

    public BackpackTier getTier() {
        return tier;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            if (sp.isShiftKeyDown()) {
                BackpackMenus.openUpgrades(sp, stack, updated -> {});
            } else {
                BackpackMenus.openStorage(sp, stack, 0, updated -> {});
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;
        Level level = ctx.getLevel();
        ItemStack stack = ctx.getItemInHand();

        if (player.isShiftKeyDown()) {
            BlockPos placePos = ctx.getClickedPos().relative(ctx.getClickedFace());
            if (level.getBlockState(placePos).canBeReplaced()) {
                if (!level.isClientSide()) {
                    Direction facing = player.getDirection().getOpposite();
                    BlockState bs = ModBlocks.BACKPACK_BLOCK.defaultBlockState().setValue(BackpackBlock.FACING, facing);
                    level.setBlock(placePos, bs, 3);
                    PlacedBackpackStore.put(level, placePos, stack.copyWithCount(1));
                    level.playSound(null, placePos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                }
                return InteractionResult.SUCCESS;
            }
        }

        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            BackpackMenus.openStorage(sp, stack, 0, updated -> {});
        }
        return InteractionResult.SUCCESS;
    }
}
