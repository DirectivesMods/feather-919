package net.minecraft.world.biome.layer;

import net.minecraft.world.biome.IntCache;

public class AddSnowLayer extends Layer {
    public AddSnowLayer(long seed, Layer parent) {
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
                int o = is[n + 1 + (m + 1) * k];
                this.setChunkSeed(n + x, m + z);
                if (o == 0) {
                    js[n + m * sizeX] = 0;
                } else {
                    int p = this.nextInt(6);
                    byte var15;
                    if (p == 0) {
                        var15 = 4;
                    } else if (p <= 1) {
                        var15 = 3;
                    } else {
                        var15 = 1;
                    }

                    js[n + m * sizeX] = var15;
                }
            }
        }

        return js;
    }
}
