package tv.mg.home;

import android.graphics.*;

/** Draws a whole set of dots in one call; one call per dot is too slow for the TV's processor. */
final class DotPainter {
    private static final int TEX = 32;
    private static final float FULL = TEX / 2f, SOLID = TEX * .3f;   // half-widths: whole circle, and a square inside it

    private final Field dots;
    private final int[] bands, color;
    private final float[] vert, tex;
    private final short[] index;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);

    DotPainter(Field dots, int[] bands) {
        this.dots = dots;
        this.bands = bands;
        int n = dots.count;
        vert = new float[n * 8];
        tex = new float[n * 8];
        color = new int[n * 8];
        index = new short[n * 6];
        for (int i = 0; i < n; i++) {
            int v = i * 4, o = i * 6;
            index[o] = (short) v; index[o + 1] = (short) (v + 1); index[o + 2] = (short) (v + 2);
            index[o + 3] = (short) v; index[o + 4] = (short) (v + 2); index[o + 5] = (short) (v + 3);
        }
        Bitmap b = Bitmap.createBitmap(TEX, TEX, Bitmap.Config.ARGB_8888);
        Paint white = new Paint(Paint.ANTI_ALIAS_FLAG);
        white.setColor(Color.WHITE);
        new Canvas(b).drawCircle(FULL, FULL, FULL - 1, white);
        paint.setShader(new BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
    }

    void draw(Canvas c, double t, float strength) {
        for (int i = 0; i < dots.count; i++) {
            dots.at(i, t);
            float hw = dots.w / 2, hh = dots.h / 2, round = 2 * dots.radius / Math.min(dots.w, dots.h);
            quad(vert, i * 8, dots.x, dots.y, hw, hh);
            float s = SOLID + (FULL - SOLID) * round;                // circle turns into a square by zooming into its middle
            quad(tex, i * 8, FULL, FULL, s, s);
            int k = bands[dots.band] & 0xffffff | Math.round(255 * dots.alpha * strength) << 24, o = i * 4;
            color[o] = color[o + 1] = color[o + 2] = color[o + 3] = k;
        }
        c.drawVertices(Canvas.VertexMode.TRIANGLES, vert.length, vert, 0, tex, 0, color, 0, index, 0, index.length, paint);
    }

    private static void quad(float[] a, int o, float x, float y, float hw, float hh) {
        a[o] = a[o + 6] = x - hw;
        a[o + 2] = a[o + 4] = x + hw;
        a[o + 1] = a[o + 3] = y - hh;
        a[o + 5] = a[o + 7] = y + hh;
    }
}
