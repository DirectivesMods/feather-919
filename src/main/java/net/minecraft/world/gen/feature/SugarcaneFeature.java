package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Blocks;
import net.minecraft.block.material.Material;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.SetBlockFlags;

public class SugarcaneFeature extends Feature {
    @Override
    public boolean place(World world, Random random, BlockPos pos) {
        for (int i = 0; i < 20; i++) {
            BlockPos blockPos = pos.add(random.nextInt(4) - random.nextInt(4), 0, random.nextInt(4) - random.nextInt(4));
            if (world.isAir(blockPos)) {
                BlockPos blockPos2 = blockPos.down();
                if (world.getBlockState(blockPos2.west()).getBlock().getMaterial() == Material.WATER
                    || world.getBlockState(blockPos2.east()).getBlock().getMaterial() == Material.WATER
                    || world.getBlockState(blockPos2.north()).getBlock().getMaterial() == Material.WATER
                    || world.getBlockState(blockPos2.south()).getBlock().getMaterial() == Material.WATER) {
                    int j = 2 + random.nextInt(random.nextInt(3) + 1);

                    for (int k = 0; k < j; k++) {
                        if (Blocks.REEDS.canSurvive(world, blockPos)) {
                            world.setBlockState(blockPos.up(k), Blocks.REEDS.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
                        }
                    }
                }
            }
        }

        return true;
    }
}
