package net.minecraft.world.gen.chunk;

import java.util.List;
import java.util.Random;
import net.minecraft.block.Blocks;
import net.minecraft.block.FallingBlock;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.entity.living.mob.MobCategory;
import net.minecraft.util.ProgressListener;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.ChunkSource;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.gen.noise.PerlinNoise;

public class TheEndChunkGenerator implements ChunkSource {
    private Random random;
    private PerlinNoise minLimitPerlinNoise;
    private PerlinNoise maxLimitPerlinNoise;
    private PerlinNoise perlinNoise1;
    public PerlinNoise scaleNoise;
    public PerlinNoise depthNoise;
    private World world;
    private double[] heightMap;
    private Biome[] biomes;
    double[] perlinNoiseBuffer;
    double[] minLimitPerlinNoiseBuffer;
    double[] maxLimitPerlinNoiseBuffer;
    double[] scaleNoiseBuffer;
    double[] depthNoiseBuffer;

    public TheEndChunkGenerator(World world, long seed) {
        this.world = world;
        this.random = new Random(seed);
        this.minLimitPerlinNoise = new PerlinNoise(this.random, 16);
        this.maxLimitPerlinNoise = new PerlinNoise(this.random, 16);
        this.perlinNoise1 = new PerlinNoise(this.random, 8);
        this.scaleNoise = new PerlinNoise(this.random, 10);
        this.depthNoise = new PerlinNoise(this.random, 16);
    }

    public void buildTerrain(int chunkX, int chunkZ, ProtoChunk blocks) {
        int i = 2;
        int j = i + 1;
        int k = 33;
        int l = i + 1;
        this.heightMap = this.generateHeightMap(this.heightMap, chunkX * i, 0, chunkZ * i, j, k, l);

        for (int m = 0; m < i; m++) {
            for (int n = 0; n < i; n++) {
                for (int o = 0; o < 32; o++) {
                    double d = 0.25;
                    double e = this.heightMap[((m + 0) * l + n + 0) * k + o + 0];
                    double f = this.heightMap[((m + 0) * l + n + 1) * k + o + 0];
                    double g = this.heightMap[((m + 1) * l + n + 0) * k + o + 0];
                    double h = this.heightMap[((m + 1) * l + n + 1) * k + o + 0];
                    double p = (this.heightMap[((m + 0) * l + n + 0) * k + o + 1] - e) * d;
                    double q = (this.heightMap[((m + 0) * l + n + 1) * k + o + 1] - f) * d;
                    double r = (this.heightMap[((m + 1) * l + n + 0) * k + o + 1] - g) * d;
                    double s = (this.heightMap[((m + 1) * l + n + 1) * k + o + 1] - h) * d;

                    for (int t = 0; t < 4; t++) {
                        double u = 0.125;
                        double v = e;
                        double w = f;
                        double x = (g - e) * u;
                        double y = (h - f) * u;

                        for (int z = 0; z < 8; z++) {
                            double aa = 0.125;
                            double ab = v;
                            double ac = (w - v) * aa;

                            for (int ad = 0; ad < 8; ad++) {
                                BlockState blockState = null;
                                if (ab > 0.0) {
                                    blockState = Blocks.END_STONE.defaultState();
                                }

                                int ae = z + m * 8;
                                int af = t + o * 4;
                                int ag = ad + n * 8;
                                blocks.setBlockState(ae, af, ag, blockState);
                                ab += ac;
                            }

                            v += x;
                            w += y;
                        }

                        e += p;
                        f += q;
                        g += r;
                        h += s;
                    }
                }
            }
        }
    }

    public void buildSurfaces(ProtoChunk blocks) {
        for (int i = 0; i < 16; i++) {
            for (int j = 0; j < 16; j++) {
                int k = 1;
                int l = -1;
                BlockState blockState = Blocks.END_STONE.defaultState();
                BlockState blockState2 = Blocks.END_STONE.defaultState();

                for (int m = 127; m >= 0; m--) {
                    BlockState blockState3 = blocks.getBlockState(i, m, j);
                    if (blockState3.getBlock().getMaterial() == Material.AIR) {
                        l = -1;
                    } else if (blockState3.getBlock() == Blocks.STONE) {
                        if (l == -1) {
                            if (k <= 0) {
                                blockState = Blocks.AIR.defaultState();
                                blockState2 = Blocks.END_STONE.defaultState();
                            }

                            l = k;
                            if (m >= 0) {
                                blocks.setBlockState(i, m, j, blockState);
                            } else {
                                blocks.setBlockState(i, m, j, blockState2);
                            }
                        } else if (l > 0) {
                            l--;
                            blocks.setBlockState(i, m, j, blockState2);
                        }
                    }
                }
            }
        }
    }

