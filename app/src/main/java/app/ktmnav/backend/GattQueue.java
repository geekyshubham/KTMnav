package app.ktmnav.backend;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Orders GATT operations so rider-visible writes overtake telemetry, first in first out within a rank. Thread-safe. */
final class GattQueue {

    enum Rank { SESSION, GUIDANCE, DETAIL, BACKGROUND }

    static final class Op {
        final Rank rank;
        final UUID coalesceKey;
        final Runnable action;
        final boolean write;
        /** Control ops count towards link teardown on timeout; display writes do not. */
        final boolean control;
        final long timeoutMs;
        final long retryDelayMs;
        final String label;
        int attemptsLeft;
        long queuedAtMs;

        Op(Rank rank, UUID coalesceKey, boolean write, boolean control, long timeoutMs, long retryDelayMs, int attempts,
           String label, Runnable action) {
            this.rank = rank;
            this.coalesceKey = coalesceKey;
            this.action = action;
            this.write = write;
            this.control = control;
            this.timeoutMs = timeoutMs;
            this.retryDelayMs = retryDelayMs;
            this.attemptsLeft = Math.max(1, attempts);
            this.label = label;
        }
    }

    private final List<ArrayDeque<Op>> waiting = new ArrayList<>();
    private Op current;

    GattQueue() {
        for (int i = 0; i < Rank.values().length; i++) {
            waiting.add(new ArrayDeque<>());
        }
    }

    /** Queues the op; a waiting op with the same key is replaced where it stands so it keeps its turn. */
    synchronized void add(Op op, long nowMs) {
        op.queuedAtMs = nowMs;
        ArrayDeque<Op> queue = waiting.get(op.rank.ordinal());
        if (op.coalesceKey == null || !hasWaiting(op.coalesceKey)) {
            queue.addLast(op);
            return;
        }
        List<Op> kept = new ArrayList<>(queue);
        queue.clear();
        for (Op other : kept) {
            if (op.coalesceKey.equals(other.coalesceKey)) {
                op.queuedAtMs = other.queuedAtMs;
                queue.addLast(op);
            } else {
                queue.addLast(other);
            }
        }
    }

    /** Makes the most urgent waiting op current, or returns null while another one is still running. */
    synchronized Op startNext() {
        if (current != null) {
            return null;
        }
        for (ArrayDeque<Op> queue : waiting) {
            Op op = queue.pollFirst();
            if (op != null) {
                current = op;
                return op;
            }
        }
        return null;
    }

    synchronized Op current() {
        return current;
    }

    synchronized Op finishCurrent() {
        Op done = current;
        current = null;
        return done;
    }

    /** Uses up one attempt of the current op; null when it has none left or newer content already waits. */
    synchronized Op retryCurrent() {
        if (current == null || current.attemptsLeft <= 1 || (current.coalesceKey != null && hasWaiting(current.coalesceKey))) {
            return null;
        }
        current.attemptsLeft--;
        return current;
    }

    synchronized void clear() {
        for (ArrayDeque<Op> queue : waiting) {
            queue.clear();
        }
        current = null;
    }

    synchronized int size() {
        int n = 0;
        for (ArrayDeque<Op> queue : waiting) {
            n += queue.size();
        }
        return n;
    }

    private boolean hasWaiting(UUID key) {
        for (ArrayDeque<Op> queue : waiting) {
            for (Op op : queue) {
                if (key.equals(op.coalesceKey)) {
                    return true;
                }
            }
        }
        return false;
    }
}
