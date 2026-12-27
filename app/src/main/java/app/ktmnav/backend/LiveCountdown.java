package app.ktmnav.backend;

import java.util.Locale;
import java.util.Objects;

/** Turns reported distance texts into a continuously counting-down text in the same units. Thread-safe. */
public final class LiveCountdown {
    static final long MIN_TICK_MS = 200L;
    static final long MAX_TICK_MS = 1_000L;
    static final double COARSE_STEP_M = 200.0;

    private final LiveDistance distance = new LiveDistance();
    private boolean enabled = true;
    private String sourceText;
    private String maneuver;
    private DistanceText source;
    private double stepMetres;
    private double finestStep = Double.MAX_VALUE;
    private boolean decimalsSeen;
    private char decimalSeparator = '.';
    private DistanceText.Unit smallImperial = "GB".equals(Locale.getDefault().getCountry())
            ? DistanceText.Unit.YARD : DistanceText.Unit.FOOT;

    public synchronized void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public synchronized boolean isEnabled() {
        return enabled;
    }

    public synchronized void reset() {
        distance.reset();
        sourceText = null;
        maneuver = null;
        source = null;
        finestStep = Double.MAX_VALUE;
    }

    /** What was learned about the navigation app's rounding and delay, for the next ride. */
    public synchronized String learned() {
        return distance.filter().learned();
    }

    public synchronized void restore(String learned) {
        reset();
        distance.filter().restore(learned);
    }

    public synchronized void speed(double mps, long atMs) {
        distance.fix(mps, atMs);
    }

    /** Takes what the navigation app shows and when it posted it (elapsed realtime); returns the text to display now. */
    public synchronized String report(String text, String maneuverKey, long postedAtMs, long nowMs) {
        sourceText = text;
        DistanceText parsed = DistanceText.parse(text);
        if (parsed == null) {
            distance.reset();
            source = null;
            maneuver = maneuverKey;
            return text;
        }
        boolean changed = source == null || !Objects.equals(maneuver, maneuverKey);
        source = parsed;
        maneuver = maneuverKey;
        decimalsSeen |= parsed.decimals > 0;
        if (parsed.decimals > 0) {
            decimalSeparator = parsed.decimalSeparator;
        }
        if (!parsed.unit.isLarge() && !parsed.unit.isMetric()) {
            smallImperial = parsed.unit;
        }
        double ownStep = stepOf(parsed, decimalsSeen) * parsed.unit.metres;
        stepMetres = Math.min(ownStep, changed || parsed.unit.isLarge() ? Double.MAX_VALUE : finestStep);
        boolean restarted = distance.report(parsed.metres(), stepMetres, changed, postedAtMs);
        finestStep = parsed.unit.isLarge() ? Double.MAX_VALUE : restarted ? ownStep : Math.min(finestStep, ownStep);
        return text(nowMs);
    }

    public synchronized String text(long nowMs) {
        if (!isLive()) {
            return sourceText;
        }
        return format(distance.estimate(nowMs));
    }

    /** Metres left now, or -1 when the source gave no usable distance. */
    public synchronized int metres(long nowMs) {
        if (source == null) {
            return -1;
        }
        return (int) Math.round(isLive() ? distance.estimate(nowMs) : source.metres());
    }

    /** Delay until the displayed text is due to change, or -1 when only new data can change it. */
    public synchronized long nextChangeMs(long nowMs) {
        if (!isLive() || distance.speedMps() < LiveDistance.STATIONARY_MPS) {
            return -1L;
        }
        double left = distance.estimate(nowMs);
        if (left <= 0.0) {
            return -1L;
        }
        double grain = grain(left);
        double boundary = (Math.round(left / grain) - 0.5) * grain;
        double ms = Math.max(0.0, left - boundary) / distance.speedMps() * 1000.0;
        return Math.max(MIN_TICK_MS, Math.min(MAX_TICK_MS, (long) Math.ceil(ms)));
    }

    synchronized String describe() {
        return String.format(Locale.ROOT, "rounding %.2f, report delay %.1f s",
                distance.filter().rounding(), distance.filter().delaySeconds());
    }

    private boolean isLive() {
        return enabled && source != null && distance.hasSpeed() && stepMetres <= COARSE_STEP_M;
    }

    static double stepOf(DistanceText d, boolean decimalsSeen) {
        if (d.decimals > 0) {
            return Math.pow(10, -d.decimals);
        }
        if (d.unit.isLarge()) {
            return d.value < 10 && decimalsSeen ? 0.1 : 1.0;
        }
        long whole = Math.round(d.value);
        return whole % 50 == 0 ? 50 : whole % 10 == 0 ? 10 : whole % 5 == 0 ? 5 : 1;
    }

    private DistanceText.Unit displayUnit(double metres) {
        if (source.unit.isMetric()) {
            return metres >= (isRough() ? 975.0 : 995.0) ? DistanceText.Unit.KILOMETRE : DistanceText.Unit.METRE;
        }
        boolean miles = source.unit == DistanceText.Unit.MILE && metres >= 0.095 * DistanceText.Unit.MILE.metres;
        return miles ? DistanceText.Unit.MILE : smallImperial;
    }

    private double grain(double metres) {
        DistanceText.Unit unit = displayUnit(metres);
        double inUnit = metres / unit.metres;
        double grain;
        switch (unit) {
            case KILOMETRE: case MILE: grain = 0.1; break;
            case FOOT: grain = isRough() || inUnit >= 500 ? 50 : inUnit >= 100 ? 20 : 10; break;
            default: grain = inUnit < 100 ? 5 : isRough() ? 50 : 10;
        }
        return grain * unit.metres;
    }

    private boolean isRough() {
        return stepMetres >= 100.0;
    }

    private String format(double metres) {
        DistanceText.Unit unit = displayUnit(metres);
        long steps = Math.round(metres / grain(metres));
        if (unit.isLarge()) {
            return steps / 10 + String.valueOf(decimalSeparator) + steps % 10 + " " + unit.symbol;
        }
        return Math.round(steps * grain(metres) / unit.metres) + " " + unit.symbol;
    }
}
