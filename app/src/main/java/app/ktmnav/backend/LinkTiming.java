package app.ktmnav.backend;

import java.util.Locale;

/** Measures how long dashboard writes take from queueing to completion, and the BLE connection interval. Thread-safe. */
final class LinkTiming {
    private static final double UNITS_TO_MS = 1.25;
    private static final double SMOOTHING = 0.1;

    private double averageMs = Double.NaN;
    private long worstMs;
    private long writes;
    private double intervalMs = Double.NaN;

    synchronized void displayWriteDone(long tookMs) {
        writes++;
        worstMs = Math.max(worstMs, tookMs);
        averageMs = Double.isNaN(averageMs) ? tookMs : averageMs + SMOOTHING * (tookMs - averageMs);
    }

    synchronized void connectionInterval(int units) {
        intervalMs = units * UNITS_TO_MS;
    }

    synchronized double intervalMs() {
        return intervalMs;
    }

    synchronized long writes() {
        return writes;
    }

    synchronized void reset() {
        averageMs = Double.NaN;
        worstMs = 0;
        writes = 0;
        intervalMs = Double.NaN;
    }

    synchronized String describe() {
        if (Double.isNaN(averageMs)) {
            return null;
        }
        String interval = Double.isNaN(intervalMs) ? "" : String.format(Locale.ROOT, " · BLE %.1f ms", intervalMs);
        return String.format(Locale.ROOT, "%.0f ms (max %d ms)%s", averageMs, worstMs, interval);
    }
}
