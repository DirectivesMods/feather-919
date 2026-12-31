package net.minecraft.world.gen.chunk;

import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.FallingBlock;
import net.minecraft.entity.living.mob.MobCategory;
import net.minecraft.util.ProgressListener;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.NaturalSpawner;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.ChunkSource;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.gen.Generator;
import net.minecraft.world.gen.WorldGeneratorType;
import net.minecraft.world.gen.carver.CaveWorldCarver;
import net.minecraft.world.gen.carver.RavineWorldCarver;
import net.minecraft.world.gen.feature.DungeonFeature;
import net.minecraft.world.gen.feature.LakeFeature;
import net.minecraft.world.gen.noise.PerlinNoise;
import net.minecraft.world.gen.noise.PerlinSimplexNoise;
import net.minecraft.world.gen.structure.MineshaftStructure;
import net.minecraft.world.gen.structure.OceanMonumentStructure;
import net.minecraft.world.gen.structure.StrongholdStructure;
import net.minecraft.world.gen.structure.TempleStructure;
import net.minecraft.world.gen.structure.VillageStructure;
import net.ornithemc.feather.constants.SetBlockFlags;

public class OverworldChunkGenerator implements ChunkSource {
    private Random random;
    private PerlinNoise minLimitPerlinNoise;
    private PerlinNoise maxLimitPerlinNoise;
    private PerlinNoise perlinNoise1;
    private PerlinSimplexNoise perlinNoise3;
    public PerlinNoise scaleNoise;
    public PerlinNoise depthNoise;
    public PerlinNoise forestNoise;
    private World world;
    private final boolean placeStructures;
    private WorldGeneratorType type;
    private final double[] heightMap;
    private final float[] biomeWeights;
    private OverworldGeneratorOptions options;
    private Block defaultLiquid = Blocks.WATER;
    private double[] depthBuffer = new double[256];
    private Generator cave = new CaveWorldCarver();
    private StrongholdStructure stronghold = new StrongholdStructure();
    private VillageStructure village = new VillageStructure();
    private MineshaftStructure mineshaft = new MineshaftStructure();
    private TempleStructure temple = new TempleStructure();
    private Generator ravine = new RavineWorldCarver();
    private OceanMonumentStructure oceanMonument = new OceanMonumentStructure();
    private Biome[] biomes;
    double[] perlinNoiseBuffer;
    double[] minLimitPerlinNoiseBuffer;
    double[] maxLimitPerlinNoiseBuffer;
    double[] depthNoiseBuffer;

    public OverworldChunkGenerator(World world, long seed, boolean placeStructures, String generatorOptions) {
        this.world = world;
        this.placeStructures = placeStructures;
        this.type = world.getData().getGeneratorType();
        this.random = new Random(seed);
        this.minLimitPerlinNoise = new PerlinNoise(this.random, 16);
        this.maxLimitPerlinNoise = new PerlinNoise(this.random, 16);
        this.perlinNoise1 = new PerlinNoise(this.random, 8);
        this.perlinNoise3 = new PerlinSimplexNoise(this.random, 4);
        this.scaleNoise = new PerlinNoise(this.random, 10);
        this.depthNoise = new PerlinNoise(this.random, 16);
        this.forestNoise = new PerlinNoise(this.random, 8);
        this.heightMap = new double[825];
        this.biomeWeights = new float[25];

        for (int i = -2; i <= 2; i++) {
            for (int j = -2; j <= 2; j++) {
                float f = 10.0F / MathHelper.sqrt(i * i + j * j + 0.2F);
                this.biomeWeights[i + 2 + (j + 2) * 5] = f;
            }
        }

        if (generatorOptions != null) {
            this.options = OverworldGeneratorOptions.Builder.fromJson(generatorOptions).build();
            this.defaultLiquid = this.options.useLavaOceans ? Blocks.LAVA : Blocks.WATER;
            world.setSeaLevel(this.options.seaLevel);
        }
    }

