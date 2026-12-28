package dev.tmoa.health.rules;

/**
 * What one second of the world does to a body.
 *
 * @param inWater  wounds and dressings get dirty, burns cool down
 * @param food     0 to 20
 * @param pressing the player presses on the worst wound
 * @param resting  the player keeps still
 */
public record Surroundings(boolean inWater, int food, boolean pressing, boolean resting) {
    public Surroundings(boolean inWater, int food, boolean pressing) {
        this(inWater, food, pressing, pressing);
    }

    public static final Surroundings CALM = new Surroundings(false, 14, false);
}
