package dev.tmoa.health.ui;

import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.Illnesses;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.rules.Wound;

/**
 * Which signs of a sick or hurt body have an icon, and where it stands between the status effects of the game. The game has
 * good effects in the first row and bad ones in the second, both from the right. A sign takes the next place in the second
 * row, whether or not there is a first one, just as a bad effect would.
 */
public final class EffectRow {
    /** Frame, picture inside of it, and the width of one place. */
    public static final int FRAME = 24, PICTURE = 18, PLACE = 25;

    /** What has an icon, the most urgent first. Another sign needs only its line here and its pictures, one for each stage. */
    public enum Sign {
        BLEEDING("bleeding", 3),
        HYPOTHERMIA("hypothermia", 3),
        HEAT("heat", 2),
        INFECTION("infection", 4),
        COLD("cold", 2),
        FOOD("food_poisoning", 2),
        CONCUSSION("concussion", 1);

        public static final Sign[] ALL = values();
        public final String id;
        public final int worst;

        Sign(String id, int worst) {
            this.id = id;
            this.worst = worst;
        }

        /** 0 when there is nothing to show. */
        public int stage(Body body, Tuning t) {
            return switch (this) {
                case BLEEDING -> Math.max(0, body.bleedingLevel(t) - 1) + (body.bleedingLevel(t) == 1 ? 1 : 0);
                case INFECTION -> infection(body);
                default -> body.ill.stage(Illnesses.Kind.byId(id));
            };
        }

        /** Name of the picture in the sprite folder. */
        public String picture(int stage) {
            return "illness/" + id + "_" + stage;
        }

        /** The worst wound counts, a scratch too: whatever the health screen names has its icon. */
        private static int infection(Body body) {
            int worst = 0;
            for (Wound wound : body.wounds) {
                worst = Math.max(worst, wound.infectionStage());
            }
            return worst;
        }
    }

    private EffectRow() {
    }

    public static boolean shows(Illnesses.Kind kind) {
        for (Sign sign : Sign.ALL) {
            if (sign.id.equals(kind.id)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The left edge of an icon as the game would place it, without the wishes of the player.
     *
     * @param bad   bad effects with an icon
     * @param index 0 for the first sign, 1 for the next
     */
    public static int x(int width, int bad, int index) {
        return (int) x(width, bad, index, 1, 0);
    }

    /**
     * @param size 1 for the size of a status effect
     * @param left what {@link #left} gave for the whole row
     */
    public static double x(int width, int bad, int index, double size, double left) {
        return width - PLACE * bad - left - PLACE * size * (index + 1);
    }

    /** How far the row goes to the left: as far as the player wants, but never out of the screen. */
    public static double left(int width, int bad, int count, double size, int wanted) {
        return Math.max(0, Math.min(wanted, x(width, bad, count - 1, size, 0)));
    }

    public static int y(boolean demo) {
        return 27 + (demo ? 15 : 0);
    }

    /** The same with the wish of the player. */
    public static double y(boolean demo, int height, double size, int wanted) {
        int y = y(demo);
        return y + Math.max(0, Math.min(wanted, height - y - FRAME * size));
    }

    /** One soft appearance in a second, then it stays. */
    public static float strength(double ticks) {
        double share = Math.max(0, Math.min(1, ticks / 20));
        return (float) (share * share * (3 - 2 * share));
    }
}
