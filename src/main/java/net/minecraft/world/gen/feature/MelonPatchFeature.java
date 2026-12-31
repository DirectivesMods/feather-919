package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.SetBlockFlags;

public class MelonPatchFeature extends Feature {
    @Override
    public boolean place(World world, Random random, BlockPos pos) {
        for (int i = 0; i < 64; i++) {
            BlockPos blockPos = pos.add(random.nextInt(8) - random.nextInt(8), random.nextInt(4) - random.nextInt(4), random.nextInt(8) - random.nextInt(8));
            if (Blocks.MELON_BLOCK.canBePlaced(world, blockPos) && world.getBlockState(blockPos.down()).getBlock() == Blocks.GRASS) {
                world.setBlockState(blockPos, Blocks.MELON_BLOCK.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
            }
        }

        return true;
    }
}