    @Override
    public WorldChunk getChunk(int chunkX, int chunkZ) {
        this.random.setSeed(chunkX * 341873128712L + chunkZ * 132897987541L);
        ProtoChunk protoChunk = new ProtoChunk();
        this.biomes = this.world.getBiomeSource().getBiomes(this.biomes, chunkX * 16, chunkZ * 16, 16, 16);
        this.buildTerrain(chunkX, chunkZ, protoChunk);
        this.buildSurfaces(protoChunk);
        WorldChunk worldChunk = new WorldChunk(this.world, protoChunk, chunkX, chunkZ);
        byte[] bs = worldChunk.getBiomes();

        for (int i = 0; i < bs.length; i++) {
            bs[i] = (byte)this.biomes[i].id;
        }

        worldChunk.populateHeightMap();
        return worldChunk;
    }

    private double[] generateHeightMap(double[] heightMap, int x, int y, int z, int sizeX, int sizeY, int sizeZ) {
        if (heightMap == null) {
            heightMap = new double[sizeX * sizeY * sizeZ];
        }

        double d = 684.412;
        double e = 684.412;
        this.scaleNoiseBuffer = this.scaleNoise.getRegion(this.scaleNoiseBuffer, x, z, sizeX, sizeZ, 1.121, 1.121, 0.5);
        this.depthNoiseBuffer = this.depthNoise.getRegion(this.depthNoiseBuffer, x, z, sizeX, sizeZ, 200.0, 200.0, 0.5);
        d *= 2.0;
        this.perlinNoiseBuffer = this.perlinNoise1.getRegion(this.perlinNoiseBuffer, x, y, z, sizeX, sizeY, sizeZ, d / 80.0, e / 160.0, d / 80.0);
        this.minLimitPerlinNoiseBuffer = this.minLimitPerlinNoise.getRegion(this.minLimitPerlinNoiseBuffer, x, y, z, sizeX, sizeY, sizeZ, d, e, d);
        this.maxLimitPerlinNoiseBuffer = this.maxLimitPerlinNoise.getRegion(this.maxLimitPerlinNoiseBuffer, x, y, z, sizeX, sizeY, sizeZ, d, e, d);
        int i = 0;

        for (int j = 0; j < sizeX; j++) {
            for (int k = 0; k < sizeZ; k++) {
                float f = (j + x) / 1.0F;
                float g = (k + z) / 1.0F;
                float h = 100.0F - MathHelper.sqrt(f * f + g * g) * 8.0F;
                if (h > 80.0F) {
                    h = 80.0F;
                }

                if (h < -100.0F) {
                    h = -100.0F;
                }

                for (int l = 0; l < sizeY; l++) {
                    double m = 0.0;
                    double n = this.minLimitPerlinNoiseBuffer[i] / 512.0;
                    double o = this.maxLimitPerlinNoiseBuffer[i] / 512.0;
                    double p = (this.perlinNoiseBuffer[i] / 10.0 + 1.0) / 2.0;
                    if (p < 0.0) {
                        m = n;
                    } else if (p > 1.0) {
                        m = o;
                    } else {
                        m = n + (o - n) * p;
                    }

                    m -= 8.0;
                    m += h;
                    int q = 2;
                    if (l > sizeY / 2 - q) {
                        double r = (l - (sizeY / 2 - q)) / 64.0F;
                        r = MathHelper.clamp(r, 0.0, 1.0);
                        m = m * (1.0 - r) + -3000.0 * r;
                    }

                    int var34 = 8;
                    if (l < var34) {
                        double s = (var34 - l) / (var34 - 1.0F);
                        m = m * (1.0 - s) + -30.0 * s;
                    }

                    heightMap[i] = m;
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
        this.world.getBiome(blockPos.add(16, 0, 16)).decorate(this.world, this.world.random, blockPos);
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
        return "RandomLevelSource";
    }

    @Override
    public List<Biome.SpawnEntry> getSpawnEntries(MobCategory category, BlockPos pos) {
        return this.world.getBiome(pos).getSpawnEntries(category);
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
    }

    @Override
    public WorldChunk getChunk(BlockPos pos) {
        return this.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }
}
