package app.ktmnav.backend;

import org.junit.Assert;
import org.junit.Test;

public class LiveCountdownTest {

    private static final String TURN = "MG Road|QUITE_LEFT";

    private static LiveCountdown riding(double mps) {
        LiveCountdown c = new LiveCountdown();
        c.speed(mps, 0);
        c.speed(mps, 1000);
        return c;
    }

    private static void keepRiding(LiveCountdown c, double mps, long from, long to) {
        for (long t = from; t <= to; t += 1000) {
            c.speed(mps, t);
        }
    }

    @Test
    public void countsDownBetweenReports() {
        LiveCountdown c = riding(10);
        c.report("300 m", TURN, 1000, 1000);
        int start = c.metres(1000);
        Assert.assertTrue("a report is about a second old when it arrives", start <= 300 && start >= 280);
        keepRiding(c, 10, 2000, 9000);
        Assert.assertEquals(start - 80, c.metres(9000), 1);
        Assert.assertTrue(c.text(9000).endsWith("0 m"));
    }

    @Test
    public void usesFiveMetreStepsCloseToTheTurn() {
        LiveCountdown c = riding(10);
        c.report("80 m", TURN, 1000, 1000);
        java.util.Set<String> seen = new java.util.LinkedHashSet<>();
        for (long t = 1000; t <= 6000; t += 100) {
            if (t % 1000 == 0) {
                c.speed(10, t);
            }
            seen.add(c.text(t));
        }
        Assert.assertTrue(seen.toString(), seen.containsAll(java.util.Arrays.asList("60 m", "55 m", "50 m", "45 m", "40 m", "35 m")));
    }

    @Test
    public void announcesWhenTheNextChangeIsDue() {
        LiveCountdown c = riding(10);
        c.report("80 m", TURN, 1000, 1000);
        String before = c.text(1000);
        long wait = c.nextChangeMs(1000);
        Assert.assertTrue(wait >= LiveCountdown.MIN_TICK_MS && wait <= LiveCountdown.MAX_TICK_MS);
        Assert.assertNotEquals(before, c.text(1000 + wait + 1));
    }

    @Test
    public void withoutAnySpeedTheSourceTextIsShownUnchanged() {
        LiveCountdown c = new LiveCountdown();
        Assert.assertEquals("437 m", c.report("437 m", TURN, 0, 0));
        Assert.assertEquals("437 m", c.text(5000));
        Assert.assertEquals(-1, c.nextChangeMs(5000));
        Assert.assertEquals("Rerouting", c.report("Rerouting", TURN, 6000, 6000));
        Assert.assertNull(c.report(null, TURN, 7000, 7000));
    }

    @Test
    public void learnsSpeedFromReportsWhenThereIsNoGps() {
        LiveCountdown c = new LiveCountdown();
        c.report("200 m", TURN, 0, 0);
        c.report("190 m", TURN, 700, 700);
        Assert.assertEquals("one crossing gives no speed yet", "190 m", c.text(700));
        c.report("180 m", TURN, 1700, 1700);
        int start = c.metres(1700);
        Assert.assertTrue(c.metres(2300) < start);
        Assert.assertEquals("stays within about one step of the app without GPS", c.metres(4000), c.metres(60_000));
        Assert.assertTrue(c.metres(60_000) >= 165);
    }

    @Test
    public void standingStillHoldsTheValue() {
        LiveCountdown c = riding(10);
        c.report("300 m", TURN, 1000, 1000);
        keepRiding(c, 0, 2000, 4000);
        String held = c.text(4000);
        keepRiding(c, 0, 5000, 30_000);
        Assert.assertEquals(held, c.text(30_000));
        Assert.assertEquals(-1, c.nextChangeMs(30_000));
    }

    @Test
    public void neverCountsUpWithinOneManeuver() {
        LiveCountdown c = riding(15);
        c.report("250 m", TURN, 1000, 1000);
        keepRiding(c, 15, 2000, 6000);
        int before = c.metres(6000);
        c.report("200 m", TURN, 6000, 6000);
        Assert.assertTrue(c.metres(6000) <= before);
    }

    @Test
    public void stopsRunningAheadWhenTheAppReportsNothingNew() {
        LiveCountdown c = riding(10);
        c.report("300 m", TURN, 1000, 1000);
        keepRiding(c, 10, 2000, 60_000);
        Assert.assertEquals("300 m minus one rounding step minus 5 s of travel", 200, c.metres(60_000));
    }

