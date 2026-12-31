package net.minecraft.world.biome;

import java.util.Arrays;
import java.util.Random;
import net.minecraft.block.Blocks;
import net.minecraft.block.ColoredBlock;
import net.minecraft.block.DirtBlock;
import net.minecraft.block.SandBlock;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.item.DyeColor;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.chunk.ProtoChunk;
import net.minecraft.world.gen.feature.AbstractTreeFeature;
import net.minecraft.world.gen.noise.PerlinSimplexNoise;

public class MesaBiome extends Biome {
    private BlockState[] clayLayers;
    private long seed;
    private PerlinSimplexNoise clayPillarNoise;
    private PerlinSimplexNoise claySurfaceNoise;
    private PerlinSimplexNoise clayOffsetNoise;
    private boolean mutated;
    private boolean hasTrees;

    public MesaBiome(int id, boolean mutated, boolean hasTrees) {
        super(id);
        this.mutated = mutated;
        this.hasTrees = hasTrees;
        this.disableRain();
        this.setTemperatureAndDownfall(2.0F, 0.0F);
        this.passiveEntries.clear();
        this.surfaceBlock = Blocks.SAND.defaultState().set(SandBlock.VARIANT, SandBlock.Variant.RED_SAND);
        this.subsurfaceBlock = Blocks.STAINED_HARDENED_CLAY.defaultState();
        this.decorator.treeAttempts = -999;
        this.decorator.deadBushAttempts = 20;
        this.decorator.sugarcaneAttempts = 3;
        this.decorator.cactusAttempts = 5;
        this.decorator.flowerAttempts = 0;
        this.passiveEntries.clear();
        if (hasTrees) {
            this.decorator.treeAttempts = 5;
        }
    }

    @Override
    public AbstractTreeFeature pickTree(Random random) {
        return this.tree;
    }

    @Override
    public int getFoliageColor(BlockPos pos) {
        return 10387789;
    }

    @Override
    public int getGrassColor(BlockPos pos) {
        return 9470285;
    }

    @Override
    public void decorate(World world, Random random, BlockPos pos) {
        super.decorate(world, random, pos);
    }

    @Override
    public void prepareAndBuildSurfaces(World world, Random random, ProtoChunk blocks, int x, int z, double depth) {
        if (this.clayLayers == null || this.seed != world.getSeed()) {
            this.placeClayLayers(world.getSeed());
        }

        if (this.clayPillarNoise == null || this.claySurfaceNoise == null || this.seed != world.getSeed()) {
            Random random2 = new Random(this.seed);
            this.clayPillarNoise = new PerlinSimplexNoise(random2, 4);
            this.claySurfaceNoise = new PerlinSimplexNoise(random2, 1);
        }

        this.seed = world.getSeed();
        double d = 0.0;
        if (this.mutated) {
            int i = (x & -16) + (z & 15);
            int j = (z & -16) + (x & 15);
            double e = Math.min(Math.abs(depth), this.clayPillarNoise.getValue(i * 0.25, j * 0.25));
            if (e > 0.0) {
                double f = 0.001953125;
                double g = Math.abs(this.claySurfaceNoise.getValue(i * f, j * f));
                d = e * e * 2.5;
                double h = Math.ceil(g * 50.0) + 14.0;
                if (d > h) {
                    d = h;
                }

                d += 64.0;
            }
        }

        int k = x & 15;
        int l = z & 15;
        int m = world.getSeaLevel();
        BlockState blockState = Blocks.STAINED_HARDENED_CLAY.defaultState();
        BlockState blockState2 = this.subsurfaceBlock;
        int n = (int)(depth / 3.0 + 3.0 + random.nextDouble() * 0.25);
        boolean bl = Math.cos(depth / 3.0 * Math.PI) > 0.0;
        int o = -1;
        boolean bl2 = false;

        for (int p = 255; p >= 0; p--) {
            if (blocks.getBlockState(l, p, k).getBlock().getMaterial() == Material.AIR && p < (int)d) {
                blocks.setBlockState(l, p, k, Blocks.STONE.defaultState());
            }

            if (p <= random.nextInt(5)) {
                blocks.setBlockState(l, p, k, Blocks.BEDROCK.defaultState());
            } else {
                BlockState blockState3 = blocks.getBlockState(l, p, k);
                if (blockState3.getBlock().getMaterial() == Material.AIR) {
                    o = -1;
                } else if (blockState3.getBlock() == Blocks.STONE) {
                    if (o == -1) {
                        bl2 = false;
                        if (n <= 0) {
                            blockState = null;
                            blockState2 = Blocks.STONE.defaultState();
                        } else if (p >= m - 4 && p <= m + 1) {
                            blockState = Blocks.STAINED_HARDENED_CLAY.defaultState();
                            blockState2 = this.subsurfaceBlock;
                        }

                        if (p < m && (blockState == null || blockState.getBlock().getMaterial() == Material.AIR)) {
                            blockState = Blocks.WATER.defaultState();
                        }

                        o = n + Math.max(0, p - m);
                        if (p >= m - 1) {
                            if (!this.hasTrees || p <= 86 + n * 2) {
                                if (p > m + 3 + n) {
                                    BlockState blockState4;
                                    if (p < 64 || p > 127) {
                                        blockState4 = Blocks.STAINED_HARDENED_CLAY.defaultState().set(ColoredBlock.COLOR, DyeColor.ORANGE);
                                    } else if (bl) {
                                        blockState4 = Blocks.HARDENED_CLAY.defaultState();
                                    } else {
                                        blockState4 = this.getClayLayer(x, p, z);
                                    }

                                    blocks.setBlockState(l, p, k, blockState4);
                                } else {
                                    blocks.setBlockState(l, p, k, this.surfaceBlock);
                                    bl2 = true;
                                }
                            } else if (bl) {
                                blocks.setBlockState(l, p, k, Blocks.DIRT.defaultState().set(DirtBlock.VARIANT, DirtBlock.Variant.COARSE_DIRT));
                            } else {
                                blocks.setBlockState(l, p, k, Blocks.GRASS.defaultState());
                            }
                        } else {
                            blocks.setBlockState(l, p, k, blockState2);
                            if (blockState2.getBlock() == Blocks.STAINED_HARDENED_CLAY) {
                                blocks.setBlockState(l, p, k, blockState2.getBlock().defaultState().set(ColoredBlock.COLOR, DyeColor.ORANGE));
                            }
                        }
                    } else if (o > 0) {
                        o--;
                        if (bl2) {
                            blocks.setBlockState(l, p, k, Blocks.STAINED_HARDENED_CLAY.defaultState().set(ColoredBlock.COLOR, DyeColor.ORANGE));
                        } else {
                            BlockState blockState7 = this.getClayLayer(x, p, z);
                            blocks.setBlockState(l, p, k, blockState7);
                        }
                    }
                }
            }
        }
    }

