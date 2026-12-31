package net.minecraft.world.gen.chunk;

import java.util.List;
import java.util.Random;
import net.minecraft.block.Blocks;
import net.minecraft.block.FallingBlock;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.predicate.BlockPredicate;
import net.minecraft.entity.living.mob.MobCategory;
import net.minecraft.util.ProgressListener;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.ChunkSource;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.gen.Generator;
import net.minecraft.world.gen.carver.NetherCaveCarver;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.FirePatchFeature;
import net.minecraft.world.gen.feature.GlowstoneClusterFeature;
import net.minecraft.world.gen.feature.LiquidPocketFeature;
import net.minecraft.world.gen.feature.PlantFeature;
import net.minecraft.world.gen.feature.UpsideDownGlowstoneClusterFeature;
import net.minecraft.world.gen.feature.VeinFeature;
import net.minecraft.world.gen.noise.PerlinNoise;
import net.minecraft.world.gen.structure.FortressStructure;

public class NetherChunkGenerator implements ChunkSource {
    private final World world;
    private final boolean placeStructures;
    private final Random random;
    private double[] sandBuffer = new double[256];
    private double[] gravelBuffer = new double[256];
    private double[] depthBuffer = new double[256];
    private double[] heightMap;
    private final PerlinNoise minLimitPerlinNoise;
    private final PerlinNoise maxLimitPerlinNoise;
    private final PerlinNoise perlinNoise1;
    private final PerlinNoise perlinNoise2;
    private final PerlinNoise perlinNoise3;
    public final PerlinNoise scaleNoise;
    public final PerlinNoise depthNoise;
    private final FirePatchFeature firePatch = new FirePatchFeature();
    private final UpsideDownGlowstoneClusterFeature upsideDownGlowstoneCluster = new UpsideDownGlowstoneClusterFeature();
    private final GlowstoneClusterFeature glowstoneCluster = new GlowstoneClusterFeature();
    private final Feature quartzOreVein = new VeinFeature(Blocks.QUARTZ_ORE.defaultState(), 14, BlockPredicate.of(Blocks.NETHERRACK));
    private final LiquidPocketFeature enclosedLavaPocket = new LiquidPocketFeature(Blocks.FLOWING_LAVA, true);
    private final LiquidPocketFeature exposableLavaPocket = new LiquidPocketFeature(Blocks.FLOWING_LAVA, false);
    private final PlantFeature brownMushroom = new PlantFeature(Blocks.BROWN_MUSHROOM);
    private final PlantFeature redMushroom = new PlantFeature(Blocks.RED_MUSHROOM);
    private final FortressStructure fortress = new FortressStructure();
    private final Generator cave = new NetherCaveCarver();
    double[] perlinNoiseBuffer;
    double[] minLimitPerlinNoiseBuffer;
    double[] maxLimitPerlinNoiseBuffer;
    double[] scaleNoiseBuffer;
    double[] depthNoiseBuffer;

    public NetherChunkGenerator(World world, boolean placeStructures, long seed) {
        this.world = world;
        this.placeStructures = placeStructures;
        this.random = new Random(seed);
        this.minLimitPerlinNoise = new PerlinNoise(this.random, 16);
        this.maxLimitPerlinNoise = new PerlinNoise(this.random, 16);
        this.perlinNoise1 = new PerlinNoise(this.random, 8);
        this.perlinNoise2 = new PerlinNoise(this.random, 4);
        this.perlinNoise3 = new PerlinNoise(this.random, 4);
        this.scaleNoise = new PerlinNoise(this.random, 10);
        this.depthNoise = new PerlinNoise(this.random, 16);
        world.setSeaLevel(63);
    }

