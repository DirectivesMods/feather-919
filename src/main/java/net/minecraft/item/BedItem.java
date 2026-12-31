package net.minecraft.item;

import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.state.BlockState;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.SetBlockFlags;

public class BedItem extends Item {
    public BedItem() {
        this.setCreativeModeTab(CreativeModeTab.DECORATIONS);
    }

    @Override
    public boolean useOn(ItemStack stack, PlayerEntity player, World world, BlockPos pos, Direction face, float faceX, float faceY, float faceZ) {
        if (world.isClient) {
            return true;
        }

        if (face != Direction.UP) {
            return false;
        }

        BlockState blockState = world.getBlockState(pos);
        Block block = blockState.getBlock();
        boolean bl = block.canBeReplaced(world, pos);
        if (!bl) {
            pos = pos.up();
        }

        int i = MathHelper.floor(player.yaw * 4.0F / 360.0F + 0.5) & 3;
        Direction direction = Direction.byIdHorizontal(i);
        BlockPos blockPos = pos.offset(direction);
        if (player.canUseItemOn(pos, face, stack) && player.canUseItemOn(blockPos, face, stack)) {
            boolean bl2 = world.getBlockState(blockPos).getBlock().canBeReplaced(world, blockPos);
            boolean bl3 = bl || world.isAir(pos);
            boolean bl4 = bl2 || world.isAir(blockPos);
            if (bl3 && bl4 && World.hasSolidTop(world, pos.down()) && World.hasSolidTop(world, blockPos.down())) {
                BlockState blockState2 = Blocks.BED
                    .defaultState()
                    .set(BedBlock.OCCUPIED, false)
                    .set(BedBlock.FACING, direction)
                    .set(BedBlock.PART, BedBlock.Part.FOOT);
                if (world.setBlockState(pos, blockState2, SetBlockFlags.NOTIFY_NEIGHBORS | SetBlockFlags.NOTIFY_LISTENERS)) {
                    BlockState blockState3 = blockState2.set(BedBlock.PART, BedBlock.Part.HEAD);
                    world.setBlockState(blockPos, blockState3, SetBlockFlags.NOTIFY_NEIGHBORS | SetBlockFlags.NOTIFY_LISTENERS);
                }

                stack.size--;
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }
}
