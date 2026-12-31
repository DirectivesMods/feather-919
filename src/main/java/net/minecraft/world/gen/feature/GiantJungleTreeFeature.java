package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Blocks;
import net.minecraft.block.VineBlock;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.property.BooleanProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class GiantJungleTreeFeature extends GiantTreeFeature {
    public GiantJungleTreeFeature(boolean bl, int i, int j, BlockState blockState, BlockState blockState2) {
        super(bl, i, j, blockState, blockState2);
    }

    @Override
    public boolean place(World world, Random random, BlockPos pos) {
        int i = this.getRandomHeight(random);
        if (!this.canGrow(world, random, pos, i)) {
            return false;
        }

        this.placeLeaves(world, pos.up(i), 2);

        for (int j = pos.getY() + i - 2 - random.nextInt(4); j > pos.getY() + i / 2; j -= 2 + random.nextInt(4)) {
            float f = random.nextFloat() * (float) Math.PI * 2.0F;
            int k = pos.getX() + (int)(0.5F + MathHelper.cos(f) * 4.0F);
            int l = pos.getZ() + (int)(0.5F + MathHelper.sin(f) * 4.0F);

            for (int m = 0; m < 5; m++) {
                k = pos.getX() + (int)(1.5F + MathHelper.cos(f) * m);
                l = pos.getZ() + (int)(1.5F + MathHelper.sin(f) * m);
                this.setBlockState(world, new BlockPos(k, j - 3 + m / 2, l), this.log);
            }

            int n = 1 + random.nextInt(2);
            int o = j;

            for (int p = o - n; p <= o; p++) {
                int q = p - o;
                this.placeLeavesRing(world, new BlockPos(k, p, l), 1 - q);
            }
        }

        for (int r = 0; r < i; r++) {
            BlockPos blockPos = pos.up(r);
            if (this.canReplace(world.getBlockState(blockPos).getBlock())) {
                this.setBlockState(world, blockPos, this.log);
                if (r > 0) {
                    this.placeVine(world, random, blockPos.west(), VineBlock.EAST);
                    this.placeVine(world, random, blockPos.north(), VineBlock.SOUTH);
                }
            }

            if (r < i - 1) {
                BlockPos blockPos2 = blockPos.east();
                if (this.canReplace(world.getBlockState(blockPos2).getBlock())) {
                    this.setBlockState(world, blockPos2, this.log);
                    if (r > 0) {
                        this.placeVine(world, random, blockPos2.east(), VineBlock.WEST);
                        this.placeVine(world, random, blockPos2.north(), VineBlock.SOUTH);
                    }
                }

                BlockPos blockPos3 = blockPos.south().east();
                if (this.canReplace(world.getBlockState(blockPos3).getBlock())) {
                    this.setBlockState(world, blockPos3, this.log);
                    if (r > 0) {
                        this.placeVine(world, random, blockPos3.east(), VineBlock.WEST);
                        this.placeVine(world, random, blockPos3.south(), VineBlock.NORTH);
                    }
                }

                BlockPos blockPos4 = blockPos.south();
                if (this.canReplace(world.getBlockState(blockPos4).getBlock())) {
                    this.setBlockState(world, blockPos4, this.log);
                    if (r > 0) {
                        this.placeVine(world, random, blockPos4.west(), VineBlock.EAST);
                        this.placeVine(world, random, blockPos4.south(), VineBlock.NORTH);
                    }
                }
            }
        }

        return true;
    }

    private void placeVine(World world, Random random, BlockPos pos, BooleanProperty face) {
        if (random.nextInt(3) > 0 && world.isAir(pos)) {
            this.setBlockState(world, pos, Blocks.VINE.defaultState().set(face, true));
        }
    }

    private void placeLeaves(World world, BlockPos pos, int radius) {
        int i = 2;

        for (int j = -i; j <= 0; j++) {
            this.placeLeavesRingStrict(world, pos.up(j), radius + 1 - j);
        }
    }
}
