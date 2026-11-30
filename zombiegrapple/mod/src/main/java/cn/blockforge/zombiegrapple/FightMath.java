package cn.blockforge.zombiegrapple;

/** Shared struggle progress math for the server and the client. */
public final class FightMath {

    private FightMath() {
    }

    public static double clamp01(double value) {
        return Math.max(0.0D, Math.min(1.0D, value));
    }

    public static double drainFactor(double progress, double lateMultiplier) {
        double p = clamp01(progress);
        double late = Math.max(1.0D, Math.min(5.0D, lateMultiplier));
        return 1.0D + (late - 1.0D) * p * p;
    }
}