    public void buildTerrain(int chunkX, int chunkZ, ProtoChunk blocks) {
        this.biomes = this.world.getBiomeSource().getNoiseBiomes(this.biomes, chunkX * 4 - 2, chunkZ * 4 - 2, 10, 10);
        this.generateHeightMap(chunkX * 4, 0, chunkZ * 4);

        for (int i = 0; i < 4; i++) {
            int j = i * 5;
            int k = (i + 1) * 5;

            for (int l = 0; l < 4; l++) {
                int m = (j + l) * 33;
                int n = (j + l + 1) * 33;
                int o = (k + l) * 33;
                int p = (k + l + 1) * 33;

                for (int q = 0; q < 32; q++) {
                    double d = 0.125;
                    double e = this.heightMap[m + q];
                    double f = this.heightMap[n + q];
                    double g = this.heightMap[o + q];
                    double h = this.heightMap[p + q];
                    double r = (this.heightMap[m + q + 1] - e) * d;
                    double s = (this.heightMap[n + q + 1] - f) * d;
                    double t = (this.heightMap[o + q + 1] - g) * d;
                    double u = (this.heightMap[p + q + 1] - h) * d;

                    for (int v = 0; v < 8; v++) {
                        double w = 0.25;
                        double x = e;
                        double y = f;
                        double z = (g - e) * w;
                        double aa = (h - f) * w;

                        for (int ab = 0; ab < 4; ab++) {
                            double ac = 0.25;
                            double ad = x;
                            double ae = (y - x) * ac;
                            ad -= ae;

                            for (int af = 0; af < 4; af++) {
                                if ((ad += ae) > 0.0) {
                                    blocks.setBlockState(i * 4 + ab, q * 8 + v, l * 4 + af, Blocks.STONE.defaultState());
                                } else if (q * 8 + v < this.options.seaLevel) {
                                    blocks.setBlockState(i * 4 + ab, q * 8 + v, l * 4 + af, this.defaultLiquid.defaultState());
                                }
                            }

                            x += z;
                            y += aa;
                        }

                        e += r;
                        f += s;
                        g += t;
                        h += u;
                    }
                }
            }
        }
    }

    public void buildSurfaces(int chunkX, int chunkZ, ProtoChunk blocks, Biome[] biomes) {
        double d = 0.03125;
        this.depthBuffer = this.perlinNoise3.getRegion(this.depthBuffer, chunkX * 16, chunkZ * 16, 16, 16, d * 2.0, d * 2.0, 1.0);

        for (int i = 0; i < 16; i++) {
            for (int j = 0; j < 16; j++) {
                Biome biome = biomes[j + i * 16];
                biome.prepareAndBuildSurfaces(this.world, this.random, blocks, chunkX * 16 + i, chunkZ * 16 + j, this.depthBuffer[j + i * 16]);
            }
        }
    }

    @Override
    public WorldChunk getChunk(int chunkX, int chunkZ) {
        this.random.setSeed(chunkX * 341873128712L + chunkZ * 132897987541L);
        ProtoChunk protoChunk = new ProtoChunk();
        this.buildTerrain(chunkX, chunkZ, protoChunk);
        this.biomes = this.world.getBiomeSource().getBiomes(this.biomes, chunkX * 16, chunkZ * 16, 16, 16);
        this.buildSurfaces(chunkX, chunkZ, protoChunk, this.biomes);
        if (this.options.useCaves) {
            this.cave.place(this, this.world, chunkX, chunkZ, protoChunk);
        }

        if (this.options.useRavines) {
            this.ravine.place(this, this.world, chunkX, chunkZ, protoChunk);
        }

        if (this.options.useMineshafts && this.placeStructures) {
            this.mineshaft.place(this, this.world, chunkX, chunkZ, protoChunk);
        }

        if (this.options.useVillages && this.placeStructures) {
            this.village.place(this, this.world, chunkX, chunkZ, protoChunk);
        }

        if (this.options.useStrongholds && this.placeStructures) {
            this.stronghold.place(this, this.world, chunkX, chunkZ, protoChunk);
        }

        if (this.options.useTemples && this.placeStructures) {
            this.temple.place(this, this.world, chunkX, chunkZ, protoChunk);
        }

        if (this.options.useMonuments && this.placeStructures) {
            this.oceanMonument.place(this, this.world, chunkX, chunkZ, protoChunk);
        }

        WorldChunk worldChunk = new WorldChunk(this.world, protoChunk, chunkX, chunkZ);
        byte[] bs = worldChunk.getBiomes();

        for (int i = 0; i < bs.length; i++) {
            bs[i] = (byte)this.biomes[i].id;
        }

        worldChunk.populateHeightMap();
        return worldChunk;
    }

