package net.minecraft.world.biome.layer;

import net.minecraft.world.biome.IntCache;

public class VoronoiZoomLayer extends Layer {
    public VoronoiZoomLayer(long seed, Layer parent) {
        super(seed);
        super.parent = parent;
    }

    @Override
    public int[] getArea(int x, int z, int sizeX, int sizeZ) {
        x -= 2;
        z -= 2;
        int i = x >> 2;
        int j = z >> 2;
        int k = (sizeX >> 2) + 2;
        int l = (sizeZ >> 2) + 2;
        int[] is = this.parent.getArea(i, j, k, l);
        int m = k - 1 << 2;
        int n = l - 1 << 2;
        int[] js = IntCache.push(m * n);

        for (int o = 0; o < l - 1; o++) {
            int p = 0;
            int q = is[p + 0 + (o + 0) * k];
            int r = is[p + 0 + (o + 1) * k];

            while (p < k - 1) {
                double d = 3.6;
                this.setChunkSeed(p + i << 2, o + j << 2);
                double e = (this.nextInt(1024) / 1024.0 - 0.5) * 3.6;
                double f = (this.nextInt(1024) / 1024.0 - 0.5) * 3.6;
                this.setChunkSeed(p + i + 1 << 2, o + j << 2);
                double g = (this.nextInt(1024) / 1024.0 - 0.5) * 3.6 + 4.0;
                double h = (this.nextInt(1024) / 1024.0 - 0.5) * 3.6;
                this.setChunkSeed(p + i << 2, o + j + 1 << 2);
                double s = (this.nextInt(1024) / 1024.0 - 0.5) * 3.6;
                double t = (this.nextInt(1024) / 1024.0 - 0.5) * 3.6 + 4.0;
                this.setChunkSeed(p + i + 1 << 2, o + j + 1 << 2);
                double u = (this.nextInt(1024) / 1024.0 - 0.5) * 3.6 + 4.0;
                double v = (this.nextInt(1024) / 1024.0 - 0.5) * 3.6 + 4.0;
                int w = is[p + 1 + (o + 0) * k] & 0xFF;
                int y = is[p + 1 + (o + 1) * k] & 0xFF;

                for (int aa = 0; aa < 4; aa++) {
                    int ab = ((o << 2) + aa) * m + (p << 2);

                    for (int ac = 0; ac < 4; ac++) {
                        double ad = (aa - f) * (aa - f) + (ac - e) * (ac - e);
                        double ae = (aa - h) * (aa - h) + (ac - g) * (ac - g);
                        double af = (aa - t) * (aa - t) + (ac - s) * (ac - s);
                        double ag = (aa - v) * (aa - v) + (ac - u) * (ac - u);
                        if (ad < ae && ad < af && ad < ag) {
                            js[ab++] = q;
                        } else if (ae < ad && ae < af && ae < ag) {
                            js[ab++] = w;
                        } else if (af < ad && af < ae && af < ag) {
                            js[ab++] = r;
                        } else {
                            js[ab++] = y;
                        }
                    }
                }

                q = w;
                r = y;
                p++;
            }
        }

        int[] ks = IntCache.push(sizeX * sizeZ);

        for (int ah = 0; ah < sizeZ; ah++) {
            System.arraycopy(js, (ah + (z & 3)) * m + (x & 3), ks, ah * sizeX, sizeX);
        }

        return ks;
    }
}
