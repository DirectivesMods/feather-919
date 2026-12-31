package net.minecraft.world.gen.noise;

import java.util.Random;

public class SimplexNoise {
    private static int[][] GRADIENTS = new int[][]{
        {1, 1, 0}, {-1, 1, 0}, {1, -1, 0}, {-1, -1, 0}, {1, 0, 1}, {-1, 0, 1}, {1, 0, -1}, {-1, 0, -1}, {0, 1, 1}, {0, -1, 1}, {0, 1, -1}, {0, -1, -1}
    };
    public static final double SQRT_THREE = Math.sqrt(3.0);
    private int[] permutations = new int[512];
    public double offsetX;
    public double offsetY;
    public double offsetZ;
    private static final double SKEW_FACTOR_2D = 0.5 * (SQRT_THREE - 1.0);
    private static final double UNSKEW_FACTOR_2D = (3.0 - SQRT_THREE) / 6.0;

    public SimplexNoise() {
        this(new Random());
    }

    public SimplexNoise(Random random) {
        this.offsetX = random.nextDouble() * 256.0;
        this.offsetY = random.nextDouble() * 256.0;
        this.offsetZ = random.nextDouble() * 256.0;
        int i = 0;

        while (i < 256) {
            this.permutations[i] = i++;
        }

        for (int j = 0; j < 256; j++) {
            int k = random.nextInt(256 - j) + j;
            int l = this.permutations[j];
            this.permutations[j] = this.permutations[k];
            this.permutations[k] = l;
            this.permutations[j + 256] = this.permutations[j];
        }
    }

    private static int fastFloor(double x) {
        return x > 0.0 ? (int)x : (int)x - 1;
    }

    private static double dot(int[] gradient, double x, double y) {
        return gradient[0] * x + gradient[1] * y;
    }

    public double getValue(double x, double y) {
        double d = 0.5 * (SQRT_THREE - 1.0);
        double e = (x + y) * d;
        int i = fastFloor(x + e);
        int j = fastFloor(y + e);
        double f = (3.0 - SQRT_THREE) / 6.0;
        double g = (i + j) * f;
        double h = i - g;
        double k = j - g;
        double l = x - h;
        double m = y - k;
        int n;
        int o;
        if (l > m) {
            n = 1;
            o = 0;
        } else {
            n = 0;
            o = 1;
        }

        double r = l - n + f;
        double s = m - o + f;
        double t = l - 1.0 + 2.0 * f;
        double u = m - 1.0 + 2.0 * f;
        int v = i & 0xFF;
        int w = j & 0xFF;
        int z = this.permutations[v + this.permutations[w]] % 12;
        int aa = this.permutations[v + n + this.permutations[w + o]] % 12;
        int ab = this.permutations[v + 1 + this.permutations[w + 1]] % 12;
        double ac = 0.5 - l * l - m * m;
        double ad;
        if (ac < 0.0) {
            ad = 0.0;
        } else {
            ac *= ac;
            ad = ac * ac * dot(GRADIENTS[z], l, m);
        }

        double af = 0.5 - r * r - s * s;
        double ag;
        if (af < 0.0) {
            ag = 0.0;
        } else {
            af *= af;
            ag = af * af * dot(GRADIENTS[aa], r, s);
        }

        double ai = 0.5 - t * t - u * u;
        double aj;
        if (ai < 0.0) {
            aj = 0.0;
        } else {
            ai *= ai;
            aj = ai * ai * dot(GRADIENTS[ab], t, u);
        }

        return 70.0 * (ad + ag + aj);
    }

    public void add(double[] values, double x, double y, int sizeX, int sizeY, double scaleX, double scaleY, double noiseScale) {
        int i = 0;

        for (int j = 0; j < sizeY; j++) {
            double d = (y + j) * scaleY + this.offsetY;

            for (int k = 0; k < sizeX; k++) {
                double e = (x + k) * scaleX + this.offsetX;
                double f = (e + d) * SKEW_FACTOR_2D;
                int l = fastFloor(e + f);
                int m = fastFloor(d + f);
                double g = (l + m) * UNSKEW_FACTOR_2D;
                double h = l - g;
                double n = m - g;
                double o = e - h;
                double p = d - n;
                int q;
                int r;
                if (o > p) {
                    q = 1;
                    r = 0;
                } else {
                    q = 0;
                    r = 1;
                }

                double u = o - q + UNSKEW_FACTOR_2D;
                double v = p - r + UNSKEW_FACTOR_2D;
                double w = o - 1.0 + 2.0 * UNSKEW_FACTOR_2D;
                double z = p - 1.0 + 2.0 * UNSKEW_FACTOR_2D;
                int aa = l & 0xFF;
                int ab = m & 0xFF;
                int ac = this.permutations[aa + this.permutations[ab]] % 12;
                int ad = this.permutations[aa + q + this.permutations[ab + r]] % 12;
                int ae = this.permutations[aa + 1 + this.permutations[ab + 1]] % 12;
                double af = 0.5 - o * o - p * p;
                double ag;
                if (af < 0.0) {
                    ag = 0.0;
                } else {
                    af *= af;
                    ag = af * af * dot(GRADIENTS[ac], o, p);
                }

                double ai = 0.5 - u * u - v * v;
                double aj;
                if (ai < 0.0) {
                    aj = 0.0;
                } else {
                    ai *= ai;
                    aj = ai * ai * dot(GRADIENTS[ad], u, v);
                }

                double al = 0.5 - w * w - z * z;
                double am;
                if (al < 0.0) {
                    am = 0.0;
                } else {
                    al *= al;
                    am = al * al * dot(GRADIENTS[ae], w, z);
                }

                values[i++] += 70.0 * (ag + aj + am) * noiseScale;
            }
        }
    }
}
