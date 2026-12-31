package net.minecraft.item;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.LiquidBlock;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.entity.particle.ParticleType;
import net.minecraft.stat.Stats;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.HitResult;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.SetBlockFlags;

public class BucketItem extends Item {
    private Block liquid;

    public BucketItem(Block liquid) {
        this.maxStackSize = 1;
        this.liquid = liquid;
        this.setCreativeModeTab(CreativeModeTab.MISC);
    }

    @Override
    public ItemStack startUsing(ItemStack stack, World world, PlayerEntity player) {
        boolean bl = this.liquid == Blocks.AIR;
        HitResult hitResult = this.getUseTarget(world, player, bl);
        if (hitResult == null) {
            return stack;
        }

        if (hitResult.type == HitResult.Type.BLOCK) {
            BlockPos blockPos = hitResult.getPos();
            if (!world.canModify(player, blockPos)) {
                return stack;
            }

            if (bl) {
                if (!player.canUseItemOn(blockPos.offset(hitResult.face), hitResult.face, stack)) {
                    return stack;
                }

                BlockState blockState = world.getBlockState(blockPos);
                Material material = blockState.getBlock().getMaterial();
                if (material == Material.WATER && blockState.get(LiquidBlock.LEVEL) == 0) {
                    world.removeBlock(blockPos);
                    player.incrementStat(Stats.ITEMS_USED[Item.getId(this)]);
                    return this.fill(stack, player, Items.WATER_BUCKET);
                }

                if (material == Material.LAVA && blockState.get(LiquidBlock.LEVEL) == 0) {
                    world.removeBlock(blockPos);
                    player.incrementStat(Stats.ITEMS_USED[Item.getId(this)]);
                    return this.fill(stack, player, Items.LAVA_BUCKET);
                }
            } else {
                if (this.liquid == Blocks.AIR) {
                    return new ItemStack(Items.BUCKET);
                }

                BlockPos blockPos2 = blockPos.offset(hitResult.face);
                if (!player.canUseItemOn(blockPos2, hitResult.face, stack)) {
                    return stack;
                }

                if (this.place(world, blockPos2) && !player.abilities.creativeMode) {
                    player.incrementStat(Stats.ITEMS_USED[Item.getId(this)]);
                    return new ItemStack(Items.BUCKET);
                }
            }
        }

        return stack;
    }

    private ItemStack fill(ItemStack stack, PlayerEntity player, Item item) {
        if (player.abilities.creativeMode) {
            return stack;
        }

        if (--stack.size <= 0) {
            return new ItemStack(item);
        }

        if (!player.inventory.addItem(new ItemStack(item))) {
            player.dropItem(new ItemStack(item, 1, 0), false);
        }

        return stack;
    }

    public boolean place(World world, BlockPos pos) {
        if (this.liquid == Blocks.AIR) {
            return false;
        }

        Material material = world.getBlockState(pos).getBlock().getMaterial();
        boolean bl = !material.isSolid();
        if (!world.isAir(pos) && !bl) {
            return false;
        }

        if (world.dimension.yeetsWater() && this.liquid == Blocks.FLOWING_WATER) {
            int i = pos.getX();
            int j = pos.getY();
            int k = pos.getZ();
            world.playSound(i + 0.5F, j + 0.5F, k + 0.5F, "random.fizz", 0.5F, 2.6F + (world.random.nextFloat() - world.random.nextFloat()) * 0.8F);

            for (int l = 0; l < 8; l++) {
                world.addParticle(ParticleType.SMOKE_LARGE, i + Math.random(), j + Math.random(), k + Math.random(), 0.0, 0.0, 0.0);
            }
        } else {
            if (!world.isClient && bl && !material.isLiquid()) {
                world.breakBlock(pos, true);
            }

            world.setBlockState(pos, this.liquid.defaultState(), SetBlockFlags.NOTIFY_NEIGHBORS | SetBlockFlags.NOTIFY_LISTENERS);
        }

        return true;
    }
}
