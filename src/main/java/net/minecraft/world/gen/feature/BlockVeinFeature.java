package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.SetBlockFlags;

public class BlockVeinFeature extends Feature {
    private final Block block;
    private final int size;

    public BlockVeinFeature(Block block, int size) {
        super(false);
        this.block = block;
        this.size = size;
    }

    @Override
    public boolean place(World world, Random random, BlockPos pos) {
        while (pos.getY() > 3) {
            if (!world.isAir(pos.down())) {
                Block block = world.getBlockState(pos.down()).getBlock();
                if (block == Blocks.GRASS || block == Blocks.DIRT || block == Blocks.STONE) {
                    break;
                }
            }

            pos = pos.down();
        }

        if (pos.getY() <= 3) {
            return false;
        }

        int i = this.size;

        for (int j = 0; i >= 0 && j < 3; j++) {
            int k = i + random.nextInt(2);
            int l = i + random.nextInt(2);
            int m = i + random.nextInt(2);
            float f = (k + l + m) * 0.333F + 0.5F;

            for (BlockPos blockPos : BlockPos.iterateRegion(pos.add(-k, -l, -m), pos.add(k, l, m))) {
                if (blockPos.squaredDistanceTo(pos) <= f * f) {
                    world.setBlockState(blockPos, this.block.defaultState(), SetBlockFlags.NO_REDRAW);
                }
            }

            pos = pos.add(-(i + 1) + random.nextInt(2 + i * 2), 0 - random.nextInt(2), -(i + 1) + random.nextInt(2 + i * 2));
        }

        return true;
    }
}
