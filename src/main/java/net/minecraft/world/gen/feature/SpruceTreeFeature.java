package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.AbstractLeavesBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.LogBlock;
import net.minecraft.block.PlanksBlock;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class SpruceTreeFeature extends AbstractTreeFeature {
    private static final BlockState LOG = Blocks.LOG.defaultState().set(LogBlock.VARIANT, PlanksBlock.Variant.SPRUCE);
    private static final BlockState LEAVES = Blocks.LEAVES
        .defaultState()
        .set(LeavesBlock.VARIANT, PlanksBlock.Variant.SPRUCE)
        .set(AbstractLeavesBlock.CHECK_DECAY, false);

    public SpruceTreeFeature(boolean bl) {
        super(bl);
    }

    @Override
    public boolean place(World world, Random random, BlockPos pos) {
        int i = random.nextInt(4) + 6;
        int j = 1 + random.nextInt(2);
        int k = i - j;
        int l = 2 + random.nextInt(2);
        boolean bl = true;
        if (pos.getY() >= 1 && pos.getY() + i + 1 <= 256) {
            for (int m = pos.getY(); m <= pos.getY() + 1 + i && bl; m++) {
                int n = 1;
                if (m - pos.getY() < j) {
                    n = 0;
                } else {
                    n = l;
                }

                BlockPos.Mutable mutable = new BlockPos.Mutable();

                for (int o = pos.getX() - n; o <= pos.getX() + n && bl; o++) {
                    for (int p = pos.getZ() - n; p <= pos.getZ() + n && bl; p++) {
                        if (m >= 0 && m < 256) {
                            Block block = world.getBlockState(mutable.set(o, m, p)).getBlock();
                            if (block.getMaterial() != Material.AIR && block.getMaterial() != Material.LEAVES) {
                                bl = false;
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
            if ((block2 == Blocks.GRASS || block2 == Blocks.DIRT || block2 == Blocks.FARMLAND) && pos.getY() < 256 - i - 1) {
                this.placeDirt(world, pos.down());
                int q = random.nextInt(2);
                int r = 1;
                int s = 0;

                for (int t = 0; t <= k; t++) {
                    int u = pos.getY() + i - t;

                    for (int v = pos.getX() - q; v <= pos.getX() + q; v++) {
                        int w = v - pos.getX();

                        for (int x = pos.getZ() - q; x <= pos.getZ() + q; x++) {
                            int y = x - pos.getZ();
                            if (Math.abs(w) != q || Math.abs(y) != q || q <= 0) {
                                BlockPos blockPos = new BlockPos(v, u, x);
                                if (!world.getBlockState(blockPos).getBlock().isOpaque()) {
                                    this.setBlockState(world, blockPos, LEAVES);
                                }
                            }
                        }
                    }

                    if (q >= r) {
                        q = s;
                        s = 1;
                        if (++r > l) {
                            r = l;
                        }
                    } else {
                        q++;
                    }
                }

                int z = random.nextInt(3);

                for (int aa = 0; aa < i - z; aa++) {
                    Block block3 = world.getBlockState(pos.up(aa)).getBlock();
                    if (block3.getMaterial() == Material.AIR || block3.getMaterial() == Material.LEAVES) {
                        this.setBlockState(world, pos.up(aa), LOG);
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
