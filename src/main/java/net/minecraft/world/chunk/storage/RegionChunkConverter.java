package net.minecraft.world.chunk.storage;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.chunk.ChunkNibbleStorage;
import net.ornithemc.feather.constants.NbtTypes;

public class RegionChunkConverter {
    public static RegionChunkConverter.RegionChunk loadChunk(NbtCompound nbt) {
        int i = nbt.getInt("xPos");
        int j = nbt.getInt("zPos");
        RegionChunkConverter.RegionChunk regionChunk = new RegionChunkConverter.RegionChunk(i, j);
        regionChunk.blocks = nbt.getByteArray("Blocks");
        regionChunk.data = new AlphaChunkDataArray(nbt.getByteArray("Data"), 7);
        regionChunk.skyLight = new AlphaChunkDataArray(nbt.getByteArray("SkyLight"), 7);
        regionChunk.blockLight = new AlphaChunkDataArray(nbt.getByteArray("BlockLight"), 7);
        regionChunk.heightMap = nbt.getByteArray("HeightMap");
        regionChunk.terrainPopulated = nbt.getBoolean("TerrainPopulated");
        regionChunk.entities = nbt.getList("Entities", NbtTypes.COMPOUND);
        regionChunk.blockEntities = nbt.getList("TileEntities", NbtTypes.COMPOUND);
        regionChunk.scheduledTicks = nbt.getList("TileTicks", NbtTypes.COMPOUND);

        try {
            regionChunk.lastUpdate = nbt.getLong("LastUpdate");
        } catch (ClassCastException classCastException) {
            regionChunk.lastUpdate = nbt.getInt("LastUpdate");
        }

        return regionChunk;
    }

    public static void convertChunkToAnvil(RegionChunkConverter.RegionChunk chunk, NbtCompound nbt, BiomeSource biomeSource) {
        nbt.putInt("xPos", chunk.chunkX);
        nbt.putInt("zPos", chunk.chunkZ);
        nbt.putLong("LastUpdate", chunk.lastUpdate);
        int[] is = new int[chunk.heightMap.length];

        for (int i = 0; i < chunk.heightMap.length; i++) {
            is[i] = chunk.heightMap[i];
        }

        nbt.putIntArray("HeightMap", is);
        nbt.putBoolean("TerrainPopulated", chunk.terrainPopulated);
        NbtList nbtList = new NbtList();

        for (int j = 0; j < 8; j++) {
            boolean bl = true;

            for (int k = 0; k < 16 && bl; k++) {
                for (int l = 0; l < 16 && bl; l++) {
                    for (int m = 0; m < 16; m++) {
                        int n = k << 11 | m << 7 | l + (j << 4);
                        int o = chunk.blocks[n];
                        if (o != 0) {
                            bl = false;
                            break;
                        }
                    }
                }
            }

            if (!bl) {
                byte[] bs = new byte[4096];
                ChunkNibbleStorage chunkNibbleStorage = new ChunkNibbleStorage();
                ChunkNibbleStorage chunkNibbleStorage2 = new ChunkNibbleStorage();
                ChunkNibbleStorage chunkNibbleStorage3 = new ChunkNibbleStorage();

                for (int p = 0; p < 16; p++) {
                    for (int q = 0; q < 16; q++) {
                        for (int r = 0; r < 16; r++) {
                            int s = p << 11 | r << 7 | q + (j << 4);
                            int t = chunk.blocks[s];
                            bs[q << 8 | r << 4 | p] = (byte)(t & 0xFF);
                            chunkNibbleStorage.set(p, q, r, chunk.data.get(p, q + (j << 4), r));
                            chunkNibbleStorage2.set(p, q, r, chunk.skyLight.get(p, q + (j << 4), r));
                            chunkNibbleStorage3.set(p, q, r, chunk.blockLight.get(p, q + (j << 4), r));
                        }
                    }
                }

                NbtCompound nbtCompound = new NbtCompound();
                nbtCompound.putByte("Y", (byte)(j & 0xFF));
                nbtCompound.putByteArray("Blocks", bs);
                nbtCompound.putByteArray("Data", chunkNibbleStorage.getData());
                nbtCompound.putByteArray("SkyLight", chunkNibbleStorage2.getData());
                nbtCompound.putByteArray("BlockLight", chunkNibbleStorage3.getData());
                nbtList.addElement(nbtCompound);
            }
        }

        nbt.put("Sections", nbtList);
        byte[] cs = new byte[256];
        BlockPos.Mutable mutable = new BlockPos.Mutable();

        for (int u = 0; u < 16; u++) {
            for (int v = 0; v < 16; v++) {
                mutable.set(chunk.chunkX << 4 | u, 0, chunk.chunkZ << 4 | v);
                cs[v << 4 | u] = (byte)(biomeSource.getBiome(mutable, Biome.DEFAULT).id & 0xFF);
            }
        }

        nbt.putByteArray("Biomes", cs);
        nbt.put("Entities", chunk.entities);
        nbt.put("TileEntities", chunk.blockEntities);
        if (chunk.scheduledTicks != null) {
            nbt.put("TileTicks", chunk.scheduledTicks);
        }
    }

    public static class RegionChunk {
        public long lastUpdate;
        public boolean terrainPopulated;
        public byte[] heightMap;
        public AlphaChunkDataArray blockLight;
        public AlphaChunkDataArray skyLight;
        public AlphaChunkDataArray data;
        public byte[] blocks;
        public NbtList entities;
        public NbtList blockEntities;
        public NbtList scheduledTicks;
        public final int chunkX;
        public final int chunkZ;

        public RegionChunk(int chunkX, int chunkZ) {
            this.chunkX = chunkX;
            this.chunkZ = chunkZ;
        }
    }
}