    private void generateHeightMap(int x, int y, int z) {
        this.depthNoiseBuffer = this.depthNoise
            .getRegion(this.depthNoiseBuffer, x, z, 5, 5, this.options.depthNoiseScaleX, this.options.depthNoiseScaleZ, this.options.depthNoiseScaleExponent);
        float f = this.options.coordinateScale;
        float g = this.options.heightScale;
        this.perlinNoiseBuffer = this.perlinNoise1
            .getRegion(
                this.perlinNoiseBuffer, x, y, z, 5, 33, 5, f / this.options.mainNoiseScaleX, g / this.options.mainNoiseScaleY, f / this.options.mainNoiseScaleZ
            );
        this.minLimitPerlinNoiseBuffer = this.minLimitPerlinNoise.getRegion(this.minLimitPerlinNoiseBuffer, x, y, z, 5, 33, 5, f, g, f);
        this.maxLimitPerlinNoiseBuffer = this.maxLimitPerlinNoise.getRegion(this.maxLimitPerlinNoiseBuffer, x, y, z, 5, 33, 5, f, g, f);
        int var37 = 0;
        int var36 = 0;
        int i = 0;
        int j = 0;

        for (int k = 0; k < 5; k++) {
            for (int l = 0; l < 5; l++) {
                float h = 0.0F;
                float m = 0.0F;
                float n = 0.0F;
                int o = 2;
                Biome biome = this.biomes[k + 2 + (l + 2) * 10];

                for (int p = -o; p <= o; p++) {
                    for (int q = -o; q <= o; q++) {
                        Biome biome2 = this.biomes[k + p + 2 + (l + q + 2) * 10];
                        float r = this.options.biomeDepthOffset + biome2.baseHeight * this.options.biomeDepthWeight;
                        float s = this.options.biomeScaleOffset + biome2.heightVariation * this.options.biomeScaleWeight;
                        if (this.type == WorldGeneratorType.AMPLIFIED && r > 0.0F) {
                            r = 1.0F + r * 2.0F;
                            s = 1.0F + s * 4.0F;
                        }

                        float t = this.biomeWeights[p + 2 + (q + 2) * 5] / (r + 2.0F);
                        if (biome2.baseHeight > biome.baseHeight) {
                            t /= 2.0F;
                        }

                        h += s * t;
                        m += r * t;
                        n += t;
                    }
                }

                h /= n;
                m /= n;
                h = h * 0.9F + 0.1F;
                m = (m * 4.0F - 1.0F) / 8.0F;
                double d = this.depthNoiseBuffer[j] / 8000.0;
                if (d < 0.0) {
                    d = -d * 0.3;
                }

                d = d * 3.0 - 2.0;
                if (d < 0.0) {
                    d /= 2.0;
                    if (d < -1.0) {
                        d = -1.0;
                    }

                    d /= 1.4;
                    d /= 2.0;
                } else {
                    if (d > 1.0) {
                        d = 1.0;
                    }

                    d /= 8.0;
                }

                j++;
                double e = m;
                double u = h;
                e += d * 0.2;
                e = e * this.options.baseSize / 8.0;
                double v = this.options.baseSize + e * 4.0;

                for (int w = 0; w < 33; w++) {
                    double aa = (w - v) * this.options.stretchY * 128.0 / 256.0 / u;
                    if (aa < 0.0) {
                        aa *= 4.0;
                    }

                    double ab = this.minLimitPerlinNoiseBuffer[i] / this.options.lowerLimitScale;
                    double ac = this.maxLimitPerlinNoiseBuffer[i] / this.options.upperLimitScale;
                    double ad = (this.perlinNoiseBuffer[i] / 10.0 + 1.0) / 2.0;
                    double ae = MathHelper.clampedLerp(ab, ac, ad) - aa;
                    if (w > 29) {
                        double af = (w - 29) / 3.0F;
                        ae = ae * (1.0 - af) + -10.0 * af;
                    }

                    this.heightMap[i] = ae;
                    i++;
                }
            }
        }
    }

    @Override
    public boolean hasChunk(int chunkX, int chunkZ) {
        return true;
    }

