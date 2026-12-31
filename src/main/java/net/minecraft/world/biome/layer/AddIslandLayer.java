package net.minecraft.world.biome.layer;

import net.minecraft.world.biome.IntCache;

public class AddIslandLayer extends Layer {
    public AddIslandLayer(long seed, Layer parent) {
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
                int o = is[n + 0 + (m + 0) * k];
                int p = is[n + 2 + (m + 0) * k];
                int q = is[n + 0 + (m + 2) * k];
                int r = is[n + 2 + (m + 2) * k];
                int s = is[n + 1 + (m + 1) * k];
                this.setChunkSeed(n + x, m + z);
                if (s != 0 || o == 0 && p == 0 && q == 0 && r == 0) {
                    if (s > 0 && (o == 0 || p == 0 || q == 0 || r == 0)) {
                        if (this.nextInt(5) == 0) {
                            if (s == 4) {
                                js[n + m * sizeX] = 4;
                            } else {
                                js[n + m * sizeX] = 0;
                            }
                        } else {
                            js[n + m * sizeX] = s;
                        }
                    } else {
                        js[n + m * sizeX] = s;
                    }
                } else {
                    int t = 1;
                    int u = 1;
                    if (o != 0 && this.nextInt(t++) == 0) {
                        u = o;
                    }

                    if (p != 0 && this.nextInt(t++) == 0) {
                        u = p;
                    }

                    if (q != 0 && this.nextInt(t++) == 0) {
                        u = q;
                    }

                    if (r != 0 && this.nextInt(t++) == 0) {
                        u = r;
                    }

                    if (this.nextInt(3) == 0) {
                        js[n + m * sizeX] = u;
                    } else if (u == 4) {
                        js[n + m * sizeX] = 4;
                    } else {
                        js[n + m * sizeX] = 0;
                    }
                }
            }
        }

        return js;
    }
}
