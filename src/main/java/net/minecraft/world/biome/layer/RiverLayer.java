package net.minecraft.world.biome.layer;

import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.IntCache;

public class RiverLayer extends Layer {
    public RiverLayer(long seed, Layer parent) {
        super(seed);
        super.parent = parent;
    }

    @Override
    public int[] getArea(int x, int z, int sizeX, int sizeZ) {
        int i = x - 1;
        int j = z - 1;
        int k = sizeX + 2;
        int l = sizeZ + 2;
        int[] is = this.parent.getArea(i, j, k, l);
        int[] js = IntCache.push(sizeX * sizeZ);

        for (int m = 0; m < sizeZ; m++) {
            for (int n = 0; n < sizeX; n++) {
                int o = this.makeCurves(is[n + 0 + (m + 1) * k]);
                int p = this.makeCurves(is[n + 2 + (m + 1) * k]);
                int q = this.makeCurves(is[n + 1 + (m + 0) * k]);
                int r = this.makeCurves(is[n + 1 + (m + 2) * k]);
                int s = this.makeCurves(is[n + 1 + (m + 1) * k]);
                if (s == o && s == q && s == p && s == r) {
                    js[n + m * sizeX] = -1;
                } else {
                    js[n + m * sizeX] = Biome.RIVER.id;
                }
            }
        }

        return js;
    }

    private int makeCurves(int value) {
        return value >= 2 ? 2 + (value & 1) : value;
    }
}
