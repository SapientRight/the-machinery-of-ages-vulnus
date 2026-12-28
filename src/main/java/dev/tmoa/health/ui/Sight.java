package dev.tmoa.health.ui;

/** What a hurt player sees and hears without any sign on the screen. The rules are here so that tests can prove them. */
public final class Sight {
    /** Strongest cover of the grey over everything, and of the dark at the upper and lower edge. */
    public static final double GREY = 0.42, EDGE = 0.7;
    /** Strongest darkness over everything in the last seconds. What matters can still be seen and treated. */
    public static final double DARK = 0.5;
    /** Seconds before death at which the warning is said again, whatever was said before. */
    public static final double LAST = 25;

    private Sight() {
    }

    /** Seconds until death when nobody stops the bleeding. rate is the share of health lost per second. */
    public static double secondsLeft(double condition, double rate) {
        return rate > 0 ? condition / rate : Double.POSITIVE_INFINITY;
    }

    /**
     * How far the colours have faded, 0 to 1. It follows the time that is left, so that a fast bleeding is seen as early as
     * a slow one, and then the lost blood and a very low condition.
     */
    public static double fade(double bloodLoss, double condition, double rate) {
        double time = 1 - secondsLeft(condition, rate) / 240, blood = (bloodLoss - 0.25) / 0.6, weak = 0.6 * (0.4 - condition) / 0.4;
        return Math.max(0, Math.min(1, Math.max(time, Math.max(blood, weak))));
    }

    /** The last stretch, 0 to 1: it begins 35 seconds before death and is clear when the last warning comes. */
    public static double dark(double condition, double rate) {
        double near = Math.max(0, Math.min(1, 1 - secondsLeft(condition, rate) / 35));
        return Math.sqrt(near);
    }

    /** One step per tick towards the wanted darkness, two seconds for the whole way. So nothing ever flashes. */
    public static double ease(double shown, double wanted) {
        return shown + Math.max(-0.025, Math.min(0.025, wanted - shown));
    }

    /** Decides when the last warning is due: once, and again only after the danger was really over. */
    public static final class LastCall {
        private boolean said;

        public boolean due(double condition, double rate) {
            double left = secondsLeft(condition, rate);
            if (left > 2 * LAST) {
                said = false;
            }
            boolean now = !said && left <= LAST && condition > 0;
            said |= now;
            return now;
        }

        public void forget() {
            said = false;
        }
    }

    /** 0 safe, else 0.3 to 1: death from bleeding is near. Then the heart is heard and the warning comes. */
    public static double danger(double bloodLoss, double condition, double rate) {
        double left = secondsLeft(condition, rate);
        return rate <= 0 || left > 75 && bloodLoss < 0.6 ? 0 : Math.max(0.3, Math.min(1, 1 - left / 75));
    }
}
