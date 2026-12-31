package net.minecraft.world.gen.carver;

import com.google.common.base.Objects;
import java.util.Random;
import net.minecraft.block.Blocks;
import net.minecraft.block.SandBlock;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.gen.Generator;
import net.minecraft.world.gen.chunk.ProtoChunk;

public class CaveWorldCarver extends Generator {
    protected void carveRoom(long seed, int chunkX, int chunkZ, ProtoChunk blocks, double x, double y, double z) {
        this.carveTunnel(seed, chunkX, chunkZ, blocks, x, y, z, 1.0F + this.random.nextFloat() * 6.0F, 0.0F, 0.0F, -1, -1, 0.5);
    }

    protected void carveTunnel(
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
        double d = chunkX * 16 + 8;
        double e = chunkZ * 16 + 8;
        float f = 0.0F;
        float g = 0.0F;
        Random random = new Random(seed);
        if (tunnelCount <= 0) {
            int i = this.range * 16 - 16;
            tunnelCount = i - random.nextInt(i / 4);
        }

        boolean bl = false;
        if (tunnel == -1) {
            tunnel = tunnelCount / 2;
            bl = true;
        }

        int j = random.nextInt(tunnelCount / 2) + tunnelCount / 4;
        boolean bl2 = random.nextInt(6) == 0;

        while (tunnel < tunnelCount) {
            double h = 1.5 + MathHelper.sin(tunnel * (float) Math.PI / tunnelCount) * baseWidth * 1.0F;
            double k = h * widthHeightRatio;
            float l = MathHelper.cos(pitch);
            float m = MathHelper.sin(pitch);
            x += MathHelper.cos(yaw) * l;
            y += m;
            z += MathHelper.sin(yaw) * l;
            if (bl2) {
                pitch *= 0.92F;
            } else {
                pitch *= 0.7F;
            }

            pitch += g * 0.1F;
            yaw += f * 0.1F;
            g *= 0.9F;
            f *= 0.75F;
            g += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 2.0F;
            f += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 4.0F;
            if (!bl && tunnel == j && baseWidth > 1.0F && tunnelCount > 0) {
                this.carveTunnel(
                    random.nextLong(),
                    chunkX,
                    chunkZ,
                    blocks,
                    x,
                    y,
                    z,
                    random.nextFloat() * 0.5F + 0.5F,
                    yaw - (float) (Math.PI / 2),
                    pitch / 3.0F,
                    tunnel,
                    tunnelCount,
                    1.0
                );
                this.carveTunnel(
                    random.nextLong(),
                    chunkX,
                    chunkZ,
                    blocks,
                    x,
                    y,
                    z,
                    random.nextFloat() * 0.5F + 0.5F,
                    yaw + (float) (Math.PI / 2),
                    pitch / 3.0F,
                    tunnel,
                    tunnelCount,
                    1.0
                );
                return;
            }

            if (bl || random.nextInt(4) != 0) {
                double n = x - d;
                double o = z - e;
                double p = tunnelCount - tunnel;
                double q = baseWidth + 2.0F + 16.0F;
                if (n * n + o * o - p * p > q * q) {
                    return;
                }

                if (!(x < d - 16.0 - h * 2.0) && !(z < e - 16.0 - h * 2.0) && !(x > d + 16.0 + h * 2.0) && !(z > e + 16.0 + h * 2.0)) {
                    int r = MathHelper.floor(x - h) - chunkX * 16 - 1;
                    int s = MathHelper.floor(x + h) - chunkX * 16 + 1;
                    int t = MathHelper.floor(y - k) - 1;
                    int u = MathHelper.floor(y + k) + 1;
                    int v = MathHelper.floor(z - h) - chunkZ * 16 - 1;
                    int w = MathHelper.floor(z + h) - chunkZ * 16 + 1;
                    if (r < 0) {
                        r = 0;
                    }

                    if (s > 16) {
                        s = 16;
                    }

                    if (t < 1) {
                        t = 1;
                    }

                    if (u > 248) {
                        u = 248;
                    }

                    if (v < 0) {
                        v = 0;
                    }

                    if (w > 16) {
                        w = 16;
                    }

                    boolean bl3 = false;

                    for (int aa = r; !bl3 && aa < s; aa++) {
                        for (int ab = v; !bl3 && ab < w; ab++) {
                            for (int ac = u + 1; !bl3 && ac >= t - 1; ac--) {
                                if (ac >= 0 && ac < 256) {
                                    BlockState blockState = blocks.getBlockState(aa, ac, ab);
                                    if (blockState.getBlock() == Blocks.FLOWING_WATER || blockState.getBlock() == Blocks.WATER) {
                                        bl3 = true;
                                    }

                                    if (ac != t - 1 && aa != r && aa != s - 1 && ab != v && ab != w - 1) {
                                        ac = t;
                                    }
                                }
                            }
                        }
                    }

                    if (!bl3) {
                        BlockPos.Mutable mutable = new BlockPos.Mutable();

                        for (int ad = r; ad < s; ad++) {
                            double ae = (ad + chunkX * 16 + 0.5 - x) / h;

                            for (int af = v; af < w; af++) {
                                double ag = (af + chunkZ * 16 + 0.5 - z) / h;
                                boolean bl4 = false;
                                if (ae * ae + ag * ag < 1.0) {
                                    for (int ah = u; ah > t; ah--) {
                                        double ai = (ah - 1 + 0.5 - y) / k;
                                        if (ai > -0.7 && ae * ae + ai * ai + ag * ag < 1.0) {
                                            BlockState blockState2 = blocks.getBlockState(ad, ah, af);
                                            BlockState blockState3 = Objects.firstNonNull(blocks.getBlockState(ad, ah + 1, af), Blocks.AIR.defaultState());
                                            if (blockState2.getBlock() == Blocks.GRASS || blockState2.getBlock() == Blocks.MYCELIUM) {
                                                bl4 = true;
                                            }

                                            if (this.canReplace(blockState2, blockState3)) {
                                                if (ah - 1 < 10) {
                                                    blocks.setBlockState(ad, ah, af, Blocks.LAVA.defaultState());
                                                } else {
                                                    blocks.setBlockState(ad, ah, af, Blocks.AIR.defaultState());
                                                    if (blockState3.getBlock() == Blocks.SAND) {
                                                        blocks.setBlockState(
                                                            ad,
                                                            ah + 1,
                                                            af,
                                                            blockState3.get(SandBlock.VARIANT) == SandBlock.Variant.RED_SAND
                                                                ? Blocks.RED_SANDSTONE.defaultState()
                                                                : Blocks.SANDSTONE.defaultState()
                                                        );
                                                    }

                                                    if (bl4 && blocks.getBlockState(ad, ah - 1, af).getBlock() == Blocks.DIRT) {
                                                        mutable.set(ad + chunkX * 16, 0, af + chunkZ * 16);
                                                        blocks.setBlockState(
                                                            ad, ah - 1, af, this.world.getBiome(mutable).surfaceBlock.getBlock().defaultState()
                                                        );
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

            tunnel++;
        }
    }

    protected boolean canReplace(BlockState state, BlockState with) {
        if (state.getBlock() == Blocks.STONE) {
            return true;
        } else if (state.getBlock() == Blocks.DIRT) {
            return true;
        } else if (state.getBlock() == Blocks.GRASS) {
            return true;
        } else if (state.getBlock() == Blocks.HARDENED_CLAY) {
            return true;
        } else if (state.getBlock() == Blocks.STAINED_HARDENED_CLAY) {
            return true;
        } else if (state.getBlock() == Blocks.SANDSTONE) {
            return true;
        } else if (state.getBlock() == Blocks.RED_SANDSTONE) {
            return true;
        } else if (state.getBlock() == Blocks.MYCELIUM) {
            return true;
        } else {
            return state.getBlock() == Blocks.SNOW_LAYER
                ? true
                : (state.getBlock() == Blocks.SAND || state.getBlock() == Blocks.GRAVEL) && with.getBlock().getMaterial() != Material.WATER;
        }
    }

    @Override
    protected void place(World world, int startChunkX, int startChunkZ, int chunkX, int chunkZ, ProtoChunk blocks) {
        int i = this.random.nextInt(this.random.nextInt(this.random.nextInt(15) + 1) + 1);
        if (this.random.nextInt(7) != 0) {
            i = 0;
        }

        for (int j = 0; j < i; j++) {
            double d = startChunkX * 16 + this.random.nextInt(16);
            double e = this.random.nextInt(this.random.nextInt(120) + 8);
            double f = startChunkZ * 16 + this.random.nextInt(16);
            int k = 1;
            if (this.random.nextInt(4) == 0) {
                this.carveRoom(this.random.nextLong(), chunkX, chunkZ, blocks, d, e, f);
                k += this.random.nextInt(4);
            }

            for (int l = 0; l < k; l++) {
                float g = this.random.nextFloat() * (float) Math.PI * 2.0F;
                float h = (this.random.nextFloat() - 0.5F) * 2.0F / 8.0F;
                float m = this.random.nextFloat() * 2.0F + this.random.nextFloat();
                if (this.random.nextInt(10) == 0) {
                    m *= this.random.nextFloat() * this.random.nextFloat() * 3.0F + 1.0F;
                }

                this.carveTunnel(this.random.nextLong(), chunkX, chunkZ, blocks, d, e, f, m, g, h, 0, 0, 1.0);
            }
        }
    }
}
