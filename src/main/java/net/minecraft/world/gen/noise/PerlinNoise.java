package net.minecraft.world.gen.noise;

import java.util.Random;
import net.minecraft.util.math.MathHelper;

public class PerlinNoise extends Noise {
    private ImprovedNoise[] noiseLevels;
    private int levels;

    public PerlinNoise(Random random, int levels) {
        this.levels = levels;
        this.noiseLevels = new ImprovedNoise[levels];

        for (int i = 0; i < levels; i++) {
            this.noiseLevels[i] = new ImprovedNoise(random);
        }
    }

    public double[] getRegion(double[] values, int x, int y, int z, int sizeX, int sizeY, int sizeZ, double scaleX, double scaleY, double scaleZ) {
        if (values == null) {
            values = new double[sizeX * sizeY * sizeZ];
        } else {
            for (int i = 0; i < values.length; i++) {
                values[i] = 0.0;
            }
        }

        double d = 1.0;

        for (int j = 0; j < this.levels; j++) {
            double e = x * d * scaleX;
            double f = y * d * scaleY;
            double g = z * d * scaleZ;
            long l = MathHelper.lfloor(e);
            long m = MathHelper.lfloor(g);
            e -= l;
            g -= m;
            l %= 16777216L;
            m %= 16777216L;
            e += l;
            g += m;
            this.noiseLevels[j].add(values, e, f, g, sizeX, sizeY, sizeZ, scaleX * d, scaleY * d, scaleZ * d, d);
            d /= 2.0;
        }

        return values;
    }

    public double[] getRegion(double[] values, int x, int z, int sizeX, int sizeZ, double scaleX, double scaleZ, double scaleExponent) {
        return this.getRegion(values, x, 10, z, sizeX, 1, sizeZ, scaleX, 1.0, scaleZ);
    }
}
