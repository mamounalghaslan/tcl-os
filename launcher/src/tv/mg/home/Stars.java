package tv.mg.home;

import java.util.Random;

/** A faint background sky: small stars drifting slowly left, nearer ones a little faster and brighter. */
final class Stars extends Field {
    static final int COUNT = 110;
    static final float MAX_SPEED = 7, MAX_ALPHA = .5f;      // pixels per second; opacity
    private static final int SPAN = 1940;
    private final float[] x0 = new float[COUNT], y0 = new float[COUNT], near = new float[COUNT], phase = new float[COUNT], beat = new float[COUNT];

    Stars(long seed) {
        Random r = new Random(seed);
        count = COUNT;
        for (int i = 0; i < COUNT; i++) {
            x0[i] = r.nextFloat() * SPAN;
            y0[i] = r.nextFloat() * 1080;
            near[i] = (float) Math.pow(r.nextFloat(), 2.2);  // most stars are far away
            phase[i] = r.nextFloat() * 6.28f;
            beat[i] = 1400 + r.nextFloat() * 2200;
        }
    }

    @Override void at(int i, double t) {
        double travelled = (1.5 + (MAX_SPEED - 1.5) * near[i]) * t / 1000;
        x = (float) (((x0[i] - travelled) % SPAN + SPAN) % SPAN) - 10;
        y = y0[i];
        w = h = 2.2f + 2.6f * near[i];
        radius = w / 2;
        alpha = (.16f + (MAX_ALPHA - .16f) * near[i]) * (.7f + .3f * (float) Math.sin(t / beat[i] + phase[i]));
        band = near[i] > .5f ? 0 : 1;
    }
}