    public void buildTerrain(int chunkX, int chunkZ, ProtoChunk blocks) {
        int i = 4;
        int j = this.world.getSeaLevel() / 2 + 1;
        int k = i + 1;
        int l = 17;
        int m = i + 1;
        this.heightMap = this.generateHeightMap(this.heightMap, chunkX * i, 0, chunkZ * i, k, l, m);

        for (int n = 0; n < i; n++) {
            for (int o = 0; o < i; o++) {
                for (int p = 0; p < 16; p++) {
                    double d = 0.125;
                    double e = this.heightMap[((n + 0) * m + o + 0) * l + p + 0];
                    double f = this.heightMap[((n + 0) * m + o + 1) * l + p + 0];
                    double g = this.heightMap[((n + 1) * m + o + 0) * l + p + 0];
                    double h = this.heightMap[((n + 1) * m + o + 1) * l + p + 0];
                    double q = (this.heightMap[((n + 0) * m + o + 0) * l + p + 1] - e) * d;
                    double r = (this.heightMap[((n + 0) * m + o + 1) * l + p + 1] - f) * d;
                    double s = (this.heightMap[((n + 1) * m + o + 0) * l + p + 1] - g) * d;
                    double t = (this.heightMap[((n + 1) * m + o + 1) * l + p + 1] - h) * d;

                    for (int u = 0; u < 8; u++) {
                        double v = 0.25;
                        double w = e;
                        double x = f;
                        double y = (g - e) * v;
                        double z = (h - f) * v;

                        for (int aa = 0; aa < 4; aa++) {
                            double ab = 0.25;
                            double ac = w;
                            double ad = (x - w) * ab;

                            for (int ae = 0; ae < 4; ae++) {
                                BlockState blockState = null;
                                if (p * 8 + u < j) {
                                    blockState = Blocks.LAVA.defaultState();
                                }

                                if (ac > 0.0) {
                                    blockState = Blocks.NETHERRACK.defaultState();
                                }

                                int af = aa + n * 4;
                                int ag = u + p * 8;
                                int ah = ae + o * 4;
                                blocks.setBlockState(af, ag, ah, blockState);
                                ac += ad;
                            }

                            w += y;
                            x += z;
                        }

                        e += q;
                        f += r;
                        g += s;
                        h += t;
                    }
                }
            }
        }
    }

    public void buildSurfaces(int chunkX, int chunkZ, ProtoChunk blocks) {
        int i = this.world.getSeaLevel() + 1;
        double d = 0.03125;
        this.sandBuffer = this.perlinNoise2.getRegion(this.sandBuffer, chunkX * 16, chunkZ * 16, 0, 16, 16, 1, d, d, 1.0);
        this.gravelBuffer = this.perlinNoise2.getRegion(this.gravelBuffer, chunkX * 16, 109, chunkZ * 16, 16, 1, 16, d, 1.0, d);
        this.depthBuffer = this.perlinNoise3.getRegion(this.depthBuffer, chunkX * 16, chunkZ * 16, 0, 16, 16, 1, d * 2.0, d * 2.0, d * 2.0);

        for (int j = 0; j < 16; j++) {
            for (int k = 0; k < 16; k++) {
                boolean bl = this.sandBuffer[j + k * 16] + this.random.nextDouble() * 0.2 > 0.0;
                boolean bl2 = this.gravelBuffer[j + k * 16] + this.random.nextDouble() * 0.2 > 0.0;
                int l = (int)(this.depthBuffer[j + k * 16] / 3.0 + 3.0 + this.random.nextDouble() * 0.25);
                int m = -1;
                BlockState blockState = Blocks.NETHERRACK.defaultState();
                BlockState blockState2 = Blocks.NETHERRACK.defaultState();

                for (int n = 127; n >= 0; n--) {
                    if (n < 127 - this.random.nextInt(5) && n > this.random.nextInt(5)) {
                        BlockState blockState3 = blocks.getBlockState(k, n, j);
                        if (blockState3.getBlock() == null || blockState3.getBlock().getMaterial() == Material.AIR) {
                            m = -1;
                        } else if (blockState3.getBlock() == Blocks.NETHERRACK) {
                            if (m == -1) {
                                if (l <= 0) {
                                    blockState = null;
                                    blockState2 = Blocks.NETHERRACK.defaultState();
                                } else if (n >= i - 4 && n <= i + 1) {
                                    blockState = Blocks.NETHERRACK.defaultState();
                                    blockState2 = Blocks.NETHERRACK.defaultState();
                                    if (bl2) {
                                        blockState = Blocks.GRAVEL.defaultState();
                                        blockState2 = Blocks.NETHERRACK.defaultState();
                                    }

                                    if (bl) {
                                        blockState = Blocks.SOUL_SAND.defaultState();
                                        blockState2 = Blocks.SOUL_SAND.defaultState();
                                    }
                                }

                                if (n < i && (blockState == null || blockState.getBlock().getMaterial() == Material.AIR)) {
                                    blockState = Blocks.LAVA.defaultState();
                                }

                                m = l;
                                if (n >= i - 1) {
                                    blocks.setBlockState(k, n, j, blockState);
                                } else {
                                    blocks.setBlockState(k, n, j, blockState2);
                                }
                            } else if (m > 0) {
                                m--;
                                blocks.setBlockState(k, n, j, blockState2);
                            }
                        }
                    } else {
                        blocks.setBlockState(k, n, j, Blocks.BEDROCK.defaultState());
                    }
                }
            }
        }
    }

