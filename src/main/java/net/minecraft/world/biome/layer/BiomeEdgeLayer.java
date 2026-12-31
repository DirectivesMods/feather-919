package net.minecraft.world.biome.layer;

import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.IntCache;

public class BiomeEdgeLayer extends Layer {
    public BiomeEdgeLayer(long seed, Layer parent) {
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
                if (!this.checkEdge(is, js, j, i, sizeX, k, Biome.EXTREME_HILLS.id, Biome.EXTREME_HILLS_EDGE.id)
                    && !this.checkEdgeStrict(is, js, j, i, sizeX, k, Biome.MESA_PLATEAU_F.id, Biome.MESA.id)
                    && !this.checkEdgeStrict(is, js, j, i, sizeX, k, Biome.MESA_PLATEAU.id, Biome.MESA.id)
                    && !this.checkEdgeStrict(is, js, j, i, sizeX, k, Biome.MEGA_TAIGA.id, Biome.TAIGA.id)) {
                    if (k == Biome.DESERT.id) {
                        int l = is[j + 1 + (i + 1 - 1) * (sizeX + 2)];
                        int m = is[j + 1 + 1 + (i + 1) * (sizeX + 2)];
                        int n = is[j + 1 - 1 + (i + 1) * (sizeX + 2)];
                        int o = is[j + 1 + (i + 1 + 1) * (sizeX + 2)];
                        if (l != Biome.ICE_PLAINS.id && m != Biome.ICE_PLAINS.id && n != Biome.ICE_PLAINS.id && o != Biome.ICE_PLAINS.id) {
                            js[j + i * sizeX] = k;
                        } else {
                            js[j + i * sizeX] = Biome.EXTREME_HILLS_PLUS.id;
                        }
                    } else if (k == Biome.SWAMPLAND.id) {
                        int p = is[j + 1 + (i + 1 - 1) * (sizeX + 2)];
                        int q = is[j + 1 + 1 + (i + 1) * (sizeX + 2)];
                        int r = is[j + 1 - 1 + (i + 1) * (sizeX + 2)];
                        int s = is[j + 1 + (i + 1 + 1) * (sizeX + 2)];
                        if (p == Biome.DESERT.id
                            || q == Biome.DESERT.id
                            || r == Biome.DESERT.id
                            || s == Biome.DESERT.id
                            || p == Biome.COLD_TAIGA.id
                            || q == Biome.COLD_TAIGA.id
                            || r == Biome.COLD_TAIGA.id
                            || s == Biome.COLD_TAIGA.id
                            || p == Biome.ICE_PLAINS.id
                            || q == Biome.ICE_PLAINS.id
                            || r == Biome.ICE_PLAINS.id
                            || s == Biome.ICE_PLAINS.id) {
                            js[j + i * sizeX] = Biome.PLAINS.id;
                        } else if (p != Biome.JUNGLE.id && s != Biome.JUNGLE.id && q != Biome.JUNGLE.id && r != Biome.JUNGLE.id) {
                            js[j + i * sizeX] = k;
                        } else {
                            js[j + i * sizeX] = Biome.JUNGLE_EDGE.id;
                        }
                    } else {
                        js[j + i * sizeX] = k;
                    }
                }
            }
        }

        return js;
    }

    private boolean checkEdge(int[] area, int[] values, int x, int y, int length, int width, int biome, int edge) {
        if (!isSame(width, biome)) {
            return false;
        }

        int i = area[x + 1 + (y + 1 - 1) * (length + 2)];
        int j = area[x + 1 + 1 + (y + 1) * (length + 2)];
        int k = area[x + 1 - 1 + (y + 1) * (length + 2)];
        int l = area[x + 1 + (y + 1 + 1) * (length + 2)];
        if (this.isValidTemperatureEdge(i, biome)
            && this.isValidTemperatureEdge(j, biome)
            && this.isValidTemperatureEdge(k, biome)
            && this.isValidTemperatureEdge(l, biome)) {
            values[x + y * length] = width;
        } else {
            values[x + y * length] = edge;
        }

        return true;
    }

    private boolean checkEdgeStrict(int[] area, int[] values, int x, int y, int length, int width, int biome, int edge) {
        if (width != biome) {
            return false;
        }

        int i = area[x + 1 + (y + 1 - 1) * (length + 2)];
        int j = area[x + 1 + 1 + (y + 1) * (length + 2)];
        int k = area[x + 1 - 1 + (y + 1) * (length + 2)];
        int l = area[x + 1 + (y + 1 + 1) * (length + 2)];
        if (isSame(i, biome) && isSame(j, biome) && isSame(k, biome) && isSame(l, biome)) {
            values[x + y * length] = width;
        } else {
            values[x + y * length] = edge;
        }

        return true;
    }

    private boolean isValidTemperatureEdge(int biome, int edge) {
        if (isSame(biome, edge)) {
            return true;
        } else {
            Biome biome2 = Biome.byId(biome);
            Biome biome3 = Biome.byId(edge);
            if (biome2 != null && biome3 != null) {
                Biome.TemperatureCategory temperatureCategory = biome2.getTemperatureCategory();
                Biome.TemperatureCategory temperatureCategory2 = biome3.getTemperatureCategory();
                return temperatureCategory == temperatureCategory2
                    || temperatureCategory == Biome.TemperatureCategory.MEDIUM
                    || temperatureCategory2 == Biome.TemperatureCategory.MEDIUM;
            } else {
                return false;
            }
        }
    }
}
