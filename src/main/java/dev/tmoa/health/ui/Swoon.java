package dev.tmoa.health.ui;

/** What too much sun and a hard blow do to the drawn picture: a warm tint, a slow sway, and dizziness. All of it is slight. */
public final class Swoon {
    /** Cover of the warm tint over everything, and at the upper edge, at its strongest. */
    public static final double TINT = 0.07, TINT_TOP = 0.3;
    /** Most degrees that the drawn view sways around each axis. */
    private static final double YAW = 0.8, PITCH = 0.5, ROLL = 0.9;

    private Swoon() {
    }

    /** The tint breathes a little, so that it is felt as heat and not taken for a filter. */
    public static double tint(double seconds, double heat) {
        return heat * (0.88 + 0.12 * Math.sin(seconds * 0.9));
    }

    /** A slow sway in waves with calmer times between. The quick tremble of the cold is in {@link Tremble}. */
    public static double yaw(double seconds, double heat) {
        return YAW * heat * swell(seconds) * Math.sin(seconds * 1.5);
    }

    public static double pitch(double seconds, double heat) {
        return PITCH * heat * swell(seconds) * Math.sin(seconds * 1.1 + 1);
    }

    public static double roll(double seconds, double heat) {
        return ROLL * heat * swell(seconds) * Math.sin(seconds * 0.8 + 2);
    }

    private static double swell(double seconds) {
        return 0.6 - 0.4 * Math.cos(seconds * 2 * Math.PI / 11);
    }

    /** Strength of the picture that the game draws for nausea, where 1 is a potion. It comes in slow waves. */
    public static double dizzy(double seconds) {
        return 0.5 + 0.12 * Math.sin(seconds * 0.7);
    }

    /** One step per tick, about two seconds for the whole way, so that nothing sets in or stops with a jerk. */
    public static double ease(double shown, double wanted) {
        return Sight.ease(shown, wanted);
    }
}
