package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.SetBlockFlags;

public class CactusFeature extends Feature {
    @Override
    public boolean place(World world, Random random, BlockPos pos) {
        for (int i = 0; i < 10; i++) {
            BlockPos blockPos = pos.add(random.nextInt(8) - random.nextInt(8), random.nextInt(4) - random.nextInt(4), random.nextInt(8) - random.nextInt(8));
            if (world.isAir(blockPos)) {
                int j = 1 + random.nextInt(random.nextInt(3) + 1);

                for (int k = 0; k < j; k++) {
                    if (Blocks.CACTUS.canSurvive(world, blockPos)) {
                        world.setBlockState(blockPos.up(k), Blocks.CACTUS.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
                    }
                }
            }
        }

        return true;
    }
}
