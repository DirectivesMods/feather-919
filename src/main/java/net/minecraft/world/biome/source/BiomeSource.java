package net.minecraft.world.biome.source;

import com.google.common.collect.Lists;
import java.util.List;
import java.util.Random;
import net.minecraft.util.crash.CrashException;
import net.minecraft.util.crash.CrashReport;
import net.minecraft.util.crash.CrashReportCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeCache;
import net.minecraft.world.biome.IntCache;
import net.minecraft.world.biome.layer.Layer;
import net.minecraft.world.gen.WorldGeneratorType;

public class BiomeSource {
    private Layer noiseBiomes;
    private Layer biomes;
    private BiomeCache cache = new BiomeCache(this);
    private List<Biome> biomesForSpawnPoint;
    private String generatorOptions = "";

    protected BiomeSource() {
        this.biomesForSpawnPoint = Lists.newArrayList();
        this.biomesForSpawnPoint.add(Biome.FOREST);
        this.biomesForSpawnPoint.add(Biome.PLAINS);
        this.biomesForSpawnPoint.add(Biome.TAIGA);
        this.biomesForSpawnPoint.add(Biome.TAIGA_HILLS);
        this.biomesForSpawnPoint.add(Biome.FOREST_HILLS);
        this.biomesForSpawnPoint.add(Biome.JUNGLE);
        this.biomesForSpawnPoint.add(Biome.JUNGLE_HILLS);
    }

    public BiomeSource(long seed, WorldGeneratorType generatorType, String generatorOptions) {
        this();
        this.generatorOptions = generatorOptions;
        Layer[] layers = Layer.init(seed, generatorType, generatorOptions);
        this.noiseBiomes = layers[0];
        this.biomes = layers[1];
    }

    public BiomeSource(World world) {
        this(world.getSeed(), world.getData().getGeneratorType(), world.getData().getGeneratorOptions());
    }

    public List<Biome> getBiomesForSpawnPoint() {
        return this.biomesForSpawnPoint;
    }

    public Biome getBiome(BlockPos pos) {
        return this.getBiome(pos, null);
    }

    public Biome getBiome(BlockPos pos, Biome defaultValue) {
        return this.cache.getBiome(pos.getX(), pos.getZ(), defaultValue);
    }

    public float[] getDownfalls(float[] downfalls, int x, int z, int sizeX, int sizeZ) {
        IntCache.pop();
        if (downfalls == null || downfalls.length < sizeX * sizeZ) {
            downfalls = new float[sizeX * sizeZ];
        }

        int[] is = this.biomes.getArea(x, z, sizeX, sizeZ);

        for (int i = 0; i < sizeX * sizeZ; i++) {
            try {
                float f = Biome.byId(is[i], Biome.DEFAULT).getScaledDownfall() / 65536.0F;
                if (f > 1.0F) {
                    f = 1.0F;
                }

                downfalls[i] = f;
            } catch (Throwable throwable) {
                CrashReport crashReport = CrashReport.of(throwable, "Invalid Biome id");
                CrashReportCategory crashReportCategory = crashReport.addCategory("DownfallBlock");
                crashReportCategory.add("biome id", i);
                crashReportCategory.add("downfalls[] size", downfalls.length);
                crashReportCategory.add("x", x);
                crashReportCategory.add("z", z);
                crashReportCategory.add("w", sizeX);
                crashReportCategory.add("h", sizeZ);
                throw new CrashException(crashReport);
            }
        }

        return downfalls;
    }

    public float adjustTemperatureForHeight(float temperature, int height) {
        return temperature;
    }

    public Biome[] getNoiseBiomes(Biome[] noiseBiomes, int x, int z, int sizeX, int sizeZ) {
        IntCache.pop();
        if (noiseBiomes == null || noiseBiomes.length < sizeX * sizeZ) {
            noiseBiomes = new Biome[sizeX * sizeZ];
        }

        int[] is = this.noiseBiomes.getArea(x, z, sizeX, sizeZ);

        try {
            for (int i = 0; i < sizeX * sizeZ; i++) {
                noiseBiomes[i] = Biome.byId(is[i], Biome.DEFAULT);
            }

            return noiseBiomes;
        } catch (Throwable throwable) {
            CrashReport crashReport = CrashReport.of(throwable, "Invalid Biome id");
            CrashReportCategory crashReportCategory = crashReport.addCategory("RawBiomeBlock");
            crashReportCategory.add("biomes[] size", noiseBiomes.length);
            crashReportCategory.add("x", x);
            crashReportCategory.add("z", z);
            crashReportCategory.add("w", sizeX);
            crashReportCategory.add("h", sizeZ);
            throw new CrashException(crashReport);
        }
    }

    public Biome[] getBiomes(Biome[] biomes, int x, int z, int sizeX, int sizeZ) {
        return this.getBiomes(biomes, x, z, sizeX, sizeZ, true);
    }

    public Biome[] getBiomes(Biome[] biomes, int x, int z, int sizeX, int sizeZ, boolean useCache) {
        IntCache.pop();
        if (biomes == null || biomes.length < sizeX * sizeZ) {
            biomes = new Biome[sizeX * sizeZ];
        }

        if (useCache && sizeX == 16 && sizeZ == 16 && (x & 15) == 0 && (z & 15) == 0) {
            Biome[] biomes2 = this.cache.getBiomes(x, z);
            System.arraycopy(biomes2, 0, biomes, 0, sizeX * sizeZ);
            return biomes;
        }

        int[] is = this.biomes.getArea(x, z, sizeX, sizeZ);

        for (int i = 0; i < sizeX * sizeZ; i++) {
            biomes[i] = Biome.byId(is[i], Biome.DEFAULT);
        }

        return biomes;
    }

    public boolean isBiomeWithin(int x, int z, int range, List<Biome> biomes) {
        IntCache.pop();
        int i = x - range >> 2;
        int j = z - range >> 2;
        int k = x + range >> 2;
        int l = z + range >> 2;
        int m = k - i + 1;
        int n = l - j + 1;
        int[] is = this.noiseBiomes.getArea(i, j, m, n);

        try {
            for (int o = 0; o < m * n; o++) {
                Biome biome = Biome.byId(is[o]);
                if (!biomes.contains(biome)) {
                    return false;
                }
            }

            return true;
        } catch (Throwable throwable) {
            CrashReport crashReport = CrashReport.of(throwable, "Invalid Biome id");
            CrashReportCategory crashReportCategory = crashReport.addCategory("Layer");
            crashReportCategory.add("Layer", this.noiseBiomes.toString());
            crashReportCategory.add("x", x);
            crashReportCategory.add("z", z);
            crashReportCategory.add("radius", range);
            crashReportCategory.add("allowed", biomes);
            throw new CrashException(crashReport);
        }
    }

    public BlockPos findBiome(int x, int z, int range, List<Biome> biomes, Random random) {
        IntCache.pop();
        int i = x - range >> 2;
        int j = z - range >> 2;
        int k = x + range >> 2;
        int l = z + range >> 2;
        int m = k - i + 1;
        int n = l - j + 1;
        int[] is = this.noiseBiomes.getArea(i, j, m, n);
        BlockPos blockPos = null;
        int o = 0;

        for (int p = 0; p < m * n; p++) {
            int q = i + p % m << 2;
            int r = j + p / m << 2;
            Biome biome = Biome.byId(is[p]);
            if (biomes.contains(biome) && (blockPos == null || random.nextInt(o + 1) == 0)) {
                blockPos = new BlockPos(q, 0, r);
                o++;
            }
        }

        return blockPos;
    }

    public void tick() {
        this.cache.tick();
    }
}
