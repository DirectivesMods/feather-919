package net.minecraft.world.gen.feature;

import com.google.common.base.Predicate;
import java.util.Random;
import net.minecraft.block.Blocks;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.predicate.BlockPredicate;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.SetBlockFlags;

public class VeinFeature extends Feature {
    private final BlockState state;
    private final int size;
    private final Predicate<BlockState> replaceable;

    public VeinFeature(BlockState state, int size) {
        this(state, size, BlockPredicate.of(Blocks.STONE));
    }

    public VeinFeature(BlockState state, int size, Predicate<BlockState> replaceable) {
        this.state = state;
        this.size = size;
        this.replaceable = replaceable;
    }

    @Override
    public boolean place(World world, Random random, BlockPos pos) {
        float f = random.nextFloat() * (float) Math.PI;
        double d = pos.getX() + 8 + MathHelper.sin(f) * this.size / 8.0F;
        double e = pos.getX() + 8 - MathHelper.sin(f) * this.size / 8.0F;
        double g = pos.getZ() + 8 + MathHelper.cos(f) * this.size / 8.0F;
        double h = pos.getZ() + 8 - MathHelper.cos(f) * this.size / 8.0F;
        double i = pos.getY() + random.nextInt(3) - 2;
        double j = pos.getY() + random.nextInt(3) - 2;

        for (int k = 0; k < this.size; k++) {
            float l = (float)k / this.size;
            double m = d + (e - d) * l;
            double n = i + (j - i) * l;
            double o = g + (h - g) * l;
            double p = random.nextDouble() * this.size / 16.0;
            double q = (MathHelper.sin((float) Math.PI * l) + 1.0F) * p + 1.0;
            double r = (MathHelper.sin((float) Math.PI * l) + 1.0F) * p + 1.0;
            int s = MathHelper.floor(m - q / 2.0);
            int t = MathHelper.floor(n - r / 2.0);
            int u = MathHelper.floor(o - q / 2.0);
            int v = MathHelper.floor(m + q / 2.0);
            int w = MathHelper.floor(n + r / 2.0);
            int x = MathHelper.floor(o + q / 2.0);

            for (int y = s; y <= v; y++) {
                double z = (y + 0.5 - m) / (q / 2.0);
                if (z * z < 1.0) {
                    for (int aa = t; aa <= w; aa++) {
                        double ab = (aa + 0.5 - n) / (r / 2.0);
                        if (z * z + ab * ab < 1.0) {
                            for (int ac = u; ac <= x; ac++) {
                                double ad = (ac + 0.5 - o) / (q / 2.0);
                                if (z * z + ab * ab + ad * ad < 1.0) {
                                    BlockPos blockPos = new BlockPos(y, aa, ac);
                                    if (this.replaceable.apply(world.getBlockState(blockPos))) {
                                        world.setBlockState(blockPos, this.state, SetBlockFlags.NOTIFY_LISTENERS);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        return true;
    }
}
