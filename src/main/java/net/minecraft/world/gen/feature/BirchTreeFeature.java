package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.LogBlock;
import net.minecraft.block.PlanksBlock;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class BirchTreeFeature extends AbstractTreeFeature {
    private static final BlockState LOG = Blocks.LOG.defaultState().set(LogBlock.VARIANT, PlanksBlock.Variant.BIRCH);
    private static final BlockState LEAVES = Blocks.LEAVES
        .defaultState()
        .set(LeavesBlock.VARIANT, PlanksBlock.Variant.BIRCH)
        .set(LeavesBlock.CHECK_DECAY, false);
    private boolean tall;

    public BirchTreeFeature(boolean notifyNeighbors, boolean tall) {
        super(notifyNeighbors);
        this.tall = tall;
    }

    @Override
    public boolean place(World world, Random random, BlockPos pos) {
        int i = random.nextInt(3) + 5;
        if (this.tall) {
            i += random.nextInt(7);
        }

        boolean bl = true;
        if (pos.getY() >= 1 && pos.getY() + i + 1 <= 256) {
            for (int j = pos.getY(); j <= pos.getY() + 1 + i; j++) {
                int k = 1;
                if (j == pos.getY()) {
                    k = 0;
                }

                if (j >= pos.getY() + 1 + i - 2) {
                    k = 2;
                }

                BlockPos.Mutable mutable = new BlockPos.Mutable();

                for (int l = pos.getX() - k; l <= pos.getX() + k && bl; l++) {
                    for (int m = pos.getZ() - k; m <= pos.getZ() + k && bl; m++) {
                        if (j < 0 || j >= 256) {
                            bl = false;
                        } else if (!this.canReplace(world.getBlockState(mutable.set(l, j, m)).getBlock())) {
                            bl = false;
                        }
                    }
                }
            }

            if (!bl) {
                return false;
            }

            Block block = world.getBlockState(pos.down()).getBlock();
            if ((block == Blocks.GRASS || block == Blocks.DIRT || block == Blocks.FARMLAND) && pos.getY() < 256 - i - 1) {
                this.placeDirt(world, pos.down());

                for (int n = pos.getY() - 3 + i; n <= pos.getY() + i; n++) {
                    int o = n - (pos.getY() + i);
                    int p = 1 - o / 2;

                    for (int q = pos.getX() - p; q <= pos.getX() + p; q++) {
                        int r = q - pos.getX();

                        for (int s = pos.getZ() - p; s <= pos.getZ() + p; s++) {
                            int t = s - pos.getZ();
                            if (Math.abs(r) != p || Math.abs(t) != p || random.nextInt(2) != 0 && o != 0) {
                                BlockPos blockPos = new BlockPos(q, n, s);
                                Block block2 = world.getBlockState(blockPos).getBlock();
                                if (block2.getMaterial() == Material.AIR || block2.getMaterial() == Material.LEAVES) {
                                    this.setBlockState(world, blockPos, LEAVES);
                                }
                            }
                        }
                    }
                }

                for (int u = 0; u < i; u++) {
                    Block block3 = world.getBlockState(pos.up(u)).getBlock();
                    if (block3.getMaterial() == Material.AIR || block3.getMaterial() == Material.LEAVES) {
                        this.setBlockState(world, pos.up(u), LOG);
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
}
