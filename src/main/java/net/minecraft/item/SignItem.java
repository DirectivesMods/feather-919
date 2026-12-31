package net.minecraft.item;

import net.minecraft.block.Blocks;
import net.minecraft.block.StandingSignBlock;
import net.minecraft.block.WallSignBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.SetBlockFlags;

public class SignItem extends Item {
    public SignItem() {
        this.maxStackSize = 16;
        this.setCreativeModeTab(CreativeModeTab.DECORATIONS);
    }

    @Override
    public boolean useOn(ItemStack stack, PlayerEntity player, World world, BlockPos pos, Direction face, float faceX, float faceY, float faceZ) {
        if (face == Direction.DOWN) {
            return false;
        }

        if (!world.getBlockState(pos).getBlock().getMaterial().isSolid()) {
            return false;
        }

        pos = pos.offset(face);
        if (!player.canUseItemOn(pos, face, stack)) {
            return false;
        }

        if (!Blocks.STANDING_SIGN.canBePlaced(world, pos)) {
            return false;
        }

        if (world.isClient) {
            return true;
        }

        if (face == Direction.UP) {
            int i = MathHelper.floor((player.yaw + 180.0F) * 16.0F / 360.0F + 0.5) & 15;
            world.setBlockState(
                pos, Blocks.STANDING_SIGN.defaultState().set(StandingSignBlock.ROTATION, i), SetBlockFlags.NOTIFY_NEIGHBORS | SetBlockFlags.NOTIFY_LISTENERS
            );
        } else {
            world.setBlockState(
                pos, Blocks.WALL_SIGN.defaultState().set(WallSignBlock.FACING, face), SetBlockFlags.NOTIFY_NEIGHBORS | SetBlockFlags.NOTIFY_LISTENERS
            );
        }

        stack.size--;
        BlockEntity blockEntity = world.getBlockEntity(pos);
        if (blockEntity instanceof SignBlockEntity && !BlockItem.setBlockNbt(world, player, pos, stack)) {
            player.openSignEditor((SignBlockEntity)blockEntity);
        }

        return true;
    }
}
