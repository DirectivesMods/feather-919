package net.minecraft.world.gen.chunk;

import com.google.common.collect.Lists;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.Blocks;
import net.minecraft.block.state.BlockState;
import net.minecraft.entity.living.mob.MobCategory;
import net.minecraft.util.ProgressListener;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.ChunkSource;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.gen.Generator;
import net.minecraft.world.gen.feature.DungeonFeature;
import net.minecraft.world.gen.feature.LakeFeature;
import net.minecraft.world.gen.structure.MineshaftStructure;
import net.minecraft.world.gen.structure.OceanMonumentStructure;
import net.minecraft.world.gen.structure.StrongholdStructure;
import net.minecraft.world.gen.structure.StructureFeature;
import net.minecraft.world.gen.structure.TempleStructure;
import net.minecraft.world.gen.structure.VillageStructure;

public class FlatChunkGenerator implements ChunkSource {
    private World world;
    private Random random;
    private final BlockState[] blocks = new BlockState[256];
    private final FlatWorldGeneratorSettings settings;
    private final List<StructureFeature> structures = Lists.newArrayList();
    private final boolean hasDecoration;
    private final boolean hasDungeons;
    private LakeFeature waterLake;
    private LakeFeature lavaLake;

    public FlatChunkGenerator(World world, long seed, boolean structures, String preset) {
        this.world = world;
        this.random = new Random(seed);
        this.settings = FlatWorldGeneratorSettings.of(preset);
        if (structures) {
            Map<String, Map<String, String>> map = this.settings.getFeatures();
            if (map.containsKey("village")) {
                Map<String, String> map2 = map.get("village");
                if (!map2.containsKey("size")) {
                    map2.put("size", "1");
                }

                this.structures.add(new VillageStructure(map2));
            }

            if (map.containsKey("biome_1")) {
                this.structures.add(new TempleStructure(map.get("biome_1")));
            }

            if (map.containsKey("mineshaft")) {
                this.structures.add(new MineshaftStructure(map.get("mineshaft")));
            }

            if (map.containsKey("stronghold")) {
                this.structures.add(new StrongholdStructure(map.get("stronghold")));
            }

            if (map.containsKey("oceanmonument")) {
                this.structures.add(new OceanMonumentStructure(map.get("oceanmonument")));
            }
        }

        if (this.settings.getFeatures().containsKey("lake")) {
            this.waterLake = new LakeFeature(Blocks.WATER);
        }

        if (this.settings.getFeatures().containsKey("lava_lake")) {
            this.lavaLake = new LakeFeature(Blocks.LAVA);
        }

        this.hasDungeons = this.settings.getFeatures().containsKey("dungeon");
        int i = 0;
        int j = 0;
        boolean bl = true;

        for (FlatWorldLayer flatWorldLayer : this.settings.getLayers()) {
            for (int k = flatWorldLayer.getY(); k < flatWorldLayer.getY() + flatWorldLayer.getSize(); k++) {
                BlockState blockState = flatWorldLayer.getBlockState();
                if (blockState.getBlock() != Blocks.AIR) {
                    bl = false;
                    this.blocks[k] = blockState;
                }
            }

            if (flatWorldLayer.getBlockState().getBlock() == Blocks.AIR) {
                j += flatWorldLayer.getSize();
            } else {
                i += flatWorldLayer.getSize() + j;
                j = 0;
            }
        }

        world.setSeaLevel(i);
        this.hasDecoration = bl ? false : this.settings.getFeatures().containsKey("decoration");
    }

    @Override
    public WorldChunk getChunk(int chunkX, int chunkZ) {
        ProtoChunk protoChunk = new ProtoChunk();

        for (int i = 0; i < this.blocks.length; i++) {
            BlockState blockState = this.blocks[i];
            if (blockState != null) {
                for (int j = 0; j < 16; j++) {
                    for (int k = 0; k < 16; k++) {
                        protoChunk.setBlockState(j, i, k, blockState);
                    }
                }
            }
        }

        for (Generator generator : this.structures) {
            generator.place(this, this.world, chunkX, chunkZ, protoChunk);
        }

        WorldChunk worldChunk = new WorldChunk(this.world, protoChunk, chunkX, chunkZ);
        Biome[] biomes = this.world.getBiomeSource().getBiomes(null, chunkX * 16, chunkZ * 16, 16, 16);
        byte[] bs = worldChunk.getBiomes();

        for (int l = 0; l < bs.length; l++) {
            bs[l] = (byte)biomes[l].id;
        }

        worldChunk.populateHeightMap();
        return worldChunk;
    }