    @Test
    public void aMuchLowerReportWinsImmediately() {
        LiveCountdown c = riding(10);
        c.report("300 m", TURN, 1000, 1000);
        c.report("120 m", TURN, 3000, 3000);
        Assert.assertTrue(c.metres(3000) <= 130);
    }

    @Test
    public void nextManeuverStartsFresh() {
        LiveCountdown c = riding(10);
        c.report("10 m", TURN, 1000, 1000);
        keepRiding(c, 10, 2000, 4000);
        Assert.assertEquals("0 m", c.text(4000));
        c.report("600 m", "Ring Road|QUITE_RIGHT", 4000, 4000);
        Assert.assertEquals(590, c.metres(4000), 12);
        c.report("900 m", "Ring Road|QUITE_RIGHT", 5000, 5000);
        Assert.assertEquals("a reroute on the same road may count up again", 890, c.metres(5000), 12);
    }

    @Test
    public void keepsUnitsAndDecimalSeparatorOfTheSource() {
        LiveCountdown c = riding(20);
        Assert.assertEquals("1,3 km", c.report("1,3 km", TURN, 1000, 1000));
        keepRiding(c, 20, 2000, 12_000);
        Assert.assertEquals("1,1 km", c.text(12_000));

        LiveCountdown us = riding(20);
        us.report("0.3 mi", TURN, 1000, 1000);
        keepRiding(us, 20, 2000, 9000);
        Assert.assertEquals("0.2 mi", us.text(9000));
        us.report("500 ft", TURN, 17_000, 17_000);
        Assert.assertTrue(us.text(17_000), us.text(17_000).matches("\\d+ ft"));
    }

    @Test
    public void wholeKilometresAreNotCountedDown() {
        LiveCountdown c = riding(30);
        c.report("12 km", TURN, 1000, 1000);
        keepRiding(c, 30, 2000, 20_000);
        Assert.assertEquals("12 km", c.text(20_000));
    }

    @Test
    public void lostGpsStopsWithinAboutOneStep() {
        LiveCountdown c = riding(20);
        c.report("300 m", TURN, 1000, 1000);
        Assert.assertTrue(c.metres(20_000) >= 260);
        Assert.assertTrue(c.metres(20_000) < 290);
    }

    @Test
    public void canBeSwitchedOff() {
        LiveCountdown c = riding(10);
        c.setEnabled(false);
        c.report("300 m", TURN, 1000, 1000);
        Assert.assertEquals("300 m", c.text(9000));
        Assert.assertEquals(-1, c.nextChangeMs(9000));
    }

    @Test
    public void learnsHowLateTheAppReports() {
        LiveCountdown c = new LiveCountdown();
        long now = 0;
        for (int turn = 0; turn < 12; turn++) {
            double left = 800;
            double shown = -1;
            java.util.ArrayDeque<double[]> late = new java.util.ArrayDeque<>();
            while (left > 0) {
                double v = Math.min(turn % 2 == 0 ? 20 : 12, Math.sqrt(25 + 4 * Math.max(0, left)));
                left -= v * 0.1;
                now += 100;
                if (now % 1000 == 0) {
                    c.speed(v, now);
                }
                double step = left >= 300 ? 50 : 10;
                double value = Math.rint(Math.max(0, left) / step) * step;
                if (value != shown) {
                    shown = value;
                    late.add(new double[]{now + 2500, value});
                }
                while (!late.isEmpty() && late.peek()[0] <= now) {
                    c.report(Math.round(late.poll()[1]) + " m", "turn " + turn, now, now);
                }
            }
        }
        String learned = c.describe();
        double delay = Double.parseDouble(learned.replaceAll(".*delay ([0-9.]+) s.*", "$1"));
        Assert.assertEquals(learned, 2.5, delay, 0.7);
    }

    @Test
    public void whatWasLearnedSurvivesARestart() {
        LiveCountdown c = new LiveCountdown();
        c.restore("0.9000;2.5000;0.000100;0.000100");
        Assert.assertEquals("rounding 0.90, report delay 2.5 s", c.describe());
        LiveCountdown next = new LiveCountdown();
        next.restore(c.learned());
        Assert.assertEquals(c.describe(), next.describe());
    }

    @Test
    public void damagedLearningStartsFromScratch() {
        String fresh = new LiveCountdown().describe();
        for (String bad : new String[]{null, "", "1;2", "a;b;c;d", "7;1;0;0", "0.5;99;0;0", "NaN;1;0;0", "0.5;1;-1;0"}) {
            LiveCountdown c = new LiveCountdown();
            c.restore(bad);
            Assert.assertEquals(String.valueOf(bad), fresh, c.describe());
        }
    }
}
