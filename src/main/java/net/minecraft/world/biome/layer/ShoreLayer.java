package net.minecraft.world.biome.layer;

import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.IntCache;
import net.minecraft.world.biome.JungleBiome;
import net.minecraft.world.biome.MesaBiome;

public class ShoreLayer extends Layer {
    public ShoreLayer(long seed, Layer parent) {
        super(seed);
        this.parent = parent;
    }

    @Override
    public int[] getArea(int x, int z, int sizeX, int sizeZ) {
        int[] is = this.parent.getArea(x - 1, z - 1, sizeX + 2, sizeZ + 2);
        int[] js = IntCache.push(sizeX * sizeZ);

        for (int i = 0; i < sizeZ; i++) {
            for (int j = 0; j < sizeX; j++) {
                this.setChunkSeed(j + x, i + z);
                int k = is[j + 1 + (i + 1) * (sizeX + 2)];
                Biome biome = Biome.byId(k);
                if (k == Biome.MUSHROOM_ISLAND.id) {
                    int l = is[j + 1 + (i + 1 - 1) * (sizeX + 2)];
                    int m = is[j + 1 + 1 + (i + 1) * (sizeX + 2)];
                    int n = is[j + 1 - 1 + (i + 1) * (sizeX + 2)];
                    int o = is[j + 1 + (i + 1 + 1) * (sizeX + 2)];
                    if (l != Biome.OCEAN.id && m != Biome.OCEAN.id && n != Biome.OCEAN.id && o != Biome.OCEAN.id) {
                        js[j + i * sizeX] = k;
                    } else {
                        js[j + i * sizeX] = Biome.MUSHROOM_ISLAND_SHORE.id;
                    }
                } else if (biome != null && biome.getType() == JungleBiome.class) {
                    int p = is[j + 1 + (i + 1 - 1) * (sizeX + 2)];
                    int q = is[j + 1 + 1 + (i + 1) * (sizeX + 2)];
                    int r = is[j + 1 - 1 + (i + 1) * (sizeX + 2)];
                    int s = is[j + 1 + (i + 1 + 1) * (sizeX + 2)];
                    if (!this.isJungleEdge(p) || !this.isJungleEdge(q) || !this.isJungleEdge(r) || !this.isJungleEdge(s)) {
                        js[j + i * sizeX] = Biome.JUNGLE_EDGE.id;
                    } else if (!isOcean(p) && !isOcean(q) && !isOcean(r) && !isOcean(s)) {
                        js[j + i * sizeX] = k;
                    } else {
                        js[j + i * sizeX] = Biome.BEACH.id;
                    }
                } else if (k == Biome.EXTREME_HILLS.id || k == Biome.EXTREME_HILLS_PLUS.id || k == Biome.EXTREME_HILLS_EDGE.id) {
                    this.createShore(is, js, j, i, sizeX, k, Biome.STONE_BEACH.id);
                } else if (biome != null && biome.isCold()) {
                    this.createShore(is, js, j, i, sizeX, k, Biome.COLD_BEACH.id);
                } else if (k == Biome.MESA.id || k == Biome.MESA_PLATEAU_F.id) {
                    int t = is[j + 1 + (i + 1 - 1) * (sizeX + 2)];
                    int u = is[j + 1 + 1 + (i + 1) * (sizeX + 2)];
                    int v = is[j + 1 - 1 + (i + 1) * (sizeX + 2)];
                    int w = is[j + 1 + (i + 1 + 1) * (sizeX + 2)];
                    if (isOcean(t) || isOcean(u) || isOcean(v) || isOcean(w)) {
                        js[j + i * sizeX] = k;
                    } else if (this.isDesert(t) && this.isDesert(u) && this.isDesert(v) && this.isDesert(w)) {
                        js[j + i * sizeX] = k;
                    } else {
                        js[j + i * sizeX] = Biome.DESERT.id;
                    }
                } else if (k != Biome.OCEAN.id && k != Biome.DEEP_OCEAN.id && k != Biome.RIVER.id && k != Biome.SWAMPLAND.id) {
                    int y = is[j + 1 + (i + 1 - 1) * (sizeX + 2)];
                    int aa = is[j + 1 + 1 + (i + 1) * (sizeX + 2)];
                    int ab = is[j + 1 - 1 + (i + 1) * (sizeX + 2)];
                    int ac = is[j + 1 + (i + 1 + 1) * (sizeX + 2)];
                    if (!isOcean(y) && !isOcean(aa) && !isOcean(ab) && !isOcean(ac)) {
                        js[j + i * sizeX] = k;
                    } else {
                        js[j + i * sizeX] = Biome.BEACH.id;
                    }
                } else {
                    js[j + i * sizeX] = k;
                }
            }
        }

        return js;
    }

    private void createShore(int[] biome1, int[] biome2, int x, int z, int width, int length, int id) {
        if (isOcean(length)) {
            biome2[x + z * width] = length;
        } else {
            int i = biome1[x + 1 + (z + 1 - 1) * (width + 2)];
            int j = biome1[x + 1 + 1 + (z + 1) * (width + 2)];
            int k = biome1[x + 1 - 1 + (z + 1) * (width + 2)];
            int l = biome1[x + 1 + (z + 1 + 1) * (width + 2)];
            if (!isOcean(i) && !isOcean(j) && !isOcean(k) && !isOcean(l)) {
                biome2[x + z * width] = length;
            } else {
                biome2[x + z * width] = id;
            }
        }
    }

    private boolean isJungleEdge(int id) {
        return Biome.byId(id) != null && Biome.byId(id).getType() == JungleBiome.class
            ? true
            : id == Biome.JUNGLE_EDGE.id
                || id == Biome.JUNGLE.id
                || id == Biome.JUNGLE_HILLS.id
                || id == Biome.FOREST.id
                || id == Biome.TAIGA.id
                || isOcean(id);
    }

    private boolean isDesert(int id) {
        return Biome.byId(id) instanceof MesaBiome;
    }
}
