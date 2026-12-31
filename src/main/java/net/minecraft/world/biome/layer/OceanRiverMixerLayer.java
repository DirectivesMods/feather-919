package net.minecraft.world.biome.layer;

import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.IntCache;

public class OceanRiverMixerLayer extends Layer {
    private Layer biomeLayer;
    private Layer riverLayer;

    public OceanRiverMixerLayer(long seed, Layer biomeLayer, Layer riverLayer) {
        super(seed);
        this.biomeLayer = biomeLayer;
        this.riverLayer = riverLayer;
    }

    @Override
    public void setLocalWorldSeed(long worldSeed) {
        this.biomeLayer.setLocalWorldSeed(worldSeed);
        this.riverLayer.setLocalWorldSeed(worldSeed);
        super.setLocalWorldSeed(worldSeed);
    }

    @Override
    public int[] getArea(int x, int z, int sizeX, int sizeZ) {
        int[] is = this.biomeLayer.getArea(x, z, sizeX, sizeZ);
        int[] js = this.riverLayer.getArea(x, z, sizeX, sizeZ);
        int[] ks = IntCache.push(sizeX * sizeZ);

        for (int i = 0; i < sizeX * sizeZ; i++) {
            if (is[i] == Biome.OCEAN.id || is[i] == Biome.DEEP_OCEAN.id) {
                ks[i] = is[i];
            } else if (js[i] == Biome.RIVER.id) {
                if (is[i] == Biome.ICE_PLAINS.id) {
                    ks[i] = Biome.FROZEN_RIVER.id;
                } else if (is[i] != Biome.MUSHROOM_ISLAND.id && is[i] != Biome.MUSHROOM_ISLAND_SHORE.id) {
                    ks[i] = js[i] & 0xFF;
                } else {
                    ks[i] = Biome.MUSHROOM_ISLAND_SHORE.id;
                }
            } else {
                ks[i] = is[i];
            }
        }

        return ks;
    }
}
