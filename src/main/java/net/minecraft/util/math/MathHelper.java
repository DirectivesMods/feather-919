package net.minecraft.util.math;

import java.util.Random;
import java.util.UUID;

public class MathHelper {
    public static final float SQRT_TWO = sqrt(2.0F);
    private static final float[] SINE_TABLE = new float[65536];
    private static final int[] MULTIPLY_DE_BRUIJN_BIT_POSITION;
    private static final double MAGIC_ATAN2_CONSTANT;
    private static final double[] ASIN_TABLE;
    private static final double[] Y_TO_X_TABLE;

    public static float sin(float x) {
        return SINE_TABLE[(int)(x * 10430.378F) & 65535];
    }

    public static float cos(float x) {
        return SINE_TABLE[(int)(x * 10430.378F + 16384.0F) & 65535];
    }

    public static float sqrt(float x) {
        return (float)Math.sqrt(x);
    }

    public static float sqrt(double x) {
        return (float)Math.sqrt(x);
    }

    public static int floor(float x) {
        int i = (int)x;
        return x < i ? i - 1 : i;
    }

    public static int fastFloor(double x) {
        return (int)(x + 1024.0) - 1024;
    }

    public static int floor(double x) {
        int i = (int)x;
        return x < i ? i - 1 : i;
    }

    public static long lfloor(double x) {
        long l = (long)x;
        return x < l ? l - 1L : l;
    }

    public static int abs(double x) {
        return (int)(x >= 0.0 ? x : -x + 1.0);
    }

    public static float abs(float x) {
        return x >= 0.0F ? x : -x;
    }

    public static int abs(int x) {
        return x >= 0 ? x : -x;
    }

    public static int ceil(float x) {
        int i = (int)x;
        return x > i ? i + 1 : i;
    }

    public static int ceil(double x) {
        int i = (int)x;
        return x > i ? i + 1 : i;
    }

    public static int clamp(int x, int min, int max) {
        if (x < min) {
            return min;
        } else {
            return x > max ? max : x;
        }
    }

    public static float clamp(float x, float min, float max) {
        if (x < min) {
            return min;
        } else {
            return x > max ? max : x;
        }
    }

    public static double clamp(double x, double min, double max) {
        if (x < min) {
            return min;
        } else {
            return x > max ? max : x;
        }
    }

    public static double clampedLerp(double min, double max, double delta) {
        if (delta < 0.0) {
            return min;
        } else {
            return delta > 1.0 ? max : min + (max - min) * delta;
        }
    }

    public static double absMax(double a, double b) {
        if (a < 0.0) {
            a = -a;
        }

        if (b < 0.0) {
            b = -b;
        }

        return a > b ? a : b;
    }

    public static int floorDiv(int a, int b) {
        return a < 0 ? -((-a - 1) / b) - 1 : a / b;
    }

    public static int nextInt(Random random, int min, int max) {
        return min >= max ? min : random.nextInt(max - min + 1) + min;
    }

    public static float nextFloat(Random random, float min, float max) {
        return min >= max ? min : random.nextFloat() * (max - min) + min;
    }

    public static double nextDouble(Random random, double min, double max) {
        return min >= max ? min : random.nextDouble() * (max - min) + min;
    }

    public static double average(long[] s) {
        long l = 0L;

        for (long m : s) {
            l += m;
        }

        return (double)l / s.length;
    }

    public static boolean equalsApproximate(float a, float b) {
        return abs(b - a) < 1.0E-5F;
    }

    public static int floorMod(int dividend, int divisor) {
        return (dividend % divisor + divisor) % divisor;
    }

    public static float wrapDegrees(float degrees) {
        degrees %= 360.0F;
        if (degrees >= 180.0F) {
            degrees -= 360.0F;
        }

        if (degrees < -180.0F) {
            degrees += 360.0F;
        }

        return degrees;
    }

    public static double wrapDegrees(double degrees) {
        degrees %= 360.0;
        if (degrees >= 180.0) {
            degrees -= 360.0;
        }

        if (degrees < -180.0) {
            degrees += 360.0;
        }

        return degrees;
    }

    public static int parseInt(String s, int defaultValue) {
        try {
            return Integer.parseInt(s);
        } catch (Throwable throwable) {
            return defaultValue;
        }
    }

    public static int parseInt(String s, int defaultValue, int min) {
        return Math.max(min, parseInt(s, defaultValue));
    }

    public static double parseDouble(String s, double defaultValue) {
        try {
            return Double.parseDouble(s);
        } catch (Throwable throwable) {
            return defaultValue;
        }
    }

    public static double parseDouble(String s, double defaultValue, double min) {
        return Math.max(min, parseDouble(s, defaultValue));
    }

    public static int smallestEncompassingPowerOfTwo(int x) {
        int i = x - 1;
        i |= i >> 1;
        i |= i >> 2;
        i |= i >> 4;
        i |= i >> 8;
        i |= i >> 16;
        return i + 1;
    }

    private static boolean isPowerOfTwo(int x) {
        return x != 0 && (x & x - 1) == 0;
    }

    private static int log2DeBruijn(int x) {
        x = isPowerOfTwo(x) ? x : smallestEncompassingPowerOfTwo(x);
        return MULTIPLY_DE_BRUIJN_BIT_POSITION[(int)(x * 125613361L >> 27) & 31];
    }

    public static int log2(int x) {
        return log2DeBruijn(x) - (isPowerOfTwo(x) ? 0 : 1);
    }

