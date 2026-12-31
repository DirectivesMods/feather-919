package net.minecraft.world.gen.carver;

import java.util.Random;
import net.minecraft.block.Blocks;
import net.minecraft.block.state.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.gen.Generator;
import net.minecraft.world.gen.chunk.ProtoChunk;

public class RavineWorldCarver extends Generator {
    private float[] buffer = new float[1024];

    protected void carveRavine(
        long seed,
        int chunkX,
        int chunkZ,
        ProtoChunk blocks,
        double x,
        double y,
        double z,
        float baseWidth,
        float yaw,
        float pitch,
        int tunnel,
        int tunnelCount,
        double widthHeightRatio
    ) {
        Random random = new Random(seed);
        double d = chunkX * 16 + 8;
        double e = chunkZ * 16 + 8;
        float f = 0.0F;
        float g = 0.0F;
        if (tunnelCount <= 0) {
            int i = this.range * 16 - 16;
            tunnelCount = i - random.nextInt(i / 4);
        }

        boolean bl = false;
        if (tunnel == -1) {
            tunnel = tunnelCount / 2;
            bl = true;
        }

        float h = 1.0F;

        for (int j = 0; j < 256; j++) {
            if (j == 0 || random.nextInt(3) == 0) {
                h = 1.0F + random.nextFloat() * random.nextFloat() * 1.0F;
            }

            this.buffer[j] = h * h;
        }

        for (; tunnel < tunnelCount; tunnel++) {
            double k = 1.5 + MathHelper.sin(tunnel * (float) Math.PI / tunnelCount) * baseWidth * 1.0F;
            double l = k * widthHeightRatio;
            k *= random.nextFloat() * 0.25 + 0.75;
            l *= random.nextFloat() * 0.25 + 0.75;
            float m = MathHelper.cos(pitch);
            float n = MathHelper.sin(pitch);
            x += MathHelper.cos(yaw) * m;
            y += n;
            z += MathHelper.sin(yaw) * m;
            pitch *= 0.7F;
            pitch += g * 0.05F;
            yaw += f * 0.05F;
            g *= 0.8F;
            f *= 0.5F;
            g += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 2.0F;
            f += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 4.0F;
            if (bl || random.nextInt(4) != 0) {
                double o = x - d;
                double p = z - e;
                double q = tunnelCount - tunnel;
                double r = baseWidth + 2.0F + 16.0F;
                if (o * o + p * p - q * q > r * r) {
                    return;
                }

                if (!(x < d - 16.0 - k * 2.0) && !(z < e - 16.0 - k * 2.0) && !(x > d + 16.0 + k * 2.0) && !(z > e + 16.0 + k * 2.0)) {
                    int s = MathHelper.floor(x - k) - chunkX * 16 - 1;
                    int t = MathHelper.floor(x + k) - chunkX * 16 + 1;
                    int u = MathHelper.floor(y - l) - 1;
                    int v = MathHelper.floor(y + l) + 1;
                    int w = MathHelper.floor(z - k) - chunkZ * 16 - 1;
                    int aa = MathHelper.floor(z + k) - chunkZ * 16 + 1;
                    if (s < 0) {
                        s = 0;
                    }

                    if (t > 16) {
                        t = 16;
                    }

                    if (u < 1) {
                        u = 1;
                    }

                    if (v > 248) {
                        v = 248;
                    }

                    if (w < 0) {
                        w = 0;
                    }

                    if (aa > 16) {
                        aa = 16;
                    }

                    boolean bl2 = false;

                    for (int ab = s; !bl2 && ab < t; ab++) {
                        for (int ac = w; !bl2 && ac < aa; ac++) {
                            for (int ad = v + 1; !bl2 && ad >= u - 1; ad--) {
                                if (ad >= 0 && ad < 256) {
                                    BlockState blockState = blocks.getBlockState(ab, ad, ac);
                                    if (blockState.getBlock() == Blocks.FLOWING_WATER || blockState.getBlock() == Blocks.WATER) {
                                        bl2 = true;
                                    }

                                    if (ad != u - 1 && ab != s && ab != t - 1 && ac != w && ac != aa - 1) {
                                        ad = u;
                                    }
                                }
                            }
                        }
                    }

                    if (!bl2) {
                        BlockPos.Mutable mutable = new BlockPos.Mutable();

                        for (int ae = s; ae < t; ae++) {
                            double af = (ae + chunkX * 16 + 0.5 - x) / k;

                            for (int ag = w; ag < aa; ag++) {
                                double ah = (ag + chunkZ * 16 + 0.5 - z) / k;
                                boolean bl3 = false;
                                if (af * af + ah * ah < 1.0) {
                                    for (int ai = v; ai > u; ai--) {
                                        double aj = (ai - 1 + 0.5 - y) / l;
                                        if ((af * af + ah * ah) * this.buffer[ai - 1] + aj * aj / 6.0 < 1.0) {
                                            BlockState blockState2 = blocks.getBlockState(ae, ai, ag);
                                            if (blockState2.getBlock() == Blocks.GRASS) {
                                                bl3 = true;
                                            }

                                            if (blockState2.getBlock() == Blocks.STONE
                                                || blockState2.getBlock() == Blocks.DIRT
                                                || blockState2.getBlock() == Blocks.GRASS) {
                                                if (ai - 1 < 10) {
                                                    blocks.setBlockState(ae, ai, ag, Blocks.FLOWING_LAVA.defaultState());
                                                } else {
                                                    blocks.setBlockState(ae, ai, ag, Blocks.AIR.defaultState());
                                                    if (bl3 && blocks.getBlockState(ae, ai - 1, ag).getBlock() == Blocks.DIRT) {
                                                        mutable.set(ae + chunkX * 16, 0, ag + chunkZ * 16);
                                                        blocks.setBlockState(ae, ai - 1, ag, this.world.getBiome(mutable).surfaceBlock);
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (bl) {
                            break;
                        }
                    }
                }
            }
        }
    }

    @Override
    protected void place(World world, int startChunkX, int startChunkZ, int chunkX, int chunkZ, ProtoChunk blocks) {
        if (this.random.nextInt(50) == 0) {
            double d = startChunkX * 16 + this.random.nextInt(16);
            double e = this.random.nextInt(this.random.nextInt(40) + 8) + 20;
            double f = startChunkZ * 16 + this.random.nextInt(16);
            int i = 1;

            for (int j = 0; j < i; j++) {
                float g = this.random.nextFloat() * (float) Math.PI * 2.0F;
                float h = (this.random.nextFloat() - 0.5F) * 2.0F / 8.0F;
                float k = (this.random.nextFloat() * 2.0F + this.random.nextFloat()) * 2.0F;
                this.carveRavine(this.random.nextLong(), chunkX, chunkZ, blocks, d, e, f, k, g, h, 0, 0, 3.0);
            }
        }
    }
}
