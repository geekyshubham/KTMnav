package app.ktmnav.backend;

import android.content.Context;
import android.os.PowerManager;
import android.os.SystemClock;

/** Keeps the CPU awake while a route is counting down on the dashboard; expires by itself if guidance goes quiet. */
final class GuidanceWakeLock {
    private static final long HOLD_MS = 60_000L;
    private static final long RENEW_AFTER_MS = 20_000L;

    private final PowerManager.WakeLock lock;
    private long acquiredAtMs;

    GuidanceWakeLock(Context context) {
        PowerManager power = context.getSystemService(PowerManager.class);
        lock = power != null ? power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ktmnav:guidance") : null;
        if (lock != null) {
            lock.setReferenceCounted(false);
        }
    }

    void extend() {
        long now = SystemClock.elapsedRealtime();
        if (lock != null && (!lock.isHeld() || now - acquiredAtMs >= RENEW_AFTER_MS)) {
            lock.acquire(HOLD_MS);
            acquiredAtMs = now;
        }
    }

    void release() {
        if (lock != null && lock.isHeld()) {
            lock.release();
        }
    }
}
