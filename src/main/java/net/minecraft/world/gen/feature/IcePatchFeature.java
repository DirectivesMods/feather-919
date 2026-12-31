package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.SetBlockFlags;

public class IcePatchFeature extends Feature {
    private Block ice = Blocks.PACKED_ICE;
    private int size;

    public IcePatchFeature(int size) {
        this.size = size;
    }

    @Override
    public boolean place(World world, Random random, BlockPos pos) {
        while (world.isAir(pos) && pos.getY() > 2) {
            pos = pos.down();
        }

        if (world.getBlockState(pos).getBlock() != Blocks.SNOW) {
            return false;
        }

        int i = random.nextInt(this.size - 2) + 2;
        int j = 1;

        for (int k = pos.getX() - i; k <= pos.getX() + i; k++) {
            for (int l = pos.getZ() - i; l <= pos.getZ() + i; l++) {
                int m = k - pos.getX();
                int n = l - pos.getZ();
                if (m * m + n * n <= i * i) {
                    for (int o = pos.getY() - j; o <= pos.getY() + j; o++) {
                        BlockPos blockPos = new BlockPos(k, o, l);
                        Block block = world.getBlockState(blockPos).getBlock();
                        if (block == Blocks.DIRT || block == Blocks.SNOW || block == Blocks.ICE) {
                            world.setBlockState(blockPos, this.ice.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
                        }
                    }
                }
            }
        }

        return true;
    }
}
