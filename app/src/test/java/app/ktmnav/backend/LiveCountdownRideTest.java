package app.ktmnav.backend;

import java.util.Arrays;
import java.util.Locale;
import java.util.Random;
import org.junit.Assert;
import org.junit.Test;

/** Simulated rides: noisy 1 Hz GPS, braking for every turn, and rounded notifications that arrive late. */
public class LiveCountdownRideTest {

    private static final int TURNS = 10;
    private static final double TURN_SPEED = 5.0;
    private static final double BRAKING = 2.0;

    private enum Rounding { NEAREST, DOWN, UP }

    private enum Mode { NOTIFICATION, GPS, NO_GPS }

    private static final class Score {
        double mean;
        double p95;
    }

    private static String appText(double left, Rounding rounding) {
        if (left >= 1000) {
            return String.format(Locale.ROOT, "%.1f km", left / 1000);
        }
        double step = left >= 300 ? 50 : 10;
        double steps = left / step;
        double r = rounding == Rounding.NEAREST ? Math.rint(steps) : rounding == Rounding.DOWN ? Math.floor(steps) : Math.ceil(steps);
        return Math.round(r * step) + " m";
    }

    private static Score ride(Mode mode, double cruise, long delayMs, Rounding rounding, long seed) {
        return ride(new LiveCountdown(), mode, cruise, delayMs, rounding, seed);
    }

    private static Score ride(LiveCountdown countdown, Mode mode, double cruise, long delayMs, Rounding rounding, long seed) {
        Random random = new Random(seed);
        countdown.setEnabled(mode != Mode.NOTIFICATION);
        double[] errors = new double[TURNS * 20_000];
        int n = 0;
        long now = 0;
        double speed = TURN_SPEED;
        double gpsScale = 1 + random.nextGaussian() * 0.01;
        for (int turn = 0; turn < TURNS; turn++) {
            double left = 500 + random.nextInt(1200);
            String shownByApp = null;
            String pending = null;
            long pendingAt = 0;
            boolean seen = false;
            for (; left > 0; now += 50) {
                double wanted = cruise * (1 + 0.25 * Math.sin(now / 9000.0));
                double limit = Math.sqrt(TURN_SPEED * TURN_SPEED + 2 * BRAKING * Math.max(0, left - 5));
                speed += Math.max(-BRAKING * 0.06, Math.min(BRAKING * 0.05, Math.min(wanted, limit) - speed));
                left -= speed * 0.05;
                if (now % 1000 == 0) {
                    if (mode == Mode.GPS) {
                        countdown.speed(Math.max(0, speed * gpsScale + random.nextGaussian() * 0.3), now);
                    }
                    String text = appText(Math.max(0, left), rounding);
                    if (pending == null && !text.equals(shownByApp)) {
                        shownByApp = text;
                        pending = text;
                        pendingAt = now + Math.round(delayMs * (0.8 + 0.4 * random.nextDouble()));
                    }
                }
                if (pending != null && now >= pendingAt) {
                    countdown.report(pending, "turn " + turn, now, now);
                    pending = null;
                    seen = true;
                }
                if (seen && left < 500) {
                    errors[n++] = Math.abs(DistanceText.parse(countdown.text(now)).metres() - left);
                }
            }
        }
        double[] sorted = Arrays.copyOf(errors, n);
        Arrays.sort(sorted);
        Score score = new Score();
        score.mean = Arrays.stream(sorted).average().orElse(Double.NaN);
        score.p95 = sorted[(int) (n * 0.95)];
        return score;
    }

    private static Score average(Mode mode, double cruise, long delayMs, Rounding rounding) {
        Score total = new Score();
        int rides = 8;
        for (int seed = 0; seed < rides; seed++) {
            Score s = ride(mode, cruise, delayMs, rounding, seed);
            total.mean += s.mean / rides;
            total.p95 += s.p95 / rides;
        }
        return total;
    }

    @Test
    public void liveCountdownIsCloserToTheRoadThanTheNotification() {
        double appMean = 0;
        double gpsMean = 0;
        double noGpsMean = 0;
        for (double cruise : new double[]{8, 14, 22, 30}) {
            for (long delay : new long[]{300, 1000, 2000}) {
                for (Rounding rounding : Rounding.values()) {
                    Score app = average(Mode.NOTIFICATION, cruise, delay, rounding);
                    Score gps = average(Mode.GPS, cruise, delay, rounding);
                    Score noGps = average(Mode.NO_GPS, cruise, delay, rounding);
                    String label = String.format(Locale.ROOT,
                            "%3.0f km/h, %4d ms late, rounded %-7s mean/p95 error in m: notification %5.1f/%5.1f, live %5.1f/%5.1f, live without GPS %5.1f/%5.1f",
                            cruise * 3.6, delay, rounding, app.mean, app.p95, gps.mean, gps.p95, noGps.mean, noGps.p95);
                    System.out.println(label);
                    Assert.assertTrue(label, gps.mean < app.mean * 1.2);
                    gpsMean += gps.mean / 36;
                    appMean += app.mean / 36;
                    noGpsMean += noGps.mean / 36;
                }
            }
        }
        String summary = String.format(Locale.ROOT, "mean error: notification %.1f m, live %.1f m, live without GPS %.1f m", appMean, gpsMean, noGpsMean);
        System.out.println(summary);
        Assert.assertTrue(summary, gpsMean < appMean * 0.4);
        Assert.assertTrue(summary, noGpsMean < appMean);
    }

    @Test
    public void rememberingTheLastRideMakesTheNextOneMoreAccurate() {
        double first = 0;
        double second = 0;
        int rides = 0;
        for (double cruise : new double[]{8, 22}) {
            for (Rounding rounding : Rounding.values()) {
                for (int seed = 0; seed < 6; seed++) {
                    LiveCountdown today = new LiveCountdown();
                    first += ride(today, Mode.GPS, cruise, 1000, rounding, 100 + seed).mean;
                    LiveCountdown tomorrow = new LiveCountdown();
                    tomorrow.restore(today.learned());
                    second += ride(tomorrow, Mode.GPS, cruise, 1000, rounding, 200 + seed).mean;
                    rides++;
                }
            }
        }
        String summary = String.format(Locale.ROOT, "mean error with GPS: first ride %.1f m, next ride %.1f m", first / rides, second / rides);
        System.out.println(summary);
        Assert.assertTrue(summary, second < first * 0.85);
    }
}
