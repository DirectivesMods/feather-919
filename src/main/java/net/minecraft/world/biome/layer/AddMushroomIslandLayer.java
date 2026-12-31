package net.minecraft.world.biome.layer;

import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.IntCache;

public class AddMushroomIslandLayer extends Layer {
    public AddMushroomIslandLayer(long seed, Layer parent) {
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
                if (s == 0 && o == 0 && p == 0 && q == 0 && r == 0 && this.nextInt(100) == 0) {
                    js[n + m * sizeX] = Biome.MUSHROOM_ISLAND.id;
                } else {
                    js[n + m * sizeX] = s;
                }
            }
        }

        return js;
    }
}
