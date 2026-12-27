package app.ktmnav.backend;

/** Estimates the metres left to a turn: speed carries the value forward, every rounded and late app report corrects it. */
final class LiveDistance {
    static final long FIX_FRESH_MS = 3_000L;
    static final long INFER_AFTER_MS = 10_000L;
    static final double STATIONARY_MPS = 0.5;
    static final double TRUSTED_RUN_S = 5.0;
    static final double REROUTE_JUMP_M = 50.0;
    private static final double MAX_INFERRED_MPS = 70.0;

    private final SpeedTrack track = new SpeedTrack();
    private final TurnFilter filter = new TurnFilter();
    private double reportedMetres = Double.NaN;
    private double reportedStep;
    private double fastestSinceReport;
    private double shown = Double.NaN;
    private boolean fixSeen;
    private long lastFixMs;
    private double crossedMetres = Double.NaN;
    private long crossedAtMs;
    private double inferredMps = Double.NaN;

    void reset() {
        filter.clearTurn();
        reportedMetres = Double.NaN;
        shown = Double.NaN;
        crossedMetres = Double.NaN;
    }

    boolean hasSpeed() {
        return !track.isEmpty();
    }

    double speedMps() {
        return track.latestSpeed();
    }

    TurnFilter filter() {
        return filter;
    }

    void fix(double mps, long atMs) {
        fixSeen = true;
        lastFixMs = Math.max(lastFixMs, atMs);
        inferredMps = Double.NaN;
        addSpeed(mps < STATIONARY_MPS ? 0.0 : mps, atMs);
    }

    /** Metres left at that moment according to dead reckoning alone, or NaN before the first report. */
    double predict(long atMs) {
        return filter.turnAt() - track.metresAt(atMs);
    }

    /** Takes a reported value; returns true when it started a new maneuver. */
    boolean report(double metres, double step, boolean maneuverChanged, long atMs) {
        double predicted = predict(atMs);
        boolean known = filter.hasTurn();
        double visible = Double.isNaN(shown) ? predicted : Math.min(shown, predicted);
        boolean jumpedAway = known && metres - step > visible + Math.max(step, REROUTE_JUMP_M);
        boolean continues = known && !jumpedAway
                && (!maneuverChanged || (Math.abs(metres - predicted) <= step && predicted > 2.0 * step));
        double drop = reportedMetres - metres;
        boolean crossed = continues && drop > 0 && drop <= 1.5 * step;
        if (continues) {
            inferSpeed(metres, atMs);
        } else {
            filter.clearTurn();
            crossedMetres = Double.NaN;
            shown = Double.NaN;
        }
        if (!continues || drop != 0) {
            double speed = track.latestSpeed();
            double odometer = track.metresAt(atMs);
            filter.report(odometer, metres, step, speed, crossed, isMeasured(atMs));
            filter.limit(odometer + metres - step - TurnFilter.MAX_DELAY_S * speed, odometer + metres + step);
            fastestSinceReport = speed;
        }
        reportedMetres = metres;
        reportedStep = step;
        if (!Double.isNaN(inferredMps)) {
            addSpeed(inferredMps, atMs);
        }
        return !continues;
    }

    /** Metres left now; never rises within one maneuver and never runs far past what the app reported. */
    double estimate(long nowMs) {
        if (!filter.hasTurn()) {
            return Double.NaN;
        }
        double nextStep = reportedMetres + (filter.rounding() - 1.0) * reportedStep;
        double floor = isMeasured(nowMs) ? nextStep - reportedStep / 2.0 - TRUSTED_RUN_S * fastestSinceReport
                : nextStep - filter.delaySeconds() / 2.0 * fastestSinceReport;
        double now = Math.max(0.0, Math.max(floor, predict(nowMs)));
        shown = Double.isNaN(shown) ? now : Math.min(shown, now);
        return shown;
    }

    boolean isMeasured(long nowMs) {
        return fixSeen && nowMs - lastFixMs <= FIX_FRESH_MS;
    }

    private void inferSpeed(double metres, long atMs) {
        if (metres >= reportedMetres) {
            return;
        }
        if (!Double.isNaN(crossedMetres) && atMs > crossedAtMs && !(fixSeen && atMs - lastFixMs <= INFER_AFTER_MS)) {
            double rate = (crossedMetres - metres) * 1000.0 / (atMs - crossedAtMs);
            if (rate <= MAX_INFERRED_MPS) {
                inferredMps = Double.isNaN(inferredMps) ? rate : (inferredMps + rate) / 2.0;
            }
        }
        crossedMetres = metres;
        crossedAtMs = atMs;
    }

    private void addSpeed(double mps, long atMs) {
        double before = track.metresAt(atMs);
        double previous = track.latestSpeed();
        if (!track.add(atMs, mps)) {
            return;
        }
        fastestSinceReport = Math.max(fastestSinceReport, mps);
        filter.travelled(track.metresAt(atMs) - before + previous);
    }
}
