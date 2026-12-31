package net.minecraft.item;

import net.minecraft.block.AbstractRailBlock;
import net.minecraft.block.DispenserBlock;
import net.minecraft.block.dispenser.DispenseBehavior;
import net.minecraft.block.dispenser.DispenseItemBehavior;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.IBlockSource;
import net.minecraft.world.World;

public class MinecartItem extends Item {
    private static final DispenseBehavior DISPENSE_BEHAVIOR = new DispenseItemBehavior() {
        private final DispenseItemBehavior fallback = new DispenseItemBehavior();

        @Override
        public ItemStack dispenseItem(IBlockSource source, ItemStack item) {
            Direction direction = DispenserBlock.getDirection(source.getBlockMetadata());
            World world = source.getWorld();
            double d = source.getX() + direction.getOffsetX() * 1.125;
            double e = Math.floor(source.getY()) + direction.getOffsetY();
            double f = source.getZ() + direction.getOffsetZ() * 1.125;
            BlockPos blockPos = source.getPos().offset(direction);
            BlockState blockState = world.getBlockState(blockPos);
            AbstractRailBlock.Shape shape = blockState.getBlock() instanceof AbstractRailBlock
                ? blockState.get(((AbstractRailBlock)blockState.getBlock()).getShapeProperty())
                : AbstractRailBlock.Shape.NORTH_SOUTH;
            double g;
            if (AbstractRailBlock.isRail(blockState)) {
                if (shape.isAscending()) {
                    g = 0.6;
                } else {
                    g = 0.1;
                }
            } else {
                if (blockState.getBlock().getMaterial() != Material.AIR || !AbstractRailBlock.isRail(world.getBlockState(blockPos.down()))) {
                    return this.fallback.dispense(source, item);
                }

                BlockState blockState2 = world.getBlockState(blockPos.down());
                AbstractRailBlock.Shape shape2 = blockState2.getBlock() instanceof AbstractRailBlock
                    ? blockState2.get(((AbstractRailBlock)blockState2.getBlock()).getShapeProperty())
                    : AbstractRailBlock.Shape.NORTH_SOUTH;
                if (direction != Direction.DOWN && shape2.isAscending()) {
                    g = -0.4;
                } else {
                    g = -0.9;
                }
            }

            MinecartEntity minecartEntity = MinecartEntity.create(world, d, e + g, f, ((MinecartItem)item.getItem()).type);
            if (item.hasCustomHoverName()) {
                minecartEntity.setCustomName(item.getHoverName());
            }

            world.addEntity(minecartEntity);
            item.split(1);
            return item;
        }

        @Override
        protected void playSound(IBlockSource source) {
            source.getWorld().doEvent(1000, source.getPos(), 0);
        }
    };
    private final MinecartEntity.Type type;

    public MinecartItem(MinecartEntity.Type variant) {
        this.maxStackSize = 1;
        this.type = variant;
        this.setCreativeModeTab(CreativeModeTab.TRANSPORTATION);
        DispenserBlock.BEHAVIORS.put(this, DISPENSE_BEHAVIOR);
    }

    @Override
    public boolean useOn(ItemStack stack, PlayerEntity player, World world, BlockPos pos, Direction face, float faceX, float faceY, float faceZ) {
        BlockState blockState = world.getBlockState(pos);
        if (AbstractRailBlock.isRail(blockState)) {
            if (!world.isClient) {
                AbstractRailBlock.Shape shape = blockState.getBlock() instanceof AbstractRailBlock
                    ? blockState.get(((AbstractRailBlock)blockState.getBlock()).getShapeProperty())
                    : AbstractRailBlock.Shape.NORTH_SOUTH;
                double d = 0.0;
                if (shape.isAscending()) {
                    d = 0.5;
                }

                MinecartEntity minecartEntity = MinecartEntity.create(world, pos.getX() + 0.5, pos.getY() + 0.0625 + d, pos.getZ() + 0.5, this.type);
                if (stack.hasCustomHoverName()) {
                    minecartEntity.setCustomName(stack.getHoverName());
                }

                world.addEntity(minecartEntity);
            }

            stack.size--;
            return true;
        } else {
            return false;
        }
    }
}
