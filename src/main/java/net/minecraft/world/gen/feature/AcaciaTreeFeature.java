package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.AbstractLeavesBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.Leaves2Block;
import net.minecraft.block.Log2Block;
import net.minecraft.block.PlanksBlock;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

public class AcaciaTreeFeature extends AbstractTreeFeature {
    private static final BlockState LOG = Blocks.LOG2.defaultState().set(Log2Block.VARIANT, PlanksBlock.Variant.ACACIA);
    private static final BlockState LEAVES = Blocks.LEAVES2
        .defaultState()
        .set(Leaves2Block.VARIANT, PlanksBlock.Variant.ACACIA)
        .set(AbstractLeavesBlock.CHECK_DECAY, false);

    public AcaciaTreeFeature(boolean bl) {
        super(bl);
    }

    @Override
    public boolean place(World world, Random random, BlockPos pos) {
        int i = random.nextInt(3) + random.nextInt(3) + 5;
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
            if ((block == Blocks.GRASS || block == Blocks.DIRT) && pos.getY() < 256 - i - 1) {
                this.placeDirt(world, pos.down());
                Direction direction = Direction.Plane.HORIZONTAL.pick(random);
                int n = i - random.nextInt(4) - 1;
                int o = 3 - random.nextInt(3);
                int p = pos.getX();
                int q = pos.getZ();
                int r = 0;

                for (int s = 0; s < i; s++) {
                    int t = pos.getY() + s;
                    if (s >= n && o > 0) {
                        p += direction.getOffsetX();
                        q += direction.getOffsetZ();
                        o--;
                    }

                    BlockPos blockPos = new BlockPos(p, t, q);
                    Material material = world.getBlockState(blockPos).getBlock().getMaterial();
                    if (material == Material.AIR || material == Material.LEAVES) {
                        this.placeLog(world, blockPos);
                        r = t;
                    }
                }

                BlockPos blockPos2 = new BlockPos(p, r, q);

                for (int u = -3; u <= 3; u++) {
                    for (int v = -3; v <= 3; v++) {
                        if (Math.abs(u) != 3 || Math.abs(v) != 3) {
                            this.placeLeaves(world, blockPos2.add(u, 0, v));
                        }
                    }
                }

                blockPos2 = blockPos2.up();

                for (int w = -1; w <= 1; w++) {
                    for (int x = -1; x <= 1; x++) {
                        this.placeLeaves(world, blockPos2.add(w, 0, x));
                    }
                }

                this.placeLeaves(world, blockPos2.east(2));
                this.placeLeaves(world, blockPos2.west(2));
                this.placeLeaves(world, blockPos2.south(2));
                this.placeLeaves(world, blockPos2.north(2));
                p = pos.getX();
                q = pos.getZ();
                Direction direction2 = Direction.Plane.HORIZONTAL.pick(random);
                if (direction2 != direction) {
                    int y = n - random.nextInt(2) - 1;
                    int z = 1 + random.nextInt(3);
                    r = 0;

                    for (int aa = y; aa < i && z > 0; z--) {
                        if (aa >= 1) {
                            int ab = pos.getY() + aa;
                            p += direction2.getOffsetX();
                            q += direction2.getOffsetZ();
                            BlockPos blockPos3 = new BlockPos(p, ab, q);
                            Material material2 = world.getBlockState(blockPos3).getBlock().getMaterial();
                            if (material2 == Material.AIR || material2 == Material.LEAVES) {
                                this.placeLog(world, blockPos3);
                                r = ab;
                            }
                        }

                        aa++;
                    }

                    if (r > 0) {
                        BlockPos blockPos4 = new BlockPos(p, r, q);

                        for (int ac = -2; ac <= 2; ac++) {
                            for (int ad = -2; ad <= 2; ad++) {
                                if (Math.abs(ac) != 2 || Math.abs(ad) != 2) {
                                    this.placeLeaves(world, blockPos4.add(ac, 0, ad));
                                }
                            }
                        }

                        blockPos4 = blockPos4.up();

                        for (int ae = -1; ae <= 1; ae++) {
                            for (int af = -1; af <= 1; af++) {
                                this.placeLeaves(world, blockPos4.add(ae, 0, af));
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

    private void placeLog(World world, BlockPos pos) {
        this.setBlockState(world, pos, LOG);
    }

    private void placeLeaves(World world, BlockPos pos) {
        Material material = world.getBlockState(pos).getBlock().getMaterial();
        if (material == Material.AIR || material == Material.LEAVES) {
            this.setBlockState(world, pos, LEAVES);
        }
    }
}
