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

public class PineTreeFeature extends AbstractTreeFeature {
    private static final BlockState LOG = Blocks.LOG.defaultState().set(LogBlock.VARIANT, PlanksBlock.Variant.SPRUCE);
    private static final BlockState LEAVES = Blocks.LEAVES
        .defaultState()
        .set(LeavesBlock.VARIANT, PlanksBlock.Variant.SPRUCE)
        .set(AbstractLeavesBlock.CHECK_DECAY, false);

    public PineTreeFeature() {
        super(false);
    }

    @Override
    public boolean place(World world, Random random, BlockPos pos) {
        int i = random.nextInt(5) + 7;
        int j = i - random.nextInt(2) - 3;
        int k = i - j;
        int l = 1 + random.nextInt(k + 1);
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
                        if (m < 0 || m >= 256) {
                            bl = false;
                        } else if (!this.canReplace(world.getBlockState(mutable.set(o, m, p)).getBlock())) {
                            bl = false;
                        }
                    }
                }
            }

            if (!bl) {
                return false;
            }

            Block block = world.getBlockState(pos.down()).getBlock();
            if ((block == Blocks.GRASS || block == Blocks.DIRT) && pos.getY() < 256 - i - 1) {
                this.placeDirt(world, pos.down());
                int q = 0;

                for (int r = pos.getY() + i; r >= pos.getY() + j; r--) {
                    for (int s = pos.getX() - q; s <= pos.getX() + q; s++) {
                        int t = s - pos.getX();

                        for (int u = pos.getZ() - q; u <= pos.getZ() + q; u++) {
                            int v = u - pos.getZ();
                            if (Math.abs(t) != q || Math.abs(v) != q || q <= 0) {
                                BlockPos blockPos = new BlockPos(s, r, u);
                                if (!world.getBlockState(blockPos).getBlock().isOpaque()) {
                                    this.setBlockState(world, blockPos, LEAVES);
                                }
                            }
                        }
                    }

                    if (q >= 1 && r == pos.getY() + j + 1) {
                        q--;
                    } else if (q < l) {
                        q++;
                    }
                }

                for (int w = 0; w < i - 1; w++) {
                    Block block2 = world.getBlockState(pos.up(w)).getBlock();
                    if (block2.getMaterial() == Material.AIR || block2.getMaterial() == Material.LEAVES) {
                        this.setBlockState(world, pos.up(w), LOG);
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