    @Override
    public WorldChunk getChunk(int chunkX, int chunkZ) {
        this.random.setSeed(chunkX * 341873128712L + chunkZ * 132897987541L);
        ProtoChunk protoChunk = new ProtoChunk();
        this.buildTerrain(chunkX, chunkZ, protoChunk);
        this.buildSurfaces(chunkX, chunkZ, protoChunk);
        this.cave.place(this, this.world, chunkX, chunkZ, protoChunk);
        if (this.placeStructures) {
            this.fortress.place(this, this.world, chunkX, chunkZ, protoChunk);
        }

        WorldChunk worldChunk = new WorldChunk(this.world, protoChunk, chunkX, chunkZ);
        Biome[] biomes = this.world.getBiomeSource().getBiomes(null, chunkX * 16, chunkZ * 16, 16, 16);
        byte[] bs = worldChunk.getBiomes();

        for (int i = 0; i < bs.length; i++) {
            bs[i] = (byte)biomes[i].id;
        }

        worldChunk.resetBorderLightChecks();
        return worldChunk;
    }

    private double[] generateHeightMap(double[] heightMap, int x, int y, int z, int sizeX, int sizeY, int sizeZ) {
        if (heightMap == null) {
            heightMap = new double[sizeX * sizeY * sizeZ];
        }

        double d = 684.412;
        double e = 2053.236;
        this.scaleNoiseBuffer = this.scaleNoise.getRegion(this.scaleNoiseBuffer, x, y, z, sizeX, 1, sizeZ, 1.0, 0.0, 1.0);
        this.depthNoiseBuffer = this.depthNoise.getRegion(this.depthNoiseBuffer, x, y, z, sizeX, 1, sizeZ, 100.0, 0.0, 100.0);
        this.perlinNoiseBuffer = this.perlinNoise1.getRegion(this.perlinNoiseBuffer, x, y, z, sizeX, sizeY, sizeZ, d / 80.0, e / 60.0, d / 80.0);
        this.minLimitPerlinNoiseBuffer = this.minLimitPerlinNoise.getRegion(this.minLimitPerlinNoiseBuffer, x, y, z, sizeX, sizeY, sizeZ, d, e, d);
        this.maxLimitPerlinNoiseBuffer = this.maxLimitPerlinNoise.getRegion(this.maxLimitPerlinNoiseBuffer, x, y, z, sizeX, sizeY, sizeZ, d, e, d);
        int i = 0;
        double[] ds = new double[sizeY];

        for (int j = 0; j < sizeY; j++) {
            ds[j] = Math.cos(j * Math.PI * 6.0 / sizeY) * 2.0;
            double f = j;
            if (j > sizeY / 2) {
                f = sizeY - 1 - j;
            }

            if (f < 4.0) {
                f = 4.0 - f;
                ds[j] -= f * f * f * 10.0;
            }
        }

        for (int k = 0; k < sizeX; k++) {
            for (int l = 0; l < sizeZ; l++) {
                double g = 0.0;

                for (int m = 0; m < sizeY; m++) {
                    double h = 0.0;
                    double n = ds[m];
                    double o = this.minLimitPerlinNoiseBuffer[i] / 512.0;
                    double p = this.maxLimitPerlinNoiseBuffer[i] / 512.0;
                    double q = (this.perlinNoiseBuffer[i] / 10.0 + 1.0) / 2.0;
                    if (q < 0.0) {
                        h = o;
                    } else if (q > 1.0) {
                        h = p;
                    } else {
                        h = o + (p - o) * q;
                    }

                    h -= n;
                    if (m > sizeY - 4) {
                        double r = (m - (sizeY - 4)) / 3.0F;
                        h = h * (1.0 - r) + -10.0 * r;
                    }

                    if (m < g) {
                        double s = (g - m) / 4.0;
                        s = MathHelper.clamp(s, 0.0, 1.0);
                        h = h * (1.0 - s) + -10.0 * s;
                    }

                    heightMap[i] = h;
                    i++;
                }
            }
        }

        return heightMap;
    }

