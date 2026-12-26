package tv.mg.home;

/** A set of dots. at() works out one dot at a time in milliseconds and leaves the answer in the fields below. */
abstract class Field {
    int count, band;
    float x, y, w, h, radius, alpha;
    abstract void at(int i, double t);
}
