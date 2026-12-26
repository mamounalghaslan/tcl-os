package tv.mg.home;

import android.content.Context;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.View;

/** The background: its own view, so a drifting star never makes the clock or the tiles redraw. */
final class SkyView extends View {
    private static final int FRAME = 50;        // 20 a second is plenty at this speed
    private final DotPainter stars;
    private final Runnable frame = this::next;
    private float strength;

    SkyView(Context c, int[] colors) {
        super(c);
        stars = new DotPainter(new Stars(34), colors);
    }

    void start() { removeCallbacks(frame); next(); }
    void stop() { removeCallbacks(frame); }
    void setStrength(float s) { strength = s; }

    private void next() {
        if (strength > 0) invalidate();
        postDelayed(frame, FRAME);
    }

    @Override protected void onDraw(Canvas c) {
        c.drawColor(HomeView.BG);
        if (strength <= 0) return;
        c.scale(getWidth() / 1920f, getHeight() / 1080f);
        stars.draw(c, SystemClock.uptimeMillis(), strength);
    }
}
