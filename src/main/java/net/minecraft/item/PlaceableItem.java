package net.minecraft.item;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.SnowLayerBlock;
import net.minecraft.block.state.BlockState;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.SetBlockFlags;

public class PlaceableItem extends Item {
    private Block block;

    public PlaceableItem(Block block) {
        this.block = block;
    }

    @Override
    public boolean useOn(ItemStack stack, PlayerEntity player, World world, BlockPos pos, Direction face, float faceX, float faceY, float faceZ) {
        BlockState blockState = world.getBlockState(pos);
        Block block = blockState.getBlock();
        if (block == Blocks.SNOW_LAYER && blockState.get(SnowLayerBlock.LAYERS) < 1) {
            face = Direction.UP;
        } else if (!block.canBeReplaced(world, pos)) {
            pos = pos.offset(face);
        }

        if (!player.canUseItemOn(pos, face, stack)) {
            return false;
        }

        if (stack.size == 0) {
            return false;
        }

        if (world.canPlace(this.block, pos, false, face, null, stack)) {
            BlockState blockState2 = this.block.getPlacementState(world, pos, face, faceX, faceY, faceZ, 0, player);
            if (world.setBlockState(pos, blockState2, SetBlockFlags.NOTIFY_NEIGHBORS | SetBlockFlags.NOTIFY_LISTENERS)) {
                blockState2 = world.getBlockState(pos);
                if (blockState2.getBlock() == this.block) {
                    BlockItem.setBlockNbt(world, player, pos, stack);
                    blockState2.getBlock().onPlaced(world, pos, blockState2, player, stack);
                }

                world.playSound(
                    pos.getX() + 0.5F,
                    pos.getY() + 0.5F,
                    pos.getZ() + 0.5F,
                    this.block.sounds.getPlaceSound(),
                    (this.block.sounds.getVolume() + 1.0F) / 2.0F,
                    this.block.sounds.getPitch() * 0.8F
                );
                stack.size--;
                return true;
            }
        }

        return false;
    }
}
