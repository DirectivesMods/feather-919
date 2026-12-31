package net.minecraft.item;

import net.minecraft.block.Block;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.property.Property;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.SetBlockFlags;

public class SlabItem extends BlockItem {
    private final SlabBlock singleSlab;
    private final SlabBlock doubleSlab;

    public SlabItem(Block block, SlabBlock singleSlab, SlabBlock doubleSlab) {
        super(block);
        this.singleSlab = singleSlab;
        this.doubleSlab = doubleSlab;
        this.setMaxDamage(0);
        this.setHasCustomData(true);
    }

    @Override
    public int getBlockMetadata(int metadata) {
        return metadata;
    }

    @Override
    public String getTranslationKey(ItemStack stack) {
        return this.singleSlab.getName(stack.getMetadata());
    }

    @Override
    public boolean useOn(ItemStack stack, PlayerEntity player, World world, BlockPos pos, Direction face, float faceX, float faceY, float faceZ) {
        if (stack.size == 0) {
            return false;
        }

        if (!player.canUseItemOn(pos.offset(face), face, stack)) {
            return false;
        }

        Object object = this.singleSlab.getVariant(stack);
        BlockState blockState = world.getBlockState(pos);
        if (blockState.getBlock() == this.singleSlab) {
            Property property = this.singleSlab.getVariantProperty();
            Comparable comparable = blockState.get(property);
            SlabBlock.Half half = blockState.get(SlabBlock.HALF);
            if ((face == Direction.UP && half == SlabBlock.Half.BOTTOM || face == Direction.DOWN && half == SlabBlock.Half.TOP) && comparable == object) {
                BlockState blockState2 = this.doubleSlab.defaultState().set(property, comparable);
                if (world.isUnobstructed(this.doubleSlab.getCollisionShape(world, pos, blockState2))
                    && world.setBlockState(pos, blockState2, SetBlockFlags.NOTIFY_NEIGHBORS | SetBlockFlags.NOTIFY_LISTENERS)) {
                    world.playSound(
                        pos.getX() + 0.5F,
                        pos.getY() + 0.5F,
                        pos.getZ() + 0.5F,
                        this.doubleSlab.sounds.getPlaceSound(),
                        (this.doubleSlab.sounds.getVolume() + 1.0F) / 2.0F,
                        this.doubleSlab.sounds.getPitch() * 0.8F
                    );
                    stack.size--;
                }

                return true;
            }
        }

        return this.combineSlabs(stack, world, pos.offset(face), object) ? true : super.useOn(stack, player, world, pos, face, faceX, faceY, faceZ);
    }

    @Override
    public boolean onPlace(World world, BlockPos pos, Direction dir, PlayerEntity player, ItemStack stack) {
        BlockPos blockPos = pos;
        Property property = this.singleSlab.getVariantProperty();
        Object object = this.singleSlab.getVariant(stack);
        BlockState blockState = world.getBlockState(pos);
        if (blockState.getBlock() == this.singleSlab) {
            boolean bl = blockState.get(SlabBlock.HALF) == SlabBlock.Half.TOP;
            if ((dir == Direction.UP && !bl || dir == Direction.DOWN && bl) && object == blockState.get(property)) {
                return true;
            }
        }

        pos = pos.offset(dir);
        BlockState blockState2 = world.getBlockState(pos);
        return blockState2.getBlock() == this.singleSlab && object == blockState2.get(property) ? true : super.onPlace(world, blockPos, dir, player, stack);
    }

    private boolean combineSlabs(ItemStack item, World player, BlockPos world, Object variant) {
        BlockState blockState = player.getBlockState(world);
        if (blockState.getBlock() == this.singleSlab) {
            Comparable comparable = blockState.get((Property)this.singleSlab.getVariantProperty());
            if (comparable == variant) {
                BlockState blockState2 = this.doubleSlab.defaultState().set((Property)this.singleSlab.getVariantProperty(), comparable);
                if (player.isUnobstructed(this.doubleSlab.getCollisionShape(player, world, blockState2))
                    && player.setBlockState(world, blockState2, SetBlockFlags.NOTIFY_NEIGHBORS | SetBlockFlags.NOTIFY_LISTENERS)) {
                    player.playSound(
                        world.getX() + 0.5F,
                        world.getY() + 0.5F,
                        world.getZ() + 0.5F,
                        this.doubleSlab.sounds.getPlaceSound(),
                        (this.doubleSlab.sounds.getVolume() + 1.0F) / 2.0F,
                        this.doubleSlab.sounds.getPitch() * 0.8F
                    );
                    item.size--;
                }

                return true;
            }
        }

        return false;
    }
}
