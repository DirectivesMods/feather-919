package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.LogBlock;
import net.minecraft.block.PlanksBlock;
import net.minecraft.block.VineBlock;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.property.BooleanProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class SwampTreeFeature extends AbstractTreeFeature {
    private static final BlockState LOG = Blocks.LOG.defaultState().set(LogBlock.VARIANT, PlanksBlock.Variant.OAK);
    private static final BlockState LEAVES = Blocks.LEAVES.defaultState().set(LeavesBlock.VARIANT, PlanksBlock.Variant.OAK).set(LeavesBlock.CHECK_DECAY, false);

    public SwampTreeFeature() {
        super(false);
    }

    @Override
    public boolean place(World world, Random random, BlockPos pos) {
        int i = random.nextInt(4) + 5;

        while (world.getBlockState(pos.down()).getBlock().getMaterial() == Material.WATER) {
            pos = pos.down();
        }

        boolean bl = true;
        if (pos.getY() >= 1 && pos.getY() + i + 1 <= 256) {
            for (int j = pos.getY(); j <= pos.getY() + 1 + i; j++) {
                int k = 1;
                if (j == pos.getY()) {
                    k = 0;
                }

                if (j >= pos.getY() + 1 + i - 2) {
                    k = 3;
                }

                BlockPos.Mutable mutable = new BlockPos.Mutable();

                for (int l = pos.getX() - k; l <= pos.getX() + k && bl; l++) {
                    for (int m = pos.getZ() - k; m <= pos.getZ() + k && bl; m++) {
                        if (j >= 0 && j < 256) {
                            Block block = world.getBlockState(mutable.set(l, j, m)).getBlock();
                            if (block.getMaterial() != Material.AIR && block.getMaterial() != Material.LEAVES) {
                                if (block != Blocks.WATER && block != Blocks.FLOWING_WATER) {
                                    bl = false;
                                } else if (j > pos.getY()) {
                                    bl = false;
                                }
                            }
                        } else {
                            bl = false;
                        }
                    }
                }
            }

            if (!bl) {
                return false;
            }

            Block block2 = world.getBlockState(pos.down()).getBlock();
            if ((block2 == Blocks.GRASS || block2 == Blocks.DIRT) && pos.getY() < 256 - i - 1) {
                this.placeDirt(world, pos.down());

                for (int n = pos.getY() - 3 + i; n <= pos.getY() + i; n++) {
                    int o = n - (pos.getY() + i);
                    int p = 2 - o / 2;

                    for (int q = pos.getX() - p; q <= pos.getX() + p; q++) {
                        int r = q - pos.getX();

                        for (int s = pos.getZ() - p; s <= pos.getZ() + p; s++) {
                            int t = s - pos.getZ();
                            if (Math.abs(r) != p || Math.abs(t) != p || random.nextInt(2) != 0 && o != 0) {
                                BlockPos blockPos = new BlockPos(q, n, s);
                                if (!world.getBlockState(blockPos).getBlock().isOpaque()) {
                                    this.setBlockState(world, blockPos, LEAVES);
                                }
                            }
                        }
                    }
                }

                for (int u = 0; u < i; u++) {
                    Block block3 = world.getBlockState(pos.up(u)).getBlock();
                    if (block3.getMaterial() == Material.AIR
                        || block3.getMaterial() == Material.LEAVES
                        || block3 == Blocks.FLOWING_WATER
                        || block3 == Blocks.WATER) {
                        this.setBlockState(world, pos.up(u), LOG);
                    }
                }

                for (int v = pos.getY() - 3 + i; v <= pos.getY() + i; v++) {
                    int w = v - (pos.getY() + i);
                    int x = 2 - w / 2;
                    BlockPos.Mutable mutable2 = new BlockPos.Mutable();

                    for (int y = pos.getX() - x; y <= pos.getX() + x; y++) {
                        for (int z = pos.getZ() - x; z <= pos.getZ() + x; z++) {
                            mutable2.set(y, v, z);
                            if (world.getBlockState(mutable2).getBlock().getMaterial() == Material.LEAVES) {
                                BlockPos blockPos2 = mutable2.west();
                                BlockPos blockPos3 = mutable2.east();
                                BlockPos blockPos4 = mutable2.north();
                                BlockPos blockPos5 = mutable2.south();
                                if (random.nextInt(4) == 0 && world.getBlockState(blockPos2).getBlock().getMaterial() == Material.AIR) {
                                    this.placeVines(world, blockPos2, VineBlock.EAST);
                                }

                                if (random.nextInt(4) == 0 && world.getBlockState(blockPos3).getBlock().getMaterial() == Material.AIR) {
                                    this.placeVines(world, blockPos3, VineBlock.WEST);
                                }

                                if (random.nextInt(4) == 0 && world.getBlockState(blockPos4).getBlock().getMaterial() == Material.AIR) {
                                    this.placeVines(world, blockPos4, VineBlock.SOUTH);
                                }

                                if (random.nextInt(4) == 0 && world.getBlockState(blockPos5).getBlock().getMaterial() == Material.AIR) {
                                    this.placeVines(world, blockPos5, VineBlock.NORTH);
                                }
                            }
                        }
                    }
                }

                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private void placeVines(World world, BlockPos pos, BooleanProperty face) {
        BlockState blockState = Blocks.VINE.defaultState().set(face, true);
        this.setBlockState(world, pos, blockState);
        int i = 4;

        for (BlockPos var6 = pos.down(); world.getBlockState(var6).getBlock().getMaterial() == Material.AIR && i > 0; i--) {
            this.setBlockState(world, var6, blockState);
            var6 = var6.down();
        }
    }
}
