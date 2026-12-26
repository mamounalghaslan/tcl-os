package tv.mg.home;

/** Shapes on the MG grid: letters and digits are 16 units tall, strokes are 4. Rects are {x, y, w, h}. */
final class Glyphs {
    static final int LOGO_W = 34, CLOCK_W = 64, H = 16;

    /** Band edges of the MG mark (rows 0, 5, 7, 11, 14, 19 of 19), in units. */
    static final float[] EDGE = {0, 5 * 16 / 19f, 7 * 16 / 19f, 11 * 16 / 19f, 14 * 16 / 19f, 16};

    static final int[][] LOGO = {
        {0, 0, 16, 4}, {0, 0, 4, 16}, {6, 0, 4, 11}, {12, 0, 4, 16},
        {18, 0, 16, 4}, {18, 0, 4, 16}, {24, 6, 10, 3}, {30, 6, 4, 10}, {18, 11, 16, 5},
    };
    static final int[][] COLON = {{30, 4, 4, 4}, {30, 10, 4, 4}};

    private static final String KEYS = "agdfbecsh";
    private static final int[][] SEG = {
        {0, 0, 12, 4}, {0, 6, 12, 4}, {0, 12, 12, 4}, {0, 0, 4, 10}, {8, 0, 4, 10},
        {0, 6, 4, 10}, {8, 6, 4, 10}, {4, 0, 4, 16}, {0, 0, 8, 4},
    };
    private static final String[] DIGIT =
        {"abcdef", "hsd", "abged", "abgcd", "fgbc", "afgcd", "afgedc", "abc", "abcdefg", "abcdfg"};
    private static final int[] SLOT = {0, 14, 38, 52};

    private Glyphs() {}

    /** The four digits of a time, without the colon. A 12-hour time has no leading zero. */
    static int[][] time(int hour, int minute, boolean is24) {
        int h = is24 ? hour : (hour + 11) % 12 + 1;
        int[] d = {h / 10, h % 10, minute / 10, minute % 10};
        int from = !is24 && d[0] == 0 ? 1 : 0, n = 0;
        for (int i = from; i < 4; i++) n += DIGIT[d[i]].length();
        int[][] out = new int[n][];
        n = 0;
        for (int i = from; i < 4; i++)
            for (char c : DIGIT[d[i]].toCharArray()) {
                int[] s = SEG[KEYS.indexOf(c)];
                out[n++] = new int[] {s[0] + SLOT[i], s[1], s[2], s[3]};
            }
        return out;
    }

    static boolean covers(int[][] rects, float x, float y) {
        for (int[] r : rects) if (x >= r[0] && x < r[0] + r[2] && y >= r[1] && y < r[1] + r[3]) return true;
        return false;
    }

    static int band(float y) {
        int i = 0;
        while (i < 4 && y >= EDGE[i + 1]) i++;
        return i;
    }
}
