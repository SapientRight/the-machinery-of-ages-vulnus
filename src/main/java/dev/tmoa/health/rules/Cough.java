package dev.tmoa.health.rules;

import java.util.function.DoubleSupplier;

/** When someone with a cold coughs or sneezes, and who hears it. {@link #tick} is called once per second. */
public final class Cough {
    public enum Sound { NONE, COUGH, SNEEZE }

    /** Seconds until the next one, or -1 while healthy. */
    private double coughIn = -1, sneezeIn = -1;

    /**
     * @param stage  0 none, 1 a cold, 2 pneumonia
     * @param quiet  the player crouches and holds it back. Then it comes half as often
     * @param random 0 to 1
     */
    public Sound tick(int stage, boolean quiet, DoubleSupplier random) {
        if (stage <= 0) {
            coughIn = sneezeIn = -1;
            return Sound.NONE;
        }
        if (coughIn < 0) {
            coughIn = pause(stage, random);
            sneezeIn = 150 + 200 * random.getAsDouble();
            return Sound.NONE;
        }
        double step = quiet ? 0.5 : 1;
        coughIn = Math.max(0, coughIn - step);
        sneezeIn = Math.max(0, sneezeIn - step);
        if (stage == 1 && sneezeIn <= 0) {
            sneezeIn = 150 + 200 * random.getAsDouble();
            coughIn = Math.max(coughIn, 10);
            return Sound.SNEEZE;
        }
        if (coughIn <= 0) {
            coughIn = pause(stage, random);
            return Sound.COUGH;
        }
        return Sound.NONE;
    }

    private static double pause(int stage, DoubleSupplier random) {
        return stage == 1 ? 25 + 35 * random.getAsDouble() : 20 + 25 * random.getAsDouble();
    }

    /** Something warm to drink. */
    public void soothe() {
        coughIn += coughIn < 0 ? 0 : 60;
    }

    /** Another mod just let the player cough. Nobody coughs twice. */
    public void coughed() {
        coughIn = coughIn < 0 ? coughIn : Math.max(coughIn, 60);
    }

    /** Blocks at which a mob still hears it. A sneeze is not as loud. */
    public static double range(Sound sound, Tuning t) {
        return switch (sound) {
            case NONE -> 0;
            case COUGH -> t.coughRange;
            case SNEEZE -> t.coughRange * 2 / 3;
        };
    }

    /** Whether a mob goes to look. A wall halves the distance, and who already hunts someone does not care. */
    public static boolean hears(double distance, double range, boolean wall, boolean hunting) {
        return !hunting && range > 0 && distance <= (wall ? range / 2 : range);
    }
}
