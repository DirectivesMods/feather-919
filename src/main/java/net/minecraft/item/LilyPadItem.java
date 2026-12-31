package net.minecraft.item;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.LiquidBlock;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.stat.Stats;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.HitResult;
import net.minecraft.world.World;

public class LilyPadItem extends PlantBlockItem {
    public LilyPadItem(Block block) {
        super(block, false);
    }

    @Override
    public ItemStack startUsing(ItemStack stack, World world, PlayerEntity player) {
        HitResult hitResult = this.getUseTarget(world, player, true);
        if (hitResult == null) {
            return stack;
        }

        if (hitResult.type == HitResult.Type.BLOCK) {
            BlockPos blockPos = hitResult.getPos();
            if (!world.canModify(player, blockPos)) {
                return stack;
            }

            if (!player.canUseItemOn(blockPos.offset(hitResult.face), hitResult.face, stack)) {
                return stack;
            }

            BlockPos blockPos2 = blockPos.up();
            BlockState blockState = world.getBlockState(blockPos);
            if (blockState.getBlock().getMaterial() == Material.WATER && blockState.get(LiquidBlock.LEVEL) == 0 && world.isAir(blockPos2)) {
                world.setBlockState(blockPos2, Blocks.LILY_PAD.defaultState());
                if (!player.abilities.creativeMode) {
                    stack.size--;
                }

                player.incrementStat(Stats.ITEMS_USED[Item.getId(this)]);
            }
        }

        return stack;
    }

    @Override
    public int getColorTint(ItemStack stack, int tint) {
        return Blocks.LILY_PAD.getColor(Blocks.LILY_PAD.getStateFromMetadata(stack.getMetadata()));
    }
}
