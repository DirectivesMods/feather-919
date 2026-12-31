package net.minecraft.item;

import net.minecraft.block.Blocks;
import net.minecraft.block.EndPortalFrameBlock;
import net.minecraft.block.state.BlockState;
import net.minecraft.entity.EnderEyeEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.entity.particle.ParticleType;
import net.minecraft.stat.Stats;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.HitResult;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.SetBlockFlags;

public class EnderEyeItem extends Item {
    public EnderEyeItem() {
        this.setCreativeModeTab(CreativeModeTab.MISC);
    }

    @Override
    public boolean useOn(ItemStack stack, PlayerEntity player, World world, BlockPos pos, Direction face, float faceX, float faceY, float faceZ) {
        BlockState blockState = world.getBlockState(pos);
        if (!player.canUseItemOn(pos.offset(face), face, stack) || blockState.getBlock() != Blocks.END_PORTAL_FRAME || blockState.get(EndPortalFrameBlock.EYE)) {
            return false;
        }

        if (world.isClient) {
            return true;
        }

        world.setBlockState(pos, blockState.set(EndPortalFrameBlock.EYE, true), SetBlockFlags.NOTIFY_LISTENERS);
        world.updateNeighborComparators(pos, Blocks.END_PORTAL_FRAME);
        stack.size--;

        for (int i = 0; i < 16; i++) {
            double d = pos.getX() + (5.0F + random.nextFloat() * 6.0F) / 16.0F;
            double e = pos.getY() + 0.8125F;
            double f = pos.getZ() + (5.0F + random.nextFloat() * 6.0F) / 16.0F;
            double g = 0.0;
            double h = 0.0;
            double j = 0.0;
            world.addParticle(ParticleType.SMOKE_NORMAL, d, e, f, g, h, j);
        }

        Direction direction = blockState.get(EndPortalFrameBlock.FACING);
        int k = 0;
        int l = 0;
        boolean bl = false;
        boolean bl2 = true;
        Direction direction2 = direction.clockwiseY();

        for (int m = -2; m <= 2; m++) {
            BlockPos blockPos = pos.offset(direction2, m);
            BlockState blockState2 = world.getBlockState(blockPos);
            if (blockState2.getBlock() == Blocks.END_PORTAL_FRAME) {
                if (!blockState2.get(EndPortalFrameBlock.EYE)) {
                    bl2 = false;
                    break;
                }

                l = m;
                if (!bl) {
                    k = m;
                    bl = true;
                }
            }
        }

        if (bl2 && l == k + 2) {
            BlockPos blockPos2 = pos.offset(direction, 4);

            for (int n = k; n <= l; n++) {
                BlockPos blockPos3 = blockPos2.offset(direction2, n);
                BlockState blockState3 = world.getBlockState(blockPos3);
                if (blockState3.getBlock() != Blocks.END_PORTAL_FRAME || !blockState3.get(EndPortalFrameBlock.EYE)) {
                    bl2 = false;
                    break;
                }
            }

            for (int o = k - 1; o <= l + 1; o += 4) {
                blockPos2 = pos.offset(direction2, o);

                for (int p = 1; p <= 3; p++) {
                    BlockPos blockPos4 = blockPos2.offset(direction, p);
                    BlockState blockState4 = world.getBlockState(blockPos4);
                    if (blockState4.getBlock() != Blocks.END_PORTAL_FRAME || !blockState4.get(EndPortalFrameBlock.EYE)) {
                        bl2 = false;
                        break;
                    }
                }
            }

            if (bl2) {
                for (int q = k; q <= l; q++) {
                    blockPos2 = pos.offset(direction2, q);

                    for (int r = 1; r <= 3; r++) {
                        BlockPos blockPos5 = blockPos2.offset(direction, r);
                        world.setBlockState(blockPos5, Blocks.END_PORTAL.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
                    }
                }
            }
        }

        return true;
    }

    @Override
    public ItemStack startUsing(ItemStack stack, World world, PlayerEntity player) {
        HitResult hitResult = this.getUseTarget(world, player, false);
        if (hitResult != null && hitResult.type == HitResult.Type.BLOCK && world.getBlockState(hitResult.getPos()).getBlock() == Blocks.END_PORTAL_FRAME) {
            return stack;
        }

        if (!world.isClient) {
            BlockPos blockPos = world.findNearestStructure("Stronghold", new BlockPos(player));
            if (blockPos != null) {
                EnderEyeEntity enderEyeEntity = new EnderEyeEntity(world, player.x, player.y, player.z);
                enderEyeEntity.setTarget(blockPos);
                world.addEntity(enderEyeEntity);
                world.playSound((Entity)player, "random.bow", 0.5F, 0.4F / (random.nextFloat() * 0.4F + 0.8F));
                world.doEvent(null, 1002, new BlockPos(player), 0);
                if (!player.abilities.creativeMode) {
                    stack.size--;
                }

                player.incrementStat(Stats.ITEMS_USED[Item.getId(this)]);
            }
        }

        return stack;
    }
}
