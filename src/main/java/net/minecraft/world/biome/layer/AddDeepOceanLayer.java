package net.minecraft.world.biome.layer;

import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.IntCache;

public class AddDeepOceanLayer extends Layer {
    public AddDeepOceanLayer(long seed, Layer parent) {
        super(seed);
        this.parent = parent;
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
                int o = is[n + 1 + (m + 1 - 1) * (sizeX + 2)];
                int p = is[n + 1 + 1 + (m + 1) * (sizeX + 2)];
                int q = is[n + 1 - 1 + (m + 1) * (sizeX + 2)];
                int r = is[n + 1 + (m + 1 + 1) * (sizeX + 2)];
                int s = is[n + 1 + (m + 1) * k];
                int t = 0;
                if (o == 0) {
                    t++;
                }

                if (p == 0) {
                    t++;
                }

                if (q == 0) {
                    t++;
                }

                if (r == 0) {
                    t++;
                }

                if (s == 0 && t > 3) {
                    js[n + m * sizeX] = Biome.DEEP_OCEAN.id;
                } else {
                    js[n + m * sizeX] = s;
                }
            }
        }

        return js;
    }
}
