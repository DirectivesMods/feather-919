package net.minecraft.world.biome.layer;

import net.minecraft.world.biome.IntCache;

public class NormalZoomLayer extends Layer {
    public NormalZoomLayer(long seed, Layer parent) {
        super(seed);
        super.parent = parent;
    }

    @Override
    public int[] getArea(int x, int z, int sizeX, int sizeZ) {
        int i = x >> 1;
        int j = z >> 1;
        int k = (sizeX >> 1) + 2;
        int l = (sizeZ >> 1) + 2;
        int[] is = this.parent.getArea(i, j, k, l);
        int m = k - 1 << 1;
        int n = l - 1 << 1;
        int[] js = IntCache.push(m * n);

        for (int o = 0; o < l - 1; o++) {
            int p = (o << 1) * m;
            int q = 0;
            int r = is[q + 0 + (o + 0) * k];
            int s = is[q + 0 + (o + 1) * k];

            while (q < k - 1) {
                this.setChunkSeed(q + i << 1, o + j << 1);
                int t = is[q + 1 + (o + 0) * k];
                int u = is[q + 1 + (o + 1) * k];
                js[p] = r;
                js[p++ + m] = this.pickInt(r, s);
                js[p] = this.pickInt(r, t);
                js[p++ + m] = this.getModeOrRandom(r, t, s, u);
                r = t;
                s = u;
                q++;
            }
        }

        int[] ks = IntCache.push(sizeX * sizeZ);

        for (int v = 0; v < sizeZ; v++) {
            System.arraycopy(js, (v + (z & 1)) * m + (x & 1), ks, v * sizeX, sizeX);
        }

        return ks;
    }

    public static Layer zoom(long seed, Layer layer, int magnification) {
        Layer layer2 = layer;

        for (int i = 0; i < magnification; i++) {
            layer2 = new NormalZoomLayer(seed + i, layer2);
        }

        return layer2;
    }
}
