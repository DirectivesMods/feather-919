package net.minecraft.world.biome.layer;

import net.minecraft.world.biome.IntCache;

public class AddEdgeLayer extends Layer {
    private final AddEdgeLayer.Mode mode;

    public AddEdgeLayer(long seed, Layer parent, AddEdgeLayer.Mode mode) {
        super(seed);
        this.parent = parent;
        this.mode = mode;
    }

    @Override
    public int[] getArea(int x, int z, int sizeX, int sizeZ) {
        switch (this.mode) {
            case COOL_WARM:
            default:
                return this.nextValuesCooldWarm(x, z, sizeX, sizeZ);
            case HEAT_ICE:
                return this.nextValuesHeatIce(x, z, sizeX, sizeZ);
            case SPECIAL:
                return this.nextValuesSpecial(x, z, sizeX, sizeZ);
        }
    }

    private int[] nextValuesCooldWarm(int x, int z, int width, int length) {
        int i = x - 1;
        int j = z - 1;
        int k = 1 + width + 1;
        int l = 1 + length + 1;
        int[] is = this.parent.getArea(i, j, k, l);
        int[] js = IntCache.push(width * length);

        for (int m = 0; m < length; m++) {
            for (int n = 0; n < width; n++) {
                this.setChunkSeed(n + x, m + z);
                int o = is[n + 1 + (m + 1) * k];
                if (o == 1) {
                    int p = is[n + 1 + (m + 1 - 1) * k];
                    int q = is[n + 1 + 1 + (m + 1) * k];
                    int r = is[n + 1 - 1 + (m + 1) * k];
                    int s = is[n + 1 + (m + 1 + 1) * k];
                    boolean bl = p == 3 || q == 3 || r == 3 || s == 3;
                    boolean bl2 = p == 4 || q == 4 || r == 4 || s == 4;
                    if (bl || bl2) {
                        o = 2;
                    }
                }

                js[n + m * width] = o;
            }
        }

        return js;
    }

    private int[] nextValuesHeatIce(int x, int z, int width, int length) {
        int i = x - 1;
        int j = z - 1;
        int k = 1 + width + 1;
        int l = 1 + length + 1;
        int[] is = this.parent.getArea(i, j, k, l);
        int[] js = IntCache.push(width * length);

        for (int m = 0; m < length; m++) {
            for (int n = 0; n < width; n++) {
                int o = is[n + 1 + (m + 1) * k];
                if (o == 4) {
                    int p = is[n + 1 + (m + 1 - 1) * k];
                    int q = is[n + 1 + 1 + (m + 1) * k];
                    int r = is[n + 1 - 1 + (m + 1) * k];
                    int s = is[n + 1 + (m + 1 + 1) * k];
                    boolean bl = p == 2 || q == 2 || r == 2 || s == 2;
                    boolean bl2 = p == 1 || q == 1 || r == 1 || s == 1;
                    if (bl2 || bl) {
                        o = 3;
                    }
                }

                js[n + m * width] = o;
            }
        }

        return js;
    }

    private int[] nextValuesSpecial(int x, int z, int width, int length) {
        int[] is = this.parent.getArea(x, z, width, length);
        int[] js = IntCache.push(width * length);

        for (int i = 0; i < length; i++) {
            for (int j = 0; j < width; j++) {
                this.setChunkSeed(j + x, i + z);
                int k = is[j + i * width];
                if (k != 0 && this.nextInt(13) == 0) {
                    k |= 1 + this.nextInt(15) << 8 & 3840;
                }

                js[j + i * width] = k;
            }
        }

        return js;
    }

    public enum Mode {
        COOL_WARM,
        HEAT_ICE,
        SPECIAL;
    }
}
