package net.minecraft.world.gen.noise;

import java.util.Random;

public class ImprovedNoise extends Noise {
    private int[] permutations = new int[512];
    public double offsetX;
    public double offsetY;
    public double offsetZ;
    private static final double[] SEED_POOL_0 = new double[]{1.0, -1.0, 1.0, -1.0, 1.0, -1.0, 1.0, -1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, -1.0, 0.0};
    private static final double[] SEED_POOL_1 = new double[]{1.0, 1.0, -1.0, -1.0, 0.0, 0.0, 0.0, 0.0, 1.0, -1.0, 1.0, -1.0, 1.0, -1.0, 1.0, -1.0};
    private static final double[] SEED_POOL_2 = new double[]{0.0, 0.0, 0.0, 0.0, 1.0, 1.0, -1.0, -1.0, 1.0, 1.0, -1.0, -1.0, 0.0, 1.0, 0.0, -1.0};
    private static final double[] SEED_POOL_3 = new double[]{1.0, -1.0, 1.0, -1.0, 1.0, -1.0, 1.0, -1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, -1.0, 0.0};
    private static final double[] SEED_POOL_4 = new double[]{0.0, 0.0, 0.0, 0.0, 1.0, 1.0, -1.0, -1.0, 1.0, 1.0, -1.0, -1.0, 0.0, 1.0, 0.0, -1.0};

    public ImprovedNoise() {
        this(new Random());
    }

    public ImprovedNoise(Random random) {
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

    public final double lerp(double delta, double min, double max) {
        return min + delta * (max - min);
    }

    public final double gradientDot(int hash, double x, double z) {
        int i = hash & 15;
        return SEED_POOL_3[i] * x + SEED_POOL_4[i] * z;
    }

    public final double gradientDot(int hash, double x, double y, double z) {
        int i = hash & 15;
        return SEED_POOL_0[i] * x + SEED_POOL_1[i] * y + SEED_POOL_2[i] * z;
    }

    public void add(
        double[] values, double x, double y, double z, int sizeX, int sizeY, int sizeZ, double scaleX, double scaleY, double scaleZ, double noiseScale
    ) {
        if (sizeY == 1) {
            int i = 0;
            int j = 0;
            int k = 0;
            int l = 0;
            double d = 0.0;
            double e = 0.0;
            int m = 0;
            double f = 1.0 / noiseScale;

            for (int n = 0; n < sizeX; n++) {
                double g = x + n * scaleX + this.offsetX;
                int o = (int)g;
                if (g < o) {
                    o--;
                }

                int p = o & 0xFF;
                g -= o;
                double h = g * g * g * (g * (g * 6.0 - 15.0) + 10.0);

                for (int q = 0; q < sizeZ; q++) {
                    double r = z + q * scaleZ + this.offsetZ;
                    int s = (int)r;
                    if (r < s) {
                        s--;
                    }

                    int t = s & 0xFF;
                    r -= s;
                    double u = r * r * r * (r * (r * 6.0 - 15.0) + 10.0);
                    i = this.permutations[p] + 0;
                    j = this.permutations[i] + t;
                    k = this.permutations[p + 1] + 0;
                    l = this.permutations[k] + t;
                    d = this.lerp(h, this.gradientDot(this.permutations[j], g, r), this.gradientDot(this.permutations[l], g - 1.0, 0.0, r));
                    e = this.lerp(
                        h, this.gradientDot(this.permutations[j + 1], g, 0.0, r - 1.0), this.gradientDot(this.permutations[l + 1], g - 1.0, 0.0, r - 1.0)
                    );
                    double v = this.lerp(u, d, e);
                    values[m++] += v * f;
                }
            }
        } else {
            int w = 0;
            double aa = 1.0 / noiseScale;
            int ab = -1;
            int ac = 0;
            int ad = 0;
            int ae = 0;
            int af = 0;
            int ag = 0;
            int ah = 0;
            double ai = 0.0;
            double aj = 0.0;
            double ak = 0.0;
            double al = 0.0;

            for (int am = 0; am < sizeX; am++) {
                double an = x + am * scaleX + this.offsetX;
                int ao = (int)an;
                if (an < ao) {
                    ao--;
                }

                int ap = ao & 0xFF;
                an -= ao;
                double aq = an * an * an * (an * (an * 6.0 - 15.0) + 10.0);

                for (int ar = 0; ar < sizeZ; ar++) {
                    double as = z + ar * scaleZ + this.offsetZ;
                    int at = (int)as;
                    if (as < at) {
                        at--;
                    }

                    int au = at & 0xFF;
                    as -= at;
                    double av = as * as * as * (as * (as * 6.0 - 15.0) + 10.0);

                    for (int aw = 0; aw < sizeY; aw++) {
                        double ax = y + aw * scaleY + this.offsetY;
                        int ay = (int)ax;
                        if (ax < ay) {
                            ay--;
                        }

                        int az = ay & 0xFF;
                        ax -= ay;
                        double ba = ax * ax * ax * (ax * (ax * 6.0 - 15.0) + 10.0);
                        if (aw == 0 || az != ab) {
                            ab = az;
                            ac = this.permutations[ap] + az;
                            ad = this.permutations[ac] + au;
                            ae = this.permutations[ac + 1] + au;
                            af = this.permutations[ap + 1] + az;
                            ag = this.permutations[af] + au;
                            ah = this.permutations[af + 1] + au;
                            ai = this.lerp(aq, this.gradientDot(this.permutations[ad], an, ax, as), this.gradientDot(this.permutations[ag], an - 1.0, ax, as));
                            aj = this.lerp(
                                aq, this.gradientDot(this.permutations[ae], an, ax - 1.0, as), this.gradientDot(this.permutations[ah], an - 1.0, ax - 1.0, as)
                            );
                            ak = this.lerp(
                                aq,
                                this.gradientDot(this.permutations[ad + 1], an, ax, as - 1.0),
                                this.gradientDot(this.permutations[ag + 1], an - 1.0, ax, as - 1.0)
                            );
                            al = this.lerp(
                                aq,
                                this.gradientDot(this.permutations[ae + 1], an, ax - 1.0, as - 1.0),
                                this.gradientDot(this.permutations[ah + 1], an - 1.0, ax - 1.0, as - 1.0)
                            );
                        }

                        double bb = this.lerp(ba, ai, aj);
                        double bc = this.lerp(ba, ak, al);
                        double bd = this.lerp(av, bb, bc);
                        values[w++] += bd * aa;
                    }
                }
            }
        }
    }
}
