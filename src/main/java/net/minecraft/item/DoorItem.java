package net.minecraft.item;

import net.minecraft.block.Block;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.state.BlockState;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.SetBlockFlags;

public class DoorItem extends Item {
    private Block block;

    public DoorItem(Block block) {
        this.block = block;
        this.setCreativeModeTab(CreativeModeTab.REDSTONE);
    }

    @Override
    public boolean useOn(ItemStack stack, PlayerEntity player, World world, BlockPos pos, Direction face, float faceX, float faceY, float faceZ) {
        if (face != Direction.UP) {
            return false;
        }

        BlockState blockState = world.getBlockState(pos);
        Block block = blockState.getBlock();
        if (!block.canBeReplaced(world, pos)) {
            pos = pos.offset(face);
        }

        if (!player.canUseItemOn(pos, face, stack)) {
            return false;
        }

        if (!this.block.canBePlaced(world, pos)) {
            return false;
        }

        place(world, pos, Direction.byRotation(player.yaw), this.block);
        stack.size--;
        return true;
    }

    public static void place(World world, BlockPos pos, Direction facing, Block block) {
        BlockPos blockPos = pos.offset(facing.clockwiseY());
        BlockPos blockPos2 = pos.offset(facing.counterClockwiseY());
        int i = (world.getBlockState(blockPos2).getBlock().isSolid() ? 1 : 0) + (world.getBlockState(blockPos2.up()).getBlock().isSolid() ? 1 : 0);
        int j = (world.getBlockState(blockPos).getBlock().isSolid() ? 1 : 0) + (world.getBlockState(blockPos.up()).getBlock().isSolid() ? 1 : 0);
        boolean bl = world.getBlockState(blockPos2).getBlock() == block || world.getBlockState(blockPos2.up()).getBlock() == block;
        boolean bl2 = world.getBlockState(blockPos).getBlock() == block || world.getBlockState(blockPos.up()).getBlock() == block;
        boolean bl3 = false;
        if (bl && !bl2 || j > i) {
            bl3 = true;
        }

        BlockPos blockPos3 = pos.up();
        BlockState blockState = block.defaultState().set(DoorBlock.FACING, facing).set(DoorBlock.HINGE, bl3 ? DoorBlock.Hinge.RIGHT : DoorBlock.Hinge.LEFT);
        world.setBlockState(pos, blockState.set(DoorBlock.HALF, DoorBlock.Half.LOWER), SetBlockFlags.NOTIFY_LISTENERS);
        world.setBlockState(blockPos3, blockState.set(DoorBlock.HALF, DoorBlock.Half.UPPER), SetBlockFlags.NOTIFY_LISTENERS);
        world.updateNeighbors(pos, block);
        world.updateNeighbors(blockPos3, block);
    }
}
