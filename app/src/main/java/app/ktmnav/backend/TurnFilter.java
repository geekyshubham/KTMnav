package app.ktmnav.backend;

import java.util.Arrays;
import java.util.Locale;

/** Kalman filter over the odometer reading at the turn, the app's rounding (0 up, 0.5 nearest, 1 down) and its report delay in seconds. */
final class TurnFilter {
    static final double MAX_DELAY_S = 4.0;
    private static final double PRIOR_ROUNDING = 0.5;
    private static final double PRIOR_DELAY_S = 1.0;
    private static final double PRIOR_ROUNDING_VARIANCE = 0.35 * 0.35;
    private static final double PRIOR_DELAY_VARIANCE = 0.6 * 0.6;
    private static final double RESTORED_ROUNDING_VARIANCE = 0.1 * 0.1;
    private static final double RESTORED_DELAY_VARIANCE = 0.3 * 0.3;
    private static final double SAMPLING_JITTER_S = 0.35;
    private static final double BASE_NOISE_M = 3.0;
    private static final double DRIFT_M2_PER_M = 0.02;

    private double turnAt = Double.NaN;
    private double rounding = PRIOR_ROUNDING;
    private double delay = PRIOR_DELAY_S;
    private final double[][] p = {{0, 0, 0}, {0, PRIOR_ROUNDING_VARIANCE, 0}, {0, 0, PRIOR_DELAY_VARIANCE}};

    /** What was learned about the app, as text for the preferences. */
    String learned() {
        return String.format(Locale.ROOT, "%.4f;%.4f;%.6f;%.6f", rounding, delay, p[1][1], p[2][2]);
    }

    /** Continues from an earlier ride; anything missing or implausible starts from scratch. */
    void restore(String learned) {
        double[] v = parse(learned);
        turnAt = Double.NaN;
        for (double[] row : p) {
            Arrays.fill(row, 0.0);
        }
        rounding = v != null ? v[0] : PRIOR_ROUNDING;
        delay = v != null ? v[1] : PRIOR_DELAY_S;
        p[1][1] = v != null ? clamp(v[2], RESTORED_ROUNDING_VARIANCE, PRIOR_ROUNDING_VARIANCE) : PRIOR_ROUNDING_VARIANCE;
        p[2][2] = v != null ? clamp(v[3], RESTORED_DELAY_VARIANCE, PRIOR_DELAY_VARIANCE) : PRIOR_DELAY_VARIANCE;
    }

    private static double[] parse(String learned) {
        String[] parts = learned == null ? new String[0] : learned.split(";");
        if (parts.length != 4) {
            return null;
        }
        double[] v = new double[4];
        try {
            for (int i = 0; i < 4; i++) {
                v[i] = Double.parseDouble(parts[i]);
            }
        } catch (NumberFormatException e) {
            return null;
        }
        boolean plausible = v[0] >= 0 && v[0] <= 1 && v[1] >= 0 && v[1] <= MAX_DELAY_S && v[2] >= 0 && v[3] >= 0;
        return plausible ? v : null;
    }

    boolean hasTurn() {
        return !Double.isNaN(turnAt);
    }

    double turnAt() {
        return turnAt;
    }

    double rounding() {
        return rounding;
    }

    double delaySeconds() {
        return delay;
    }

    void clearTurn() {
        turnAt = Double.NaN;
        for (int i = 0; i < 3; i++) {
            p[0][i] = 0;
            p[i][0] = 0;
        }
        p[1][1] += 1e-5;
        p[2][2] += 1e-3;
    }

    void travelled(double metres) {
        p[0][0] += DRIFT_M2_PER_M * Math.abs(metres);
    }

    /** crossed: the report marks the moment the value stepped down once, so it pins the position more tightly. */
    void report(double odometer, double metres, double step, double speed, boolean crossed, boolean learn) {
        double measured = odometer + metres - (crossed ? 0.0 : step / 2.0);
        double noise = square(BASE_NOISE_M) + square(SAMPLING_JITTER_S * speed) + (crossed ? 0.0 : step * step / 12.0);
        double[] h = {1.0, -step, speed};
        if (!hasTurn()) {
            turnAt = measured + rounding * step - delay * speed;
            for (int i = 1; i < 3; i++) {
                double covariance = -(h[1] * p[1][i] + h[2] * p[2][i]);
                p[0][i] = covariance;
                p[i][0] = covariance;
            }
            p[0][0] = noise + h[1] * h[1] * p[1][1] + h[2] * h[2] * p[2][2] + 2 * h[1] * h[2] * p[1][2];
            return;
        }
        double[] ph = new double[3];
        double variance = noise;
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                ph[i] += p[i][j] * h[j];
            }
            variance += h[i] * ph[i];
        }
        double innovation = measured - (turnAt + h[1] * rounding + h[2] * delay);
        turnAt += ph[0] / variance * innovation;
        if (!learn) {
            p[0][0] -= ph[0] * ph[0] / variance;
            return;
        }
        rounding = clamp(rounding + ph[1] / variance * innovation, 0.0, 1.0);
        delay = clamp(delay + ph[2] / variance * innovation, 0.0, MAX_DELAY_S);
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                p[i][j] -= ph[i] * ph[j] / variance;
            }
        }
    }

    void limit(double nearest, double farthest) {
        turnAt = clamp(turnAt, nearest, farthest);
    }

    private static double square(double v) {
        return v * v;
    }

    private static double clamp(double v, double low, double high) {
        return Math.max(low, Math.min(high, v));
    }
}
