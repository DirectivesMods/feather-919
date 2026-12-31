package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.PlantBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.SetBlockFlags;

public class PlantFeature extends Feature {
    private PlantBlock plant;

    public PlantFeature(PlantBlock plant) {
        this.plant = plant;
    }

    @Override
    public boolean place(World world, Random random, BlockPos pos) {
        for (int i = 0; i < 64; i++) {
            BlockPos blockPos = pos.add(random.nextInt(8) - random.nextInt(8), random.nextInt(4) - random.nextInt(4), random.nextInt(8) - random.nextInt(8));
            if (world.isAir(blockPos)
                && (!world.dimension.hasNoSky() || blockPos.getY() < 255)
                && this.plant.canSurvive(world, blockPos, this.plant.defaultState())) {
                world.setBlockState(blockPos, this.plant.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
            }
        }

        return true;
    }
}
