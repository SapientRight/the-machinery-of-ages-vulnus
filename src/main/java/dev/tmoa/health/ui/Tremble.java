package dev.tmoa.health.ui;

/** The shivering of a cold body: short bouts with pauses, never more than a slight movement. */
public final class Tremble {
    /** Most degrees that the drawn view moves around each axis. */
    private static final double YAW = 0.59, PITCH = 0.39, ROLL = 0.12;

    private Tremble() {
    }

    /**
     * Where the trembling is now, -1 to 1.
     *
     * @param strength 0 to 1, see Illnesses.shiver
     * @param seed     keeps two players from shivering in step
     */
    public static double at(double seconds, double strength, int seed) {
        return wave(seconds, strength, seed, 8.5, 11.3);
    }

    /** The same bouts for the drawn view in first person, in degrees. All of it is a quick tremble around the true view. */
    public static double yaw(double seconds, double strength, int seed) {
        return YAW * wave(seconds, strength, seed, 8.5, 11.3);
    }

    public static double pitch(double seconds, double strength, int seed) {
        return PITCH * wave(seconds, strength, seed, 9.7, 12.9);
    }

    public static double roll(double seconds, double strength, int seed) {
        return ROLL * wave(seconds, strength, seed, 7.9, 10.4);
    }

    private static double wave(double seconds, double strength, int seed, double slow, double fast) {
        if (strength <= 0) {
            return 0;
        }
        // The same beat for every strength, so that growing cold never makes it jump.
        double cycle = 4.3, bout = 2.1;
        double own = seconds + Math.floorMod(seed, 97) * 0.73, now = own % cycle;
        if (now >= bout) {
            return 0;
        }
        // Comes and goes softly.
        double soft = Math.sin(Math.PI * now / bout);
        return Math.min(1, strength) * soft * Math.sqrt(soft)
                * (0.7 * Math.sin(own * 2 * Math.PI * slow) + 0.3 * Math.sin(own * 2 * Math.PI * fast));
    }
}
