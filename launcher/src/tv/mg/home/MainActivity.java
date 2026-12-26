package tv.mg.home;

import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;

public final class MainActivity extends Activity {
    private static final String[] NAMES = {"YouTube", "Netflix", "Crunchyroll"};
    private static final String[] PACKAGES = {"com.google.android.youtube.tv", "com.netflix.ninja", "com.crunchyroll.crunchyroid"};

    private final WakeGate wake = new WakeGate();
    private final BroadcastReceiver screen = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (Intent.ACTION_SCREEN_ON.equals(i.getAction())) act(wake.screenOn(SystemClock.elapsedRealtime()));
            else sleep();
        }
    };
    private final Runnable overdue = () -> act(wake.overdue());
    private HomeView view;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        SkyView sky = new SkyView(this, HomeView.LOGO_BANDS);
        view = new HomeView(this, sky, NAMES, this::choose);
        android.widget.FrameLayout root = new android.widget.FrameLayout(this);
        root.addView(sky);
        root.addView(view);
        setContentView(root);
        IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_ON);
        f.addAction(Intent.ACTION_SCREEN_OFF);
        registerReceiver(screen, f);
        if (firstTimeSinceBoot() || getIntent().getBooleanExtra("intro", false)) view.playIntro();
    }

    /** Android may close and reopen a launcher to save memory; only a real restart should play the intro. */
    private boolean firstTimeSinceBoot() {
        int boot = Settings.Global.getInt(getContentResolver(), Settings.Global.BOOT_COUNT, -1);
        SharedPreferences p = getSharedPreferences("home", MODE_PRIVATE);
        if (p.getInt("boot", -2) == boot) return false;
        p.edit().putInt("boot", boot).apply();
        return true;
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        view.goHome();
        if (i.getBooleanExtra("intro", false)) view.playIntro();
    }

    private boolean interactive() { return getSystemService(PowerManager.class).isInteractive(); }

    private void sleep() { wake.sleeping(); view.goDark(); }

    private void act(WakeGate.Do d) {
        view.removeCallbacks(overdue);
        if (d == WakeGate.Do.PLAY) view.playIntro();
        else if (d == WakeGate.Do.SHOW) view.show();
        else if (d == WakeGate.Do.WAIT) view.postDelayed(overdue, 1500);
    }

    @Override protected void onStart() { super.onStart(); view.start(); }
    @Override protected void onStop() {
        view.stop();
        // Stopped because the TV is going to sleep, which can come before the "screen off" message
        if (!interactive()) sleep();
        super.onStop();
    }
    @Override protected void onPause() { wake.paused(); super.onPause(); }
    @Override protected void onDestroy() { view.removeCallbacks(overdue); unregisterReceiver(screen); super.onDestroy(); }

    @Override protected void onResume() {
        super.onResume();
        for (int i = 0; i < PACKAGES.length; i++) view.setNote(i, launchIntent(i) == null ? "Not installed" : null);
        act(wake.resumed(SystemClock.elapsedRealtime()));
    }

    private Intent launchIntent(int app) {
        PackageManager pm = getPackageManager();
        Intent i = pm.getLeanbackLaunchIntentForPackage(PACKAGES[app]);
        return i != null ? i : pm.getLaunchIntentForPackage(PACKAGES[app]);
    }

    private void choose(int row, int col) {
        if (row == 0) {
            Intent i = launchIntent(col);
            view.setNote(col, i == null ? "Not installed" : open(i) ? null : "Could not open");
        } else if (col == 0) {
            if (!open(new Intent("com.android.tv.action.VIEW_INPUTS")))
                open(new Intent().setClassName("com.tcl.tv", "com.tcl.tv.TVActivity"));
        } else {
            open(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    private boolean open(Intent i) {
        try {
            startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }
}