    @Override
    public boolean hasChunk(int chunkX, int chunkZ) {
        return true;
    }

    @Override
    public void populateChunk(ChunkSource source, int chunkX, int chunkZ) {
        int i = chunkX * 16;
        int j = chunkZ * 16;
        BlockPos blockPos = new BlockPos(i, 0, j);
        Biome biome = this.world.getBiome(new BlockPos(i + 16, 0, j + 16));
        boolean bl = false;
        this.random.setSeed(this.world.getSeed());
        long l = this.random.nextLong() / 2L * 2L + 1L;
        long m = this.random.nextLong() / 2L * 2L + 1L;
        this.random.setSeed(chunkX * l + chunkZ * m ^ this.world.getSeed());
        ChunkPos chunkPos = new ChunkPos(chunkX, chunkZ);

        for (StructureFeature structureFeature : this.structures) {
            boolean bl2 = structureFeature.place(this.world, this.random, chunkPos);
            if (structureFeature instanceof VillageStructure) {
                bl |= bl2;
            }
        }

        if (this.waterLake != null && !bl && this.random.nextInt(4) == 0) {
            this.waterLake.place(this.world, this.random, blockPos.add(this.random.nextInt(16) + 8, this.random.nextInt(256), this.random.nextInt(16) + 8));
        }

        if (this.lavaLake != null && !bl && this.random.nextInt(8) == 0) {
            BlockPos blockPos2 = blockPos.add(this.random.nextInt(16) + 8, this.random.nextInt(this.random.nextInt(248) + 8), this.random.nextInt(16) + 8);
            if (blockPos2.getY() < this.world.getSeaLevel() || this.random.nextInt(10) == 0) {
                this.lavaLake.place(this.world, this.random, blockPos2);
            }
        }

        if (this.hasDungeons) {
            for (int k = 0; k < 8; k++) {
                new DungeonFeature()
                    .place(this.world, this.random, blockPos.add(this.random.nextInt(16) + 8, this.random.nextInt(256), this.random.nextInt(16) + 8));
            }
        }

        if (this.hasDecoration) {
            biome.decorate(this.world, this.random, blockPos);
        }
    }

    @Override
    public boolean populateChunkAfterTerrain(ChunkSource source, WorldChunk chunk, int chunkX, int chunkZ) {
        return false;
    }

    @Override
    public boolean save(boolean saveEntities, ProgressListener listener) {
        return true;
    }

    @Override
    public void flush() {
    }

    @Override
    public boolean tick() {
        return false;
    }

    @Override
    public boolean shouldSave() {
        return true;
    }

    @Override
    public String getDebugInfo() {
        return "FlatLevelSource";
    }

    @Override
    public List<Biome.SpawnEntry> getSpawnEntries(MobCategory category, BlockPos pos) {
        Biome biome = this.world.getBiome(pos);
        return biome.getSpawnEntries(category);
    }

    @Override
    public BlockPos findNearestStructure(World world, String type, BlockPos pos) {
        if ("Stronghold".equals(type)) {
            for (StructureFeature structureFeature : this.structures) {
                if (structureFeature instanceof StrongholdStructure) {
                    return structureFeature.findNearestPosition(world, pos);
                }
            }
        }

        return null;
    }

    @Override
    public int size() {
        return 0;
    }

    @Override
    public void placeStructures(WorldChunk chunk, int chunkX, int chunkZ) {
        for (StructureFeature structureFeature : this.structures) {
            structureFeature.place(this, this.world, chunkX, chunkZ, null);
        }
    }

    @Override
    public WorldChunk getChunk(BlockPos pos) {
        return this.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }
}
