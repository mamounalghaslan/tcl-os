package tv.mg.home;

import java.awt.geom.Path2D;
import java.nio.file.*;
import java.util.regex.*;

public class LogicTest {
    static int checks;
    static void ok(boolean c, String what) { checks++; if (!c) throw new AssertionError(what); }

    static Path2D svg(String d) {
        Path2D p = new Path2D.Double(Path2D.WIND_EVEN_ODD);
        Matcher m = Pattern.compile("([MLZ])(?:(-?[\\d.]+) (-?[\\d.]+))?").matcher(d);
        while (m.find()) switch (m.group(1)) {
            case "M": p.moveTo(Double.parseDouble(m.group(2)), Double.parseDouble(m.group(3))); break;
            case "L": p.lineTo(Double.parseDouble(m.group(2)), Double.parseDouble(m.group(3))); break;
            default: p.closePath();
        }
        return p;
    }

    static String art(int[][] r, int x0) {
        StringBuilder s = new StringBuilder();
        for (int y = 1; y < 16; y += 2) { for (int x = 1; x < 12; x += 2) s.append(Glyphs.covers(r, x0 + x, y) ? '#' : '.'); s.append('\n'); }
        return s.toString();
    }

    public static void main(String[] a) throws Exception {
        // The logo matches the logo.svg exactly
        Matcher m = Pattern.compile(" d=\"([^\"]+)\"").matcher(new String(Files.readAllBytes(Paths.get(a[0]))));
        ok(m.find(), "brand svg has a path");
        Path2D brand = svg(m.group(1));
        for (double y = .25; y < 16; y += .5) for (double x = .25; x < 34; x += .5)
            ok(brand.contains(x, y) == Glyphs.covers(Glyphs.LOGO, (float) x, (float) y), "logo differs at " + x + "," + y);

        // Digits: all ten differ, and the clock reads right
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int i = 0; i < 10; i++) seen.add(art(Glyphs.time(0, i, true), 52));
        ok(seen.size() == 10, "digits are distinct");
        ok(art(Glyphs.time(20, 47, true), 0).equals(art(Glyphs.time(0, 2, true), 52)), "20:47 starts with 2");
        ok(art(Glyphs.time(13, 5, false), 14).equals(art(Glyphs.time(0, 1, true), 52)), "13:05 is 1:05 in 12-hour");
        ok(!art(Glyphs.time(13, 5, false), 0).contains("#"), "no leading zero in 12-hour");
        ok(art(Glyphs.time(0, 0, false), 14).equals(art(Glyphs.time(0, 2, true), 52)), "midnight is 12 in 12-hour");
        ok(art(Glyphs.time(12, 0, false), 0).equals(art(Glyphs.time(0, 1, true), 52)), "noon is 12 in 12-hour");
        for (int h = 0; h < 24; h++) for (int i = 0; i < 60; i++) for (int[] r : Glyphs.time(h, i, h % 2 == 0))
            ok(r[0] >= 0 && r[0] + r[2] <= Glyphs.CLOCK_W && r[1] + r[3] <= 16, "digit inside the clock");

        // Dots: start on screen, end exactly tiling the shape
        for (float cell : new float[] {.5f, 1f}) {
            Dots d = new Dots(Glyphs.LOGO, 34, cell, 552, 348, 24, 450, 7);
            double area = 0, want = 0;
            for (double y = .25; y < 16; y += .5) for (double x = .25; x < 34; x += .5) if (brand.contains(x, y)) want += 144;
            for (int i = 0; i < d.count; i++) {
                d.at(i, 0);
                ok(d.alpha == 0, "invisible at the start");
                ok(d.x > -30 && d.x < 1950 && d.y > -30 && d.y < 1110, "starts on screen");
                d.at(i, 450 + Dots.SPREAD + Dots.TRAVEL);
                area += d.w * d.h;
                ok(d.radius < .001 && d.alpha > .999, "lands square and solid");
                ok(brand.contains((d.x - 552) / 24, (d.y - 348) / 24), "lands inside the logo");
                ok(d.band == Glyphs.band((d.y - 348) / 24), "lands in its own color band");
            }
            ok(Math.abs(area - want) < want * .001, "dots fill the logo: " + area + " of " + want);
        }

        // Stars: always on screen, faint and slow, also after weeks without a restart
        Stars st = new Stars(34);
        for (double t0 : new double[] {0, 3.6e6, 3e9}) for (int i = 0; i < st.count; i++) {
            st.at(i, t0); float x0 = st.x;
            ok(st.x >= -10 && st.x <= 1930 && st.y >= 0 && st.y <= 1080, "star on screen");
            ok(st.alpha > 0 && st.alpha <= Stars.MAX_ALPHA + .001 && st.w < 5, "star is faint and small");
            st.at(i, t0 + 1000); float moved = x0 - st.x;
            ok(moved < 0 ? moved < -1900 : moved > 1.3 && moved < Stars.MAX_SPEED + .1, "star drifts slowly: " + moved);
        }

        // Moving around
        Nav n = new Nav(3, 2);
        n.move(Nav.LEFT); ok(n.row() == 0 && n.col() == 0, "stops at the left");
        for (int i = 0; i < 5; i++) n.move(Nav.RIGHT); ok(n.col() == 2, "stops at the right");
        n.move(Nav.DOWN); ok(n.open() && n.col() == 0, "down shows Inputs");
        n.move(Nav.RIGHT); n.move(Nav.RIGHT); ok(n.col() == 1, "then Settings");
        n.move(Nav.BACK); ok(!n.open() && n.col() == 2, "back returns to the same app");
        n.move(Nav.BACK); n.move(Nav.UP); ok(n.row() == 0, "back and up stay home");
        n.move(Nav.DOWN); ok(n.col() == 0, "the lower row starts at Inputs again");

        // Standby and waking
        WakeGate w = new WakeGate();
        ok(w.resumed(0) == WakeGate.Do.NOTHING, "ordinary return, no intro");
        w.sleeping(); w.paused(); w.sleeping();
        ok(w.resumed(9000) == WakeGate.Do.WAIT, "awake but not told yet: stay dark");
        ok(w.screenOn(9300) == WakeGate.Do.PLAY, "then the intro");
        ok(w.overdue() == WakeGate.Do.NOTHING, "not twice");
        w.paused(); ok(w.resumed(9900) == WakeGate.Do.NOTHING, "only once per wake");
        w.sleeping(); w.paused();
        ok(w.screenOn(20000) == WakeGate.Do.NOTHING, "told first, home not in front yet");
        ok(w.resumed(20400) == WakeGate.Do.PLAY, "home follows: intro");
        w.sleeping(); w.paused(); w.screenOn(30000);
        ok(w.resumed(40000) == WakeGate.Do.SHOW, "woke into an app, Home pressed later: finished screen, never stuck dark");
        w.sleeping(); w.paused(); w.resumed(50000);
        ok(w.overdue() == WakeGate.Do.PLAY, "never told: play anyway, never stuck dark");
        w.paused(); ok(w.resumed(60000) == WakeGate.Do.NOTHING, "back to normal");
        System.out.println("PASS, " + checks + " checks");
    }
}