    @Override
    public void populateChunk(ChunkSource source, int chunkX, int chunkZ) {
        FallingBlock.fallImmediately = true;
        int i = chunkX * 16;
        int j = chunkZ * 16;
        BlockPos blockPos = new BlockPos(i, 0, j);
        Biome biome = this.world.getBiome(blockPos.add(16, 0, 16));
        this.random.setSeed(this.world.getSeed());
        long l = this.random.nextLong() / 2L * 2L + 1L;
        long m = this.random.nextLong() / 2L * 2L + 1L;
        this.random.setSeed(chunkX * l + chunkZ * m ^ this.world.getSeed());
        boolean bl = false;
        ChunkPos chunkPos = new ChunkPos(chunkX, chunkZ);
        if (this.options.useMineshafts && this.placeStructures) {
            this.mineshaft.place(this.world, this.random, chunkPos);
        }

        if (this.options.useVillages && this.placeStructures) {
            bl = this.village.place(this.world, this.random, chunkPos);
        }

        if (this.options.useStrongholds && this.placeStructures) {
            this.stronghold.place(this.world, this.random, chunkPos);
        }

        if (this.options.useTemples && this.placeStructures) {
            this.temple.place(this.world, this.random, chunkPos);
        }

        if (this.options.useMonuments && this.placeStructures) {
            this.oceanMonument.place(this.world, this.random, chunkPos);
        }

        if (biome != Biome.DESERT && biome != Biome.DESERT_HILLS && this.options.useWaterLakes && !bl && this.random.nextInt(this.options.waterLakeChance) == 0
            )
         {
            int k = this.random.nextInt(16) + 8;
            int n = this.random.nextInt(256);
            int o = this.random.nextInt(16) + 8;
            new LakeFeature(Blocks.WATER).place(this.world, this.random, blockPos.add(k, n, o));
        }

        if (!bl && this.random.nextInt(this.options.lavaLakeChance / 10) == 0 && this.options.useLavaLakes) {
            int p = this.random.nextInt(16) + 8;
            int q = this.random.nextInt(this.random.nextInt(248) + 8);
            int r = this.random.nextInt(16) + 8;
            if (q < this.world.getSeaLevel() || this.random.nextInt(this.options.lavaLakeChance / 8) == 0) {
                new LakeFeature(Blocks.LAVA).place(this.world, this.random, blockPos.add(p, q, r));
            }
        }

        if (this.options.useDungeons) {
            for (int s = 0; s < this.options.dungeonChance; s++) {
                int t = this.random.nextInt(16) + 8;
                int u = this.random.nextInt(256);
                int v = this.random.nextInt(16) + 8;
                new DungeonFeature().place(this.world, this.random, blockPos.add(t, u, v));
            }
        }

        biome.decorate(this.world, this.random, new BlockPos(i, 0, j));
        NaturalSpawner.populateChunk(this.world, biome, i + 8, j + 8, 16, 16, this.random);
        blockPos = blockPos.add(8, 0, 8);

        for (int w = 0; w < 16; w++) {
            for (int x = 0; x < 16; x++) {
                BlockPos blockPos2 = this.world.getPrecipitationHeight(blockPos.add(w, 0, x));
                BlockPos blockPos3 = blockPos2.down();
                if (this.world.canFreeze(blockPos3)) {
                    this.world.setBlockState(blockPos3, Blocks.ICE.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
                }

                if (this.world.canSnowFall(blockPos2, true)) {
                    this.world.setBlockState(blockPos2, Blocks.SNOW_LAYER.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
                }
            }
        }

        FallingBlock.fallImmediately = false;
    }

    @Override
    public boolean populateChunkAfterTerrain(ChunkSource source, WorldChunk chunk, int chunkX, int chunkZ) {
        boolean bl = false;
        if (this.options.useMonuments && this.placeStructures && chunk.getInhabitedTime() < 3600L) {
            bl |= this.oceanMonument.place(this.world, this.random, new ChunkPos(chunkX, chunkZ));
        }

        return bl;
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
        return "RandomLevelSource";
    }

    @Override
    public List<Biome.SpawnEntry> getSpawnEntries(MobCategory category, BlockPos pos) {
        Biome biome = this.world.getBiome(pos);
        if (this.placeStructures) {
            if (category == MobCategory.MONSTER && this.temple.isWitchHut(pos)) {
                return this.temple.getSpawnEntries();
            }

            if (category == MobCategory.MONSTER && this.options.useMonuments && this.oceanMonument.isInsideBounds(this.world, pos)) {
                return this.oceanMonument.getSpawnEntries();
            }
        }

        return biome.getSpawnEntries(category);
    }

    @Override
    public BlockPos findNearestStructure(World world, String type, BlockPos pos) {
        return "Stronghold".equals(type) && this.stronghold != null ? this.stronghold.findNearestPosition(world, pos) : null;
    }

    @Override
    public int size() {
        return 0;
    }

    @Override
    public void placeStructures(WorldChunk chunk, int chunkX, int chunkZ) {
        if (this.options.useMineshafts && this.placeStructures) {
            this.mineshaft.place(this, this.world, chunkX, chunkZ, null);
        }

        if (this.options.useVillages && this.placeStructures) {
            this.village.place(this, this.world, chunkX, chunkZ, null);
        }

        if (this.options.useStrongholds && this.placeStructures) {
            this.stronghold.place(this, this.world, chunkX, chunkZ, null);
        }

        if (this.options.useTemples && this.placeStructures) {
            this.temple.place(this, this.world, chunkX, chunkZ, null);
        }

        if (this.options.useMonuments && this.placeStructures) {
            this.oceanMonument.place(this, this.world, chunkX, chunkZ, null);
        }
    }

    @Override
    public WorldChunk getChunk(BlockPos pos) {
        return this.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }
}