    @Override
    public boolean hasChunk(int chunkX, int chunkZ) {
        return true;
    }

    @Override
    public void populateChunk(ChunkSource source, int chunkX, int chunkZ) {
        FallingBlock.fallImmediately = true;
        BlockPos blockPos = new BlockPos(chunkX * 16, 0, chunkZ * 16);
        ChunkPos chunkPos = new ChunkPos(chunkX, chunkZ);
        this.fortress.place(this.world, this.random, chunkPos);

        for (int i = 0; i < 8; i++) {
            this.exposableLavaPocket
                .place(this.world, this.random, blockPos.add(this.random.nextInt(16) + 8, this.random.nextInt(120) + 4, this.random.nextInt(16) + 8));
        }

        for (int j = 0; j < this.random.nextInt(this.random.nextInt(10) + 1) + 1; j++) {
            this.firePatch.place(this.world, this.random, blockPos.add(this.random.nextInt(16) + 8, this.random.nextInt(120) + 4, this.random.nextInt(16) + 8));
        }

        for (int k = 0; k < this.random.nextInt(this.random.nextInt(10) + 1); k++) {
            this.upsideDownGlowstoneCluster
                .place(this.world, this.random, blockPos.add(this.random.nextInt(16) + 8, this.random.nextInt(120) + 4, this.random.nextInt(16) + 8));
        }

        for (int l = 0; l < 10; l++) {
            this.glowstoneCluster
                .place(this.world, this.random, blockPos.add(this.random.nextInt(16) + 8, this.random.nextInt(128), this.random.nextInt(16) + 8));
        }

        if (this.random.nextBoolean()) {
            this.brownMushroom.place(this.world, this.random, blockPos.add(this.random.nextInt(16) + 8, this.random.nextInt(128), this.random.nextInt(16) + 8));
        }

        if (this.random.nextBoolean()) {
            this.redMushroom.place(this.world, this.random, blockPos.add(this.random.nextInt(16) + 8, this.random.nextInt(128), this.random.nextInt(16) + 8));
        }

        for (int m = 0; m < 16; m++) {
            this.quartzOreVein.place(this.world, this.random, blockPos.add(this.random.nextInt(16), this.random.nextInt(108) + 10, this.random.nextInt(16)));
        }

        for (int n = 0; n < 16; n++) {
            this.enclosedLavaPocket
                .place(this.world, this.random, blockPos.add(this.random.nextInt(16), this.random.nextInt(108) + 10, this.random.nextInt(16)));
        }

        FallingBlock.fallImmediately = false;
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
        return "HellRandomLevelSource";
    }

    @Override
    public List<Biome.SpawnEntry> getSpawnEntries(MobCategory category, BlockPos pos) {
        if (category == MobCategory.MONSTER) {
            if (this.fortress.isInside(pos)) {
                return this.fortress.getMonsterSpawnEntries();
            }

            if (this.fortress.isInsideBounds(this.world, pos) && this.world.getBlockState(pos.down()).getBlock() == Blocks.NETHER_BRICKS) {
                return this.fortress.getMonsterSpawnEntries();
            }
        }

        Biome biome = this.world.getBiome(pos);
        return biome.getSpawnEntries(category);
    }

    @Override
    public BlockPos findNearestStructure(World world, String type, BlockPos pos) {
        return null;
    }

    @Override
    public int size() {
        return 0;
    }

    @Override
    public void placeStructures(WorldChunk chunk, int chunkX, int chunkZ) {
        this.fortress.place(this, this.world, chunkX, chunkZ, null);
    }

    @Override
    public WorldChunk getChunk(BlockPos pos) {
        return this.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }
}
