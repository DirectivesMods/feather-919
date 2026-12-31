package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoublePlantBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class DoublePlantFeature extends Feature {
    private DoublePlantBlock.Variant variant;

    public void setVariant(DoublePlantBlock.Variant variant) {
        this.variant = variant;
    }

    @Override
    public boolean place(World world, Random random, BlockPos pos) {
        boolean bl = false;

        for (int i = 0; i < 64; i++) {
            BlockPos blockPos = pos.add(random.nextInt(8) - random.nextInt(8), random.nextInt(4) - random.nextInt(4), random.nextInt(8) - random.nextInt(8));
            if (world.isAir(blockPos) && (!world.dimension.hasNoSky() || blockPos.getY() < 254) && Blocks.DOUBLE_PLANT.canBePlaced(world, blockPos)) {
                Blocks.DOUBLE_PLANT.place(world, blockPos, this.variant, 2);
                bl = true;
            }
        }

        return bl;
    }
}
