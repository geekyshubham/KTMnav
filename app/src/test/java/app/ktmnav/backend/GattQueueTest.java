package app.ktmnav.backend;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.Assert;
import org.junit.Test;

public class GattQueueTest {

    private final GattQueue queue = new GattQueue();

    private static GattQueue.Op op(GattQueue.Rank rank, String label, UUID key, int attempts) {
        return new GattQueue.Op(rank, key, true, false, 1000, 10, attempts, label, () -> { });
    }

    private void add(GattQueue.Rank rank, String label, UUID key) {
        queue.add(op(rank, label, key, 1), 0);
    }

    private List<String> drain() {
        List<String> order = new ArrayList<>();
        for (GattQueue.Op op = queue.startNext(); op != null; op = queue.startNext()) {
            order.add(op.label);
            queue.finishCurrent();
        }
        return order;
    }

    @Test
    public void guidanceOvertakesQueuedTelemetryButNotTheSession() {
        add(GattQueue.Rank.BACKGROUND, "rssi", null);
        add(GattQueue.Rank.BACKGROUND, "value 1", null);
        add(GattQueue.Rank.DETAIL, "eta", BccuProtocol.ETA);
        add(GattQueue.Rank.GUIDANCE, "arrow", BccuProtocol.TURN_ICON);
        add(GattQueue.Rank.GUIDANCE, "distance", BccuProtocol.TURN_DISTANCE);
        add(GattQueue.Rank.SESSION, "auth", null);
        Assert.assertEquals(Arrays.asList("auth", "arrow", "distance", "eta", "rssi", "value 1"), drain());
    }

    @Test
    public void onlyOneOperationRunsAtATime() {
        add(GattQueue.Rank.BACKGROUND, "read", null);
        add(GattQueue.Rank.GUIDANCE, "arrow", BccuProtocol.TURN_ICON);
        Assert.assertEquals("arrow", queue.startNext().label);
        Assert.assertNull(queue.startNext());
        queue.finishCurrent();
        Assert.assertEquals("read", queue.startNext().label);
    }

    @Test
    public void newerContentTakesTheWaitingPlaceInsteadOfTheBackOfTheQueue() {
        add(GattQueue.Rank.GUIDANCE, "distance old", BccuProtocol.TURN_DISTANCE);
        add(GattQueue.Rank.GUIDANCE, "road", BccuProtocol.TURN_ROAD);
        add(GattQueue.Rank.GUIDANCE, "distance new", BccuProtocol.TURN_DISTANCE);
        Assert.assertEquals(2, queue.size());
        Assert.assertEquals(Arrays.asList("distance new", "road"), drain());
    }

    @Test
    public void aBusyWriteIsRetriedUntilAttemptsRunOut() {
        queue.add(op(GattQueue.Rank.GUIDANCE, "distance", BccuProtocol.TURN_DISTANCE, 3), 0);
        GattQueue.Op running = queue.startNext();
        Assert.assertSame(running, queue.retryCurrent());
        Assert.assertSame(running, queue.retryCurrent());
        Assert.assertNull(queue.retryCurrent());
    }

    @Test
    public void aBusyWriteGivesWayWhenNewerContentWaits() {
        queue.add(op(GattQueue.Rank.GUIDANCE, "distance old", BccuProtocol.TURN_DISTANCE, 8), 0);
        queue.startNext();
        queue.add(op(GattQueue.Rank.GUIDANCE, "distance new", BccuProtocol.TURN_DISTANCE, 8), 5);
        Assert.assertNull(queue.retryCurrent());
        queue.finishCurrent();
        Assert.assertEquals("distance new", queue.startNext().label);
    }

    @Test
    public void clearDropsEverything() {
        add(GattQueue.Rank.GUIDANCE, "arrow", BccuProtocol.TURN_ICON);
        queue.startNext();
        add(GattQueue.Rank.GUIDANCE, "distance", BccuProtocol.TURN_DISTANCE);
        queue.clear();
        Assert.assertNull(queue.current());
        Assert.assertNull(queue.startNext());
    }
}
