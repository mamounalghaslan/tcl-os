package tv.mg.home;

/** Two rows: the apps, and Inputs/Settings, which only show while selected. */
final class Nav {
    static final int LEFT = 0, RIGHT = 1, UP = 2, DOWN = 3, BACK = 4;
    private final int[] size, col = {0, 0};
    private int row;

    Nav(int apps, int extras) { size = new int[] {apps, extras}; }

    int row() { return row; }
    int col() { return col[row]; }
    boolean open() { return row == 1; }
    void home() { row = 0; col[1] = 0; }

    void move(int key) {
        if (key == LEFT) col[row] = Math.max(0, col[row] - 1);
        else if (key == RIGHT) col[row] = Math.min(size[row] - 1, col[row] + 1);
        else if (key == DOWN) row = 1;
        else home();
    }
}
