package dev.authoritysmp.world;

/** fast seeded 2D simplex noise (-1..1) and a few helpers built on it */
final class Noise {
    private final short[] perm = new short[512];
    private static final double F2 = 0.5 * (Math.sqrt(3) - 1), G2 = (3 - Math.sqrt(3)) / 6;
    private static final double[][] GRAD = {{1, 1}, {-1, 1}, {1, -1}, {-1, -1}, {1, 0}, {-1, 0}, {0, 1}, {0, -1},
            {0.7071, 0.7071}, {-0.7071, 0.7071}, {0.7071, -0.7071}, {-0.7071, -0.7071}};

    Noise(long seed) {
        short[] p = new short[256];
        for (short i = 0; i < 256; i++) p[i] = i;
        java.util.Random r = new java.util.Random(seed);
        for (int i = 255; i > 0; i--) {
            int j = r.nextInt(i + 1);
            short t = p[i]; p[i] = p[j]; p[j] = t;
        }
        for (int i = 0; i < 512; i++) perm[i] = p[i & 255];
    }

    double at(double x, double y) {
        double s = (x + y) * F2;
        int i = fastFloor(x + s), j = fastFloor(y + s);
        double t = (i + j) * G2;
        double x0 = x - (i - t), y0 = y - (j - t);
        int i1 = x0 > y0 ? 1 : 0, j1 = 1 - i1;
        double x1 = x0 - i1 + G2, y1 = y0 - j1 + G2, x2 = x0 - 1 + 2 * G2, y2 = y0 - 1 + 2 * G2;
        int ii = i & 255, jj = j & 255;
        double n = 0;
        double t0 = 0.5 - x0 * x0 - y0 * y0;
        if (t0 > 0) { double[] g = GRAD[perm[ii + perm[jj]] % 12]; t0 *= t0; n += t0 * t0 * (g[0] * x0 + g[1] * y0); }
        double t1 = 0.5 - x1 * x1 - y1 * y1;
        if (t1 > 0) { double[] g = GRAD[perm[ii + i1 + perm[jj + j1]] % 12]; t1 *= t1; n += t1 * t1 * (g[0] * x1 + g[1] * y1); }
        double t2 = 0.5 - x2 * x2 - y2 * y2;
        if (t2 > 0) { double[] g = GRAD[perm[ii + 1 + perm[jj + 1]] % 12]; t2 *= t2; n += t2 * t2 * (g[0] * x2 + g[1] * y2); }
        return 70 * n;
    }

    /** fractal sum, roughly -1..1 */
    double fbm(double x, double y, int oct) {
        double s = 0, a = 1, f = 1, norm = 0;
        for (int o = 0; o < oct; o++) {
            s += a * at(x * f + o * 31.7, y * f - o * 17.3);
            norm += a;
            a *= 0.5;
            f *= 2.03;
        }
        return s / norm;
    }

    /** ridged fractal: sharp crests, 0..1 */
    double ridge(double x, double y, int oct) {
        double s = 0, a = 1, f = 1, norm = 0, w = 1;
        for (int o = 0; o < oct; o++) {
            double v = 1 - Math.abs(at(x * f + o * 13.1, y * f + o * 7.9));
            v *= v;
            v *= w;
            w = Math.min(1, v * 1.6);
            s += a * v;
            norm += a;
            a *= 0.5;
            f *= 2.1;
        }
        return s / norm;
    }

    static int fastFloor(double v) { int i = (int) v; return v < i ? i - 1 : i; }
}
