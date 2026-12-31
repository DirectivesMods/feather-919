package net.minecraft.world.biome.layer;

import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.IntCache;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class RegionHillsLayer extends Layer {
    private static final Logger LOGGER = LogManager.getLogger();
    private Layer riverLayer;

    public RegionHillsLayer(long seed, Layer parent, Layer riverLayer) {
        super(seed);
        this.parent = parent;
        this.riverLayer = riverLayer;
    }

    @Override
    public int[] getArea(int x, int z, int sizeX, int sizeZ) {
        int[] is = this.parent.getArea(x - 1, z - 1, sizeX + 2, sizeZ + 2);
        int[] js = this.riverLayer.getArea(x - 1, z - 1, sizeX + 2, sizeZ + 2);
        int[] ks = IntCache.push(sizeX * sizeZ);

        for (int i = 0; i < sizeZ; i++) {
            for (int j = 0; j < sizeX; j++) {
                this.setChunkSeed(j + x, i + z);
                int k = is[j + 1 + (i + 1) * (sizeX + 2)];
                int l = js[j + 1 + (i + 1) * (sizeX + 2)];
                boolean bl = (l - 2) % 29 == 0;
                if (k > 255) {
                    LOGGER.debug("old! " + k);
                }

                if (k != 0 && l >= 2 && (l - 2) % 29 == 1 && k < 128) {
                    if (Biome.byId(k + 128) != null) {
                        ks[j + i * sizeX] = k + 128;
                    } else {
                        ks[j + i * sizeX] = k;
                    }
                } else if (this.nextInt(3) != 0 && !bl) {
                    ks[j + i * sizeX] = k;
                } else {
                    int m = k;
                    if (k == Biome.DESERT.id) {
                        m = Biome.DESERT_HILLS.id;
                    } else if (k == Biome.FOREST.id) {
                        m = Biome.FOREST_HILLS.id;
                    } else if (k == Biome.BIRCH_FOREST.id) {
                        m = Biome.BIRCH_FOREST_HILLS.id;
                    } else if (k == Biome.ROOFED_FOREST.id) {
                        m = Biome.PLAINS.id;
                    } else if (k == Biome.TAIGA.id) {
                        m = Biome.TAIGA_HILLS.id;
                    } else if (k == Biome.MEGA_TAIGA.id) {
                        m = Biome.MEGA_TAIGA_HILLS.id;
                    } else if (k == Biome.COLD_TAIGA.id) {
                        m = Biome.COLD_TAIGA_HILLS.id;
                    } else if (k == Biome.PLAINS.id) {
                        if (this.nextInt(3) == 0) {
                            m = Biome.FOREST_HILLS.id;
                        } else {
                            m = Biome.FOREST.id;
                        }
                    } else if (k == Biome.ICE_PLAINS.id) {
                        m = Biome.ICE_MOUNTAINS.id;
                    } else if (k == Biome.JUNGLE.id) {
                        m = Biome.JUNGLE_HILLS.id;
                    } else if (k == Biome.OCEAN.id) {
                        m = Biome.DEEP_OCEAN.id;
                    } else if (k == Biome.EXTREME_HILLS.id) {
                        m = Biome.EXTREME_HILLS_PLUS.id;
                    } else if (k == Biome.SAVANNA.id) {
                        m = Biome.SAVANNA_PLATEAU.id;
                    } else if (isSame(k, Biome.MESA_PLATEAU_F.id)) {
                        m = Biome.MESA.id;
                    } else if (k == Biome.DEEP_OCEAN.id && this.nextInt(3) == 0) {
                        int n = this.nextInt(2);
                        if (n == 0) {
                            m = Biome.PLAINS.id;
                        } else {
                            m = Biome.FOREST.id;
                        }
                    }

                    if (bl && m != k) {
                        if (Biome.byId(m + 128) != null) {
                            m += 128;
                        } else {
                            m = k;
                        }
                    }

                    if (m == k) {
                        ks[j + i * sizeX] = k;
                    } else {
                        int o = is[j + 1 + (i + 1 - 1) * (sizeX + 2)];
                        int p = is[j + 1 + 1 + (i + 1) * (sizeX + 2)];
                        int q = is[j + 1 - 1 + (i + 1) * (sizeX + 2)];
                        int r = is[j + 1 + (i + 1 + 1) * (sizeX + 2)];
                        int s = 0;
                        if (isSame(o, k)) {
                            s++;
                        }

                        if (isSame(p, k)) {
                            s++;
                        }

                        if (isSame(q, k)) {
                            s++;
                        }

                        if (isSame(r, k)) {
                            s++;
                        }

                        if (s >= 3) {
                            ks[j + i * sizeX] = m;
                        } else {
                            ks[j + i * sizeX] = k;
                        }
                    }
                }
            }
        }

        return ks;
    }
}
