package tv.mg.home;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.text.format.DateFormat;
import android.view.KeyEvent;
import android.view.View;
import android.view.animation.PathInterpolator;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Draws the whole home screen on a 1920x1080 stage and turns remote keys into choices. */
final class HomeView extends View {
    interface Listener { void onChosen(int row, int col); }

    static final int BG = 0xff1a1b26;
    private static final int TILE = 0xff242636, MUTED = 0xff969dbd, HIGHLIGHT = 0xff79a0f7, INK = 0xff14151d;
    static final int[] LOGO_BANDS = {0xffcfddfc, 0xffa3bff9, 0xff79a0f7, 0xff3360c1, 0xff273a67};
    private static final int[] CLOCK_BANDS = {0xffcfddfc, 0xffa3bff9, 0xff79a0f7, 0xff4977d4, 0xff36569b};
    private static final String[] EXTRAS = {"Inputs", "Settings"};
    private static final float CLOCK_X = 384, CLOCK_Y = 308, CLOCK_S = 18, LOGO_X = 858, LOGO_Y = 72, LOGO_S = 6;
    private static final int GATHER = 100, TILES_IN = 800, END = 1400;   // milliseconds; dots land by 1300
    private static final int DATE_W = 1000, DATE_H = 60;
    private static final float DATE_Y = 229;

    private final String[] apps;
    private final String[] notes;
    private final Listener listener;
    private final Nav nav;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Typeface regular, bold;
    private final PathInterpolator ease = new PathInterpolator(.2f, .8f, .2f, 1);
    private final Path logo = path(Glyphs.LOGO), colon = path(Glyphs.COLON), digits = new Path();
    private final float[] glow;
    private final Runnable tick = this::tick;

    private final SkyView sky;
    private DotPainter[] dots = {};
    private long introStart = -1, lastFrame;
    private boolean introPending, dark;
    private float lift;
    private int[][] time;
    private int shownMinute = -1, armed = -1;
    private String date = "", half = "";

    HomeView(Context c, SkyView sky, String[] apps, Listener listener) {
        super(c);
        this.sky = sky;
        this.apps = apps;
        this.listener = listener;
        notes = new String[apps.length];
        nav = new Nav(apps.length, EXTRAS.length);
        glow = new float[apps.length + EXTRAS.length];
        glow[0] = 1;
        regular = Typeface.createFromAsset(c.getAssets(), "regular.ttf");
        bold = Typeface.createFromAsset(c.getAssets(), "bold.ttf");
        text.setTextAlign(Paint.Align.CENTER);
        setFocusable(true);
        setFocusableInTouchMode(true);
        readClock();
    }

    /** Nothing but the background, until the intro or show(). */
    void goDark() { endIntro(); dark = true; sky.setStrength(0); sky.invalidate(); }

    void show() { dark = false; invalidate(); }

    void playIntro() {
        dark = false;
        readClock();
        int[][] all = new int[time.length + 2][];
        System.arraycopy(time, 0, all, 0, time.length);
        System.arraycopy(Glyphs.COLON, 0, all, time.length, 2);
        long seed = SystemClock.elapsedRealtime();
        dots = new DotPainter[] {
            new DotPainter(new Dots(Glyphs.LOGO, Glyphs.LOGO_W, .5f, LOGO_X, LOGO_Y, LOGO_S, GATHER, seed), LOGO_BANDS),
            new DotPainter(dateDots(seed + 1), new int[] {MUTED}),
            new DotPainter(new Dots(all, Glyphs.CLOCK_W, 1, CLOCK_X, CLOCK_Y, CLOCK_S, GATHER, seed + 2), CLOCK_BANDS),
        };
        introPending = true;
        introStart = -1;
        nav.home();
        invalidate();
    }

    /** The date is ordinary text, so its dots come from a picture of it. */
    private Dots dateDots(long seed) {
        Bitmap b = Bitmap.createBitmap(DATE_W, DATE_H, Bitmap.Config.ARGB_8888);
        label(new Canvas(b), date, DATE_W / 2f, DATE_H / 2f, 38, regular, MUTED, 1);
        int[] px = new int[DATE_W * DATE_H];
        b.getPixels(px, 0, DATE_W, 0, 0, DATE_W, DATE_H);
        b.recycle();
        return new Dots((x, y) -> px[(int) y * DATE_W + (int) x] >>> 24 > 110, DATE_W, DATE_H, null, 2,
            960 - DATE_W / 2f, DATE_Y - DATE_H / 2f, 1, GATHER, seed);
    }

