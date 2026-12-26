package tv.mg.home;

import java.util.Arrays;
import java.util.Random;

/** Scattered dots that gather into a shape. Times are milliseconds since the intro began. */
final class Dots extends Field {
    static final int TRAVEL = 800, SPREAD = 400, FIELDS = 12;
    private static final int X = 0, Y = 1, W = 2, H = 3, SX = 4, SY = 5, BX = 6, BY = 7, PHASE = 8, SIZE = 9, T0 = 10, BAND = 11;

    interface Shape { boolean covers(float x, float y); }

    private final float[] d;

    /** cell: dot spacing in units; left/top/scale: where the finished shape sits, in pixels. */
    Dots(int[][] rects, int width, float cell, float left, float top, float scale, int from, long seed) {
        this((x, y) -> Glyphs.covers(rects, x, y), width, Glyphs.H, Glyphs.EDGE, cell, left, top, scale, from, seed);
    }

    /** edges: where the color bands begin and end, or null for one color. */
    Dots(Shape shape, int width, int height, float[] edges, float cell, float left, float top, float scale, int from, long seed) {
        Random r = new Random(seed);
        float[] a = new float[FIELDS * 512];
        int n = 0;
        for (float cy = 0; cy < height; cy += cell)
            for (float cx = 0; cx < width; cx += cell) {
                if (!shape.covers(cx + cell / 2, cy + cell / 2)) continue;
                float y0 = cy;
                while (y0 < cy + cell - .001f) {        // split a dot where two color bands meet
                    int b = edges == null ? 0 : Glyphs.band(y0 + .0005f);
                    float y1 = edges == null ? cy + cell : Math.min(cy + cell, edges[b + 1]);
                    if ((n + 1) * FIELDS > a.length) a = Arrays.copyOf(a, a.length * 2);
                    int o = n++ * FIELDS;
                    a[o + X] = left + (cx + cell / 2) * scale;
                    a[o + Y] = top + (y0 + y1) / 2 * scale;
                    a[o + W] = cell * scale;
                    a[o + H] = (y1 - y0) * scale;
                    a[o + SX] = r.nextFloat() * 1920;
                    a[o + SY] = r.nextFloat() * 1080;
                    a[o + BX] = (r.nextFloat() - .5f) * 700;
                    a[o + BY] = (r.nextFloat() - .5f) * 700;
                    a[o + PHASE] = r.nextFloat() * 6.28f;
                    a[o + SIZE] = 3 + r.nextFloat() * 4;
                    a[o + T0] = from + r.nextFloat() * SPREAD;
                    a[o + BAND] = b;
                    y0 = y1;
                }
            }
        d = a;
        count = n;
    }

    @Override void at(int i, double ms) {
        int o = i * FIELDS;
        float t = (float) ms;
        float u = Math.min(1, Math.max(0, (t - d[o + T0]) / TRAVEL)), q = 2 - 2 * u;
        float e = u < .5f ? 4 * u * u * u : 1 - q * q * q / 2, v = 1 - e;
        float sx = d[o + SX] + (float) Math.sin(t / 900 + d[o + PHASE]) * 26;
        float sy = d[o + SY] + (float) Math.cos(t / 1100 + d[o + PHASE]) * 26;
        x = v * sx + e * d[o + X] + v * e * d[o + BX];
        y = v * sy + e * d[o + Y] + v * e * d[o + BY];
        float g = Math.max(0, (u - .72f) / .28f);       // round dot that squares up as it lands
        w = d[o + SIZE] + (d[o + W] - d[o + SIZE]) * g;
        h = d[o + SIZE] + (d[o + H] - d[o + SIZE]) * g;
        radius = Math.min(w, h) / 2 * (1 - g);
        alpha = Math.min(1, t / 200) * (.45f + .55f * e);
        band = (int) d[o + BAND];
    }
}
