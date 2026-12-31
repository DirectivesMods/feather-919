package net.minecraft.item;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

public class RedstoneItem extends Item {
    public RedstoneItem() {
        this.setCreativeModeTab(CreativeModeTab.REDSTONE);
    }

    @Override
    public boolean useOn(ItemStack stack, PlayerEntity player, World world, BlockPos pos, Direction face, float faceX, float faceY, float faceZ) {
        boolean bl = world.getBlockState(pos).getBlock().canBeReplaced(world, pos);
        BlockPos blockPos = bl ? pos : pos.offset(face);
        if (!player.canUseItemOn(blockPos, face, stack)) {
            return false;
        } else {
            Block block = world.getBlockState(blockPos).getBlock();
            if (!world.canPlace(block, blockPos, false, face, null, stack)) {
                return false;
            } else if (Blocks.REDSTONE_WIRE.canBePlaced(world, blockPos)) {
                stack.size--;
                world.setBlockState(blockPos, Blocks.REDSTONE_WIRE.defaultState());
                return true;
            } else {
                return false;
            }
        }
    }
}