    public static int roundUp(int x, int interval) {
        if (interval == 0) {
            return 0;
        }

        if (x == 0) {
            return interval;
        }

        if (x < 0) {
            interval *= -1;
        }

        int i = x % interval;
        return i == 0 ? x : x + interval - i;
    }

    public static int packRGB(float r, float g, float b) {
        return packRGB(floor(r * 255.0F), floor(g * 255.0F), floor(b * 255.0F));
    }

    public static int packRGB(int r, int g, int b) {
        int i = r;
        i = (i << 8) + g;
        return (i << 8) + b;
    }

    public static int mulARGB(int argb1, int argb2) {
        int i = (argb1 & 0xFF0000) >> 16;
        int j = (argb2 & 0xFF0000) >> 16;
        int k = (argb1 & 0xFF00) >> 8;
        int l = (argb2 & 0xFF00) >> 8;
        int m = (argb1 & 0xFF) >> 0;
        int n = (argb2 & 0xFF) >> 0;
        int o = (int)((float)i * j / 255.0F);
        int p = (int)((float)k * l / 255.0F);
        int q = (int)((float)m * n / 255.0F);
        return argb1 & 0xFF000000 | o << 16 | p << 8 | q;
    }

    public static double floorDiff(double x) {
        return x - Math.floor(x);
    }

    public static long hashCode(Vec3i vec) {
        return hashCode(vec.getX(), vec.getY(), vec.getZ());
    }

    public static long hashCode(int x, int y, int z) {
        long l = x * 3129871 ^ z * 116129781L ^ y;
        return l * l * 42317861L + l * 11L;
    }

    public static UUID nextUuid(Random random) {
        long l = random.nextLong() & -61441L | 16384L;
        long m = random.nextLong() & 4611686018427387903L | Long.MIN_VALUE;
        return new UUID(l, m);
    }

    public static double inverseLerp(double a, double b, double c) {
        return (a - b) / (c - b);
    }

    public static double fastAtan2(double a, double b) {
        double d = b * b + a * a;
        if (Double.isNaN(d)) {
            return Double.NaN;
        }

        boolean bl = a < 0.0;
        if (bl) {
            a = -a;
        }

        boolean bl2 = b < 0.0;
        if (bl2) {
            b = -b;
        }

        boolean bl3 = a > b;
        if (bl3) {
            double e = b;
            b = a;
            a = e;
        }

        double f = fastInvSqrt(d);
        b *= f;
        a *= f;
        double g = MAGIC_ATAN2_CONSTANT + a;
        int i = (int)Double.doubleToRawLongBits(g);
        double h = ASIN_TABLE[i];
        double j = Y_TO_X_TABLE[i];
        double k = g - MAGIC_ATAN2_CONSTANT;
        double l = a * j - b * k;
        double m = (6.0 + l * l) * l * 0.16666666666666666;
        double n = h + m;
        if (bl3) {
            n = (Math.PI / 2) - n;
        }

        if (bl2) {
            n = Math.PI - n;
        }

        if (bl) {
            n = -n;
        }

        return n;
    }

    public static double fastInvSqrt(double x) {
        double d = 0.5 * x;
        long l = Double.doubleToRawLongBits(x);
        l = 6910469410427058090L - (l >> 1);
        x = Double.longBitsToDouble(l);
        return x * (1.5 - d * x * x);
    }

    public static int toRgb(float hue, float saturation, float value) {
        int i = (int)(hue * 6.0F) % 6;
        float f = hue * 6.0F - i;
        float g = value * (1.0F - saturation);
        float h = value * (1.0F - f * saturation);
        float j = value * (1.0F - (1.0F - f) * saturation);
        float k;
        float l;
        float m;
        switch (i) {
            case 0:
                k = value;
                l = j;
                m = g;
                break;
            case 1:
                k = h;
                l = value;
                m = g;
                break;
            case 2:
                k = g;
                l = value;
                m = j;
                break;
            case 3:
                k = g;
                l = h;
                m = value;
                break;
            case 4:
                k = j;
                l = g;
                m = value;
                break;
            case 5:
                k = value;
                l = g;
                m = h;
                break;
            default:
                throw new RuntimeException("Something went wrong when converting from HSV to RGB. Input was " + hue + ", " + saturation + ", " + value);
        }

        int af = clamp((int)(k * 255.0F), 0, 255);
        int ag = clamp((int)(l * 255.0F), 0, 255);
        int ah = clamp((int)(m * 255.0F), 0, 255);
        return af << 16 | ag << 8 | ah;
    }

    static {
        for (int i = 0; i < 65536; i++) {
            SINE_TABLE[i] = (float)Math.sin(i * Math.PI * 2.0 / 65536.0);
        }

        MULTIPLY_DE_BRUIJN_BIT_POSITION = new int[]{
            0, 1, 28, 2, 29, 14, 24, 3, 30, 22, 20, 15, 25, 17, 4, 8, 31, 27, 13, 23, 21, 19, 16, 7, 26, 12, 18, 6, 11, 5, 10, 9
        };
        MAGIC_ATAN2_CONSTANT = Double.longBitsToDouble(4805340802404319232L);
        ASIN_TABLE = new double[257];
        Y_TO_X_TABLE = new double[257];

        for (int j = 0; j < 257; j++) {
            double d = j / 256.0;
            double e = Math.asin(d);
            Y_TO_X_TABLE[j] = Math.cos(e);
            ASIN_TABLE[j] = e;
        }
    }
}
