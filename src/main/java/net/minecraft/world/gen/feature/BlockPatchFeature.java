package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.material.Material;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.SetBlockFlags;

public class BlockPatchFeature extends Feature {
    private Block block;
    private int size;

    public BlockPatchFeature(Block block, int size) {
        this.block = block;
        this.size = size;
    }

    @Override
    public boolean place(World world, Random random, BlockPos pos) {
        if (world.getBlockState(pos).getBlock().getMaterial() != Material.WATER) {
            return false;
        }

        int i = random.nextInt(this.size - 2) + 2;
        int j = 2;

        for (int k = pos.getX() - i; k <= pos.getX() + i; k++) {
            for (int l = pos.getZ() - i; l <= pos.getZ() + i; l++) {
                int m = k - pos.getX();
                int n = l - pos.getZ();
                if (m * m + n * n <= i * i) {
                    for (int o = pos.getY() - j; o <= pos.getY() + j; o++) {
                        BlockPos blockPos = new BlockPos(k, o, l);
                        Block block = world.getBlockState(blockPos).getBlock();
                        if (block == Blocks.DIRT || block == Blocks.GRASS) {
                            world.setBlockState(blockPos, this.block.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
                        }
                    }
                }
            }
        }

        return true;
    }
}
