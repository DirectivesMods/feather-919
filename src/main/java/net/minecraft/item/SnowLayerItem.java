package net.minecraft.item;

import net.minecraft.block.Block;
import net.minecraft.block.SnowLayerBlock;
import net.minecraft.block.state.BlockState;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.SetBlockFlags;

public class SnowLayerItem extends BlockItem {
    public SnowLayerItem(Block block) {
        super(block);
        this.setMaxDamage(0);
        this.setHasCustomData(true);
    }

    @Override
    public boolean useOn(ItemStack stack, PlayerEntity player, World world, BlockPos pos, Direction face, float faceX, float faceY, float faceZ) {
        if (stack.size == 0) {
            return false;
        }

        if (!player.canUseItemOn(pos, face, stack)) {
            return false;
        }

        BlockState blockState = world.getBlockState(pos);
        Block block = blockState.getBlock();
        BlockPos blockPos = pos;
        if ((face != Direction.UP || block != this.block) && !block.canBeReplaced(world, pos)) {
            blockPos = pos.offset(face);
            blockState = world.getBlockState(blockPos);
            block = blockState.getBlock();
        }

        if (block == this.block) {
            int i = blockState.get(SnowLayerBlock.LAYERS);
            if (i <= 7) {
                BlockState blockState2 = blockState.set(SnowLayerBlock.LAYERS, i + 1);
                Box box = this.block.getCollisionShape(world, blockPos, blockState2);
                if (box != null && world.isUnobstructed(box) && world.setBlockState(blockPos, blockState2, SetBlockFlags.NOTIFY_LISTENERS)) {
                    world.playSound(
                        blockPos.getX() + 0.5F,
                        blockPos.getY() + 0.5F,
                        blockPos.getZ() + 0.5F,
                        this.block.sounds.getPlaceSound(),
                        (this.block.sounds.getVolume() + 1.0F) / 2.0F,
                        this.block.sounds.getPitch() * 0.8F
                    );
                    stack.size--;
                    return true;
                }
            }
        }

        return super.useOn(stack, player, world, blockPos, face, faceX, faceY, faceZ);
    }

    @Override
    public int getBlockMetadata(int metadata) {
        return metadata;
    }
}
