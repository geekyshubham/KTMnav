package app.ktmnav.backend;

import org.junit.Assert;
import org.junit.Test;

public class GoogleMapsTextsTest {

    private static void check(NavUpdate u, String distance, String road, String eta, String remaining) {
        Assert.assertNotNull(u);
        Assert.assertEquals(distance, u.getDistanceText());
        Assert.assertEquals(road, u.getRoadText());
        Assert.assertEquals(eta, u.getEtaText());
        Assert.assertEquals(remaining, u.getRemainingDistanceText());
    }

    @Test
    public void classicLayout() {
        check(GoogleMapsTexts.read("200 m", "Turn left onto Lake Road", "12 min · 5.2 km · 14:12", null),
                "200 m", "Turn left onto Lake Road", "14:12", "5.2 km");
        check(GoogleMapsTexts.read("1.2\u00A0km", "Lake Road", "2:12 pm · 5,2 km", null, "Lake Road"),
                "1.2 km", "Lake Road", "14:12", "5,2 km");
    }

    @Test
    public void liveUpdatesLayoutKeepsTheInstructionOutOfTheDistanceField() {
        check(GoogleMapsTexts.read("Nach Westen Richtung Seestraße starten", null, "Ankunft um 19:11", "150 m"),
                "150 m", "Nach Westen Richtung Seestraße starten", "19:11", null);
        check(GoogleMapsTexts.read("Turn left onto Lake Road", "350 m", "Arrive 19:58", null),
                "350 m", "Turn left onto Lake Road", "19:58", null);
        check(GoogleMapsTexts.read("Turn left onto Lake Road", null, "Arrive 19:58", "8 min"),
                null, "Turn left onto Lake Road", "19:58", null);
    }

    @Test
    public void distanceAndInstructionInOneField() {
        check(GoogleMapsTexts.read("200 m · Turn left", "Lake Road", null, null), "200 m", "Turn left", null, null);
        check(GoogleMapsTexts.read("In 200 m, turn left", null, null, null), "200 m", "Turn left", null, null);
        check(GoogleMapsTexts.read("Continue on Route 5 M", null, null, null), null, "Continue on Route 5 M", null, null);
    }

    @Test
    public void tripSummaryIsNeverTakenForTheNextTurn() {
        check(GoogleMapsTexts.read("Turn right", "12 min · 5.2 km · 14:12", null, null), null, "Turn right", "14:12", "5.2 km");
        check(GoogleMapsTexts.read("Rerouting…", null, null, null), null, "Rerouting…", null, null);
        Assert.assertNull(GoogleMapsTexts.read(null, " ", "14:12", null));
        Assert.assertNull(GoogleMapsTexts.read("5.2 km · 14:12", null, null, null));
    }

    @Test
    public void maneuverKeyIgnoresTheCountingDistance() {
        NavUpdate far = new NavUpdate("200 m", "In 200 m, turn left", null, null, TurnIcon.QUITE_LEFT, null);
        NavUpdate near = new NavUpdate("50 m", "In 50 m, turn left", null, null, TurnIcon.QUITE_LEFT, null);
        Assert.assertEquals(far.maneuverKey(), near.maneuverKey());
        Assert.assertNotEquals(far.maneuverKey(), far.withArrow(TurnIcon.QUITE_RIGHT, null).maneuverKey());
        Assert.assertSame(far, far.withDistance("200 m"));
    }
}