    private boolean playing() { return introPending || introStart >= 0; }

    private void endIntro() {
        introPending = false;
        introStart = -1;
        dots = new DotPainter[0];
        invalidate();
    }

    void goHome() { nav.home(); invalidate(); }

    void setNote(int app, String note) { notes[app] = note; invalidate(); }

    // ---- clock ----

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); requestFocus(); }

    void start() { sky.start(); removeCallbacks(tick); tick(); }
    void stop() { sky.stop(); removeCallbacks(tick); armed = -1; if (playing()) endIntro(); }

    private void tick() {
        readClock();
        invalidate();
        postDelayed(tick, 500 - System.currentTimeMillis() % 500 + 2);
    }

    private void readClock() {
        Calendar c = Calendar.getInstance();
        boolean is24 = DateFormat.is24HourFormat(getContext());
        int minute = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
        half = is24 ? "" : minute < 720 ? "AM" : "PM";
        if (minute + (is24 ? 0 : 1440) != shownMinute) {
            shownMinute = minute + (is24 ? 0 : 1440);
            time = Glyphs.time(minute / 60, minute % 60, is24);
            digits.set(path(time));
        }
        date = new SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(new Date());
    }

    // ---- keys ----

    private static int direction(int key) {
        switch (key) {
            case KeyEvent.KEYCODE_DPAD_LEFT: return Nav.LEFT;
            case KeyEvent.KEYCODE_DPAD_RIGHT: return Nav.RIGHT;
            case KeyEvent.KEYCODE_DPAD_UP: return Nav.UP;
            case KeyEvent.KEYCODE_DPAD_DOWN: return Nav.DOWN;
            case KeyEvent.KEYCODE_BACK: case KeyEvent.KEYCODE_ESCAPE: return Nav.BACK;
            default: return -1;
        }
    }

    private static boolean ok(int key) {
        return key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER
            || key == KeyEvent.KEYCODE_NUMPAD_ENTER || key == KeyEvent.KEYCODE_BUTTON_A;
    }

    @Override public boolean onKeyDown(int key, KeyEvent e) {
        // The power button (this TV adds a key of its own, 4000) must not skip the intro as the TV wakes
        if (key == 4000 || key == KeyEvent.KEYCODE_POWER || key == KeyEvent.KEYCODE_WAKEUP) return super.onKeyDown(key, e);
        int dir = direction(key);
        boolean ours = dir >= 0 || ok(key);
        if (dark) { show(); return ours || super.onKeyDown(key, e); }
        if (playing()) {                      // any button skips the intro; volume and the like still do their job
            endIntro();
            return ours || super.onKeyDown(key, e);
        }
        if (!ours) return super.onKeyDown(key, e);
        if (dir >= 0) { nav.move(dir); armed = -1; invalidate(); }
        else if (e.getRepeatCount() == 0) armed = key;
        return true;
    }

    @Override public boolean onKeyUp(int key, KeyEvent e) {
        if (ok(key)) {
            if (armed == key) listener.onChosen(nav.row(), nav.col());
            armed = -1;
            return true;
        }
        return direction(key) >= 0 || super.onKeyUp(key, e);
    }

    // ---- drawing ----

    @Override protected void onDraw(Canvas c) {
        if (dark) return;
        long now = SystemClock.uptimeMillis();
        if (introPending) { introPending = false; introStart = now; }
        float t = introStart < 0 ? END : now - introStart;
        if (introStart >= 0 && t >= END) { introStart = -1; dots = new DotPainter[0]; t = END; }

        c.save();
        c.scale(getWidth() / 1920f, getHeight() / 1080f);
        sky.setStrength(clamp((t - 500) / (END - 500)));   // the stars take over from the intro dots
        boolean moving = settle(Math.min(50, now - lastFrame));
        lastFrame = now;

        if (t >= END) {
            glyphs(c, logo, LOGO_BANDS, Glyphs.LOGO_W, LOGO_X, LOGO_Y, LOGO_S);
            label(c, date, 960, DATE_Y, 38, regular, MUTED, 1);
            glyphs(c, digits, CLOCK_BANDS, Glyphs.CLOCK_W, CLOCK_X, CLOCK_Y, CLOCK_S);
            if (System.currentTimeMillis() % 1000 < 500) glyphs(c, colon, CLOCK_BANDS, Glyphs.CLOCK_W, CLOCK_X, CLOCK_Y, CLOCK_S);
        }
        if (t >= END && !half.isEmpty()) label(c, half, 1600, 575, 38, regular, MUTED, 1);
        if (t >= TILES_IN) tiles(c, t);
        for (DotPainter d : dots) d.draw(c, t, 1);
        c.restore();
        boolean busy = introStart >= 0 || moving;
        // At rest this view is kept as a finished picture, so the stars behind it cost almost nothing
        int layer = busy ? LAYER_TYPE_NONE : LAYER_TYPE_HARDWARE;
        if (getLayerType() != layer) post(() -> setLayerType(layer, null));
        if (busy) postInvalidateOnAnimation();
    }

    /** Eases highlights and the lower row toward where they belong; true while anything still moves. */
    private boolean settle(float ms) {
        float k = 1 - (float) Math.exp(-ms / 55);
        boolean moving = false;
        for (int i = 0; i < glow.length; i++) {
            boolean on = i < apps.length ? nav.row() == 0 && nav.col() == i : nav.row() == 1 && nav.col() == i - apps.length;
            glow[i] = toward(glow[i], on ? 1 : 0, k);
            moving |= glow[i] != (on ? 1 : 0);
        }
        lift = toward(lift, nav.open() ? 1 : 0, k);
        return moving | lift != (nav.open() ? 1 : 0);
    }

    private static float toward(float v, float to, float k) {
        v += (to - v) * k;
        return Math.abs(to - v) < .004f ? to : v;
    }

    private void tiles(Canvas c, float t) {
        float gap = 28, w = (1680 - gap * (apps.length - 1)) / apps.length, top = 696 - 64 * lift;
        for (int pass = 0; pass < 2; pass++)            // the highlighted tile goes on top
            for (int i = 0; i < apps.length; i++) {
                if (glow[i] > .5f != (pass == 1)) continue;
                float p = ease.getInterpolation(clamp((t - TILES_IN - i * 35) / 500));
                button(c, 120 + i * (w + gap), top + 48 * (1 - p), w, 216, apps[i], notes[i], 46, bold, glow[i], .045f, p);
            }
        if (lift > 0) {
            button(c, 751, top + 256, 195, 86, EXTRAS[0], null, 32, regular, glow[apps.length], 0, lift);
            button(c, 974, top + 256, 234, 86, EXTRAS[1], null, 32, regular, glow[apps.length + 1], 0, lift);
        }
    }

    private void button(Canvas c, float x, float y, float w, float h, String name, String note, float size,
                        Typeface face, float on, float grow, float alpha) {
        c.save();
        c.scale(1 + grow * on, 1 + grow * on, x + w / 2, y + h / 2);
        fill.setColor(fade(mix(TILE, HIGHLIGHT, on), alpha));
        c.drawRect(x, y, x + w, y + h, fill);
        int ink = mix(MUTED, INK, on);
        label(c, name, x + w / 2, y + h / 2 - (note == null ? 0 : 22), size, face, ink, alpha);
        if (note != null) label(c, note, x + w / 2, y + h / 2 + 36, 28, regular, ink, alpha);
        c.restore();
    }

    private void label(Canvas c, String s, float x, float middle, float size, Typeface face, int color, float alpha) {
        text.setTypeface(face);
        text.setTextSize(size);
        text.setColor(fade(color, alpha));
        c.drawText(s, x, middle + size * .36f, text);
    }

    private void glyphs(Canvas c, Path shape, int[] bands, int width, float x, float y, float s) {
        c.save();
        c.translate(x, y);
        c.scale(s, s);
        for (int i = 0; i < 5; i++) {                   // each band paints over the one above it, so no seams
            c.save();
            c.clipRect(0, Glyphs.EDGE[i], width, Glyphs.H);
            fill.setColor(bands[i]);
            c.drawPath(shape, fill);
            c.restore();
        }
        c.restore();
    }

    private static Path path(int[][] rects) {
        Path p = new Path();
        for (int[] r : rects) p.addRect(r[0], r[1], r[0] + r[2], r[1] + r[3], Path.Direction.CW);
        return p;
    }

    private static float clamp(float v) { return Math.max(0, Math.min(1, v)); }

    private static int fade(int color, float a) { return color & 0xffffff | Math.round((color >>> 24) * clamp(a)) << 24; }

    private static int mix(int a, int b, float k) {
        int r = 0;
        for (int s = 0; s < 32; s += 8) {
            int x = a >>> s & 255, y = b >>> s & 255;
            r |= Math.round(x + (y - x) * k) << s;
        }
        return r;
    }
}
