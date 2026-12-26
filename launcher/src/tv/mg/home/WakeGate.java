package tv.mg.home;

/**
 * Decides what the home screen shows around standby. It goes dark when the TV sleeps, so waking never
 * flashes the finished screen, and plays the intro once if home is in front right after the wake.
 */
final class WakeGate {
    enum Do { NOTHING, PLAY, SHOW, WAIT }
    static final long WINDOW = 3000;
    private static final long NEVER = Long.MIN_VALUE;
    private long wokeAt = NEVER;
    private boolean front, dark;

    /** The TV is going to sleep: the screen must go dark. Safe to call twice. */
    void sleeping() { dark = true; wokeAt = NEVER; }

    Do screenOn(long now) { wokeAt = now; return front ? decide(now) : Do.NOTHING; }
    Do resumed(long now) { front = true; return decide(now); }
    void paused() { front = false; }

    /** The TV never said it woke, although home has been in front for a while. */
    Do overdue() { return front && dark && wokeAt == NEVER ? done(Do.PLAY) : Do.NOTHING; }

    private Do decide(long now) {
        if (wokeAt == NEVER) return dark ? Do.WAIT : Do.NOTHING;
        boolean recent = now - wokeAt <= WINDOW;
        return recent ? done(Do.PLAY) : dark ? done(Do.SHOW) : done(Do.NOTHING);
    }

    private Do done(Do d) { dark = false; wokeAt = NEVER; return d; }
}
