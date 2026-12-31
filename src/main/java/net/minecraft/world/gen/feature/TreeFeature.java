package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.AbstractLeavesBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.CocoaBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.LogBlock;
import net.minecraft.block.PlanksBlock;
import net.minecraft.block.VineBlock;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.property.BooleanProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

public class TreeFeature extends AbstractTreeFeature {
    private static final BlockState DEFAULT_LOG = Blocks.LOG.defaultState().set(LogBlock.VARIANT, PlanksBlock.Variant.OAK);
    private static final BlockState DEFAULT_LEAVES = Blocks.LEAVES
        .defaultState()
        .set(LeavesBlock.VARIANT, PlanksBlock.Variant.OAK)
        .set(AbstractLeavesBlock.CHECK_DECAY, false);
    private final int baseHeight;
    private final boolean placeVines;
    private final BlockState log;
    private final BlockState leaves;

    public TreeFeature(boolean bl) {
        this(bl, 4, DEFAULT_LOG, DEFAULT_LEAVES, false);
    }

    public TreeFeature(boolean notifyNeighbors, int baseHeight, BlockState log, BlockState leaves, boolean placeVines) {
        super(notifyNeighbors);
        this.baseHeight = baseHeight;
        this.log = log;
        this.leaves = leaves;
        this.placeVines = placeVines;
    }

    @Override
    public boolean place(World world, Random random, BlockPos pos) {
        int i = random.nextInt(3) + this.baseHeight;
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
                int n = 3;
                int o = 0;

                for (int p = pos.getY() - n + i; p <= pos.getY() + i; p++) {
                    int q = p - (pos.getY() + i);
                    int r = o + 1 - q / 2;

                    for (int s = pos.getX() - r; s <= pos.getX() + r; s++) {
                        int t = s - pos.getX();

                        for (int u = pos.getZ() - r; u <= pos.getZ() + r; u++) {
                            int v = u - pos.getZ();
                            if (Math.abs(t) != r || Math.abs(v) != r || random.nextInt(2) != 0 && q != 0) {
                                BlockPos blockPos = new BlockPos(s, p, u);
                                Block block2 = world.getBlockState(blockPos).getBlock();
                                if (block2.getMaterial() == Material.AIR
                                    || block2.getMaterial() == Material.LEAVES
                                    || block2.getMaterial() == Material.REPLACEABLE_PLANT) {
                                    this.setBlockState(world, blockPos, this.leaves);
                                }
                            }
                        }
                    }
                }

                for (int w = 0; w < i; w++) {
                    Block block3 = world.getBlockState(pos.up(w)).getBlock();
                    if (block3.getMaterial() == Material.AIR || block3.getMaterial() == Material.LEAVES || block3.getMaterial() == Material.REPLACEABLE_PLANT) {
                        this.setBlockState(world, pos.up(w), this.log);
                        if (this.placeVines && w > 0) {
                            if (random.nextInt(3) > 0 && world.isAir(pos.add(-1, w, 0))) {
                                this.placeVine(world, pos.add(-1, w, 0), VineBlock.EAST);
                            }

                            if (random.nextInt(3) > 0 && world.isAir(pos.add(1, w, 0))) {
                                this.placeVine(world, pos.add(1, w, 0), VineBlock.WEST);
                            }

                            if (random.nextInt(3) > 0 && world.isAir(pos.add(0, w, -1))) {
                                this.placeVine(world, pos.add(0, w, -1), VineBlock.SOUTH);
                            }

                            if (random.nextInt(3) > 0 && world.isAir(pos.add(0, w, 1))) {
                                this.placeVine(world, pos.add(0, w, 1), VineBlock.NORTH);
                            }
                        }
                    }
                }

                if (this.placeVines) {
                    for (int x = pos.getY() - 3 + i; x <= pos.getY() + i; x++) {
                        int y = x - (pos.getY() + i);
                        int z = 2 - y / 2;
                        BlockPos.Mutable mutable2 = new BlockPos.Mutable();

                        for (int aa = pos.getX() - z; aa <= pos.getX() + z; aa++) {
                            for (int ab = pos.getZ() - z; ab <= pos.getZ() + z; ab++) {
                                mutable2.set(aa, x, ab);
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

                    if (random.nextInt(5) == 0 && i > 5) {
                        for (int ac = 0; ac < 2; ac++) {
                            for (Direction direction : Direction.Plane.HORIZONTAL) {
                                if (random.nextInt(4 - ac) == 0) {
                                    Direction direction2 = direction.getOpposite();
                                    this.placeCocoa(world, random.nextInt(3), pos.add(direction2.getOffsetX(), i - 5 + ac, direction2.getOffsetZ()), direction);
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

    private void placeCocoa(World world, int age, BlockPos pos, Direction facing) {
        this.setBlockState(world, pos, Blocks.COCOA.defaultState().set(CocoaBlock.AGE, age).set(CocoaBlock.FACING, facing));
    }

    private void placeVine(World world, BlockPos pos, BooleanProperty face) {
        this.setBlockState(world, pos, Blocks.VINE.defaultState().set(face, true));
    }

    private void placeVines(World world, BlockPos pos, BooleanProperty face) {
        this.placeVine(world, pos, face);
        int i = 4;

        for (BlockPos var5 = pos.down(); world.getBlockState(var5).getBlock().getMaterial() == Material.AIR && i > 0; i--) {
            this.placeVine(world, var5, face);
            var5 = var5.down();
        }
    }
}
