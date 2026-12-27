package app.ktmnav.backend;

/** Recent speed samples turned into an odometer that can be read at any nearby moment. */
final class SpeedTrack {
    private static final int CAPACITY = 32;

    private final long[] at = new long[CAPACITY];
    private final double[] mps = new double[CAPACITY];
    private final double[] odometer = new double[CAPACITY];
    private int size;

    boolean isEmpty() {
        return size == 0;
    }

    void clear() {
        size = 0;
    }

    boolean add(long atMs, double speedMps) {
        double speed = Math.max(0.0, speedMps);
        double travelled = 0.0;
        if (size > 0) {
            int last = size - 1;
            if (atMs <= at[last]) {
                return false;
            }
            travelled = odometer[last] + (mps[last] + speed) / 2.0 * (atMs - at[last]) / 1000.0;
        }
        if (size == CAPACITY) {
            System.arraycopy(at, 1, at, 0, CAPACITY - 1);
            System.arraycopy(mps, 1, mps, 0, CAPACITY - 1);
            System.arraycopy(odometer, 1, odometer, 0, CAPACITY - 1);
            size--;
        }
        at[size] = atMs;
        mps[size] = speed;
        odometer[size] = travelled;
        size++;
        return true;
    }

    double latestSpeed() {
        return size == 0 ? 0.0 : mps[size - 1];
    }

    double metresAt(long atMs) {
        if (size == 0) {
            return 0.0;
        }
        if (atMs <= at[0]) {
            return odometer[0] - mps[0] * (at[0] - atMs) / 1000.0;
        }
        int last = size - 1;
        if (atMs >= at[last]) {
            return odometer[last] + mps[last] * (atMs - at[last]) / 1000.0;
        }
        int i = last - 1;
        while (at[i] > atMs) {
            i--;
        }
        double elapsed = (atMs - at[i]) / 1000.0;
        double span = (at[i + 1] - at[i]) / 1000.0;
        double acceleration = (mps[i + 1] - mps[i]) / span;
        return odometer[i] + mps[i] * elapsed + acceleration * elapsed * elapsed / 2.0;
    }
}