    private void placeClayLayers(long seed) {
        this.clayLayers = new BlockState[64];
        Arrays.fill(this.clayLayers, Blocks.HARDENED_CLAY.defaultState());
        Random random = new Random(seed);
        this.clayOffsetNoise = new PerlinSimplexNoise(random, 1);

        for (int i = 0; i < 64; i++) {
            i += random.nextInt(5) + 1;
            if (i < 64) {
                this.clayLayers[i] = Blocks.STAINED_HARDENED_CLAY.defaultState().set(ColoredBlock.COLOR, DyeColor.ORANGE);
            }
        }

        int j = random.nextInt(4) + 2;

        for (int k = 0; k < j; k++) {
            int l = random.nextInt(3) + 1;
            int m = random.nextInt(64);

            for (int n = 0; m + n < 64 && n < l; n++) {
                this.clayLayers[m + n] = Blocks.STAINED_HARDENED_CLAY.defaultState().set(ColoredBlock.COLOR, DyeColor.YELLOW);
            }
        }

        int o = random.nextInt(4) + 2;

        for (int p = 0; p < o; p++) {
            int q = random.nextInt(3) + 2;
            int r = random.nextInt(64);

            for (int s = 0; r + s < 64 && s < q; s++) {
                this.clayLayers[r + s] = Blocks.STAINED_HARDENED_CLAY.defaultState().set(ColoredBlock.COLOR, DyeColor.BROWN);
            }
        }

        int t = random.nextInt(4) + 2;

        for (int u = 0; u < t; u++) {
            int v = random.nextInt(3) + 1;
            int w = random.nextInt(64);

            for (int x = 0; w + x < 64 && x < v; x++) {
                this.clayLayers[w + x] = Blocks.STAINED_HARDENED_CLAY.defaultState().set(ColoredBlock.COLOR, DyeColor.RED);
            }
        }

        int y = random.nextInt(3) + 3;
        int z = 0;

        for (int aa = 0; aa < y; aa++) {
            int ab = 1;
            z += random.nextInt(16) + 4;

            for (int ac = 0; z + ac < 64 && ac < ab; ac++) {
                this.clayLayers[z + ac] = Blocks.STAINED_HARDENED_CLAY.defaultState().set(ColoredBlock.COLOR, DyeColor.WHITE);
                if (z + ac > 1 && random.nextBoolean()) {
                    this.clayLayers[z + ac - 1] = Blocks.STAINED_HARDENED_CLAY.defaultState().set(ColoredBlock.COLOR, DyeColor.SILVER);
                }

                if (z + ac < 63 && random.nextBoolean()) {
                    this.clayLayers[z + ac + 1] = Blocks.STAINED_HARDENED_CLAY.defaultState().set(ColoredBlock.COLOR, DyeColor.SILVER);
                }
            }
        }
    }

    private BlockState getClayLayer(int x, int y, int z) {
        int i = (int)Math.round(this.clayOffsetNoise.getValue(x * 1.0 / 512.0, x * 1.0 / 512.0) * 2.0);
        return this.clayLayers[(y + i + 64) % 64];
    }

    @Override
    protected Biome mutate(int id) {
        boolean bl = this.id == Biome.MESA.id;
        MesaBiome mesaBiome = new MesaBiome(id, bl, this.hasTrees);
        if (!bl) {
            mesaBiome.setHeight(HILLS_HEIGHT);
            mesaBiome.setName(this.name + " M");
        } else {
            mesaBiome.setName(this.name + " (Bryce)");
        }

        mesaBiome.setColor(this.biomeColor, true);
        return mesaBiome;
    }
}
