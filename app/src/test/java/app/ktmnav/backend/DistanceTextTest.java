package app.ktmnav.backend;

import org.junit.Assert;
import org.junit.Test;

public class DistanceTextTest {

    private static void check(String text, double metres, DistanceText.Unit unit, int decimals) {
        DistanceText d = DistanceText.parse(text);
        Assert.assertNotNull(text, d);
        Assert.assertEquals(text, metres, d.metres(), 0.01);
        Assert.assertEquals(text, unit, d.unit);
        Assert.assertEquals(text, decimals, d.decimals);
    }

    @Test
    public void readsNumberUnitAndPrecision() {
        check("250 m", 250, DistanceText.Unit.METRE, 0);
        check(" 1.2 km ", 1200, DistanceText.Unit.KILOMETRE, 1);
        check("1,2 km", 1200, DistanceText.Unit.KILOMETRE, 1);
        check("1.500 m", 1500, DistanceText.Unit.METRE, 0);
        check("1,200 ft", 365.76, DistanceText.Unit.FOOT, 0);
        check("0.3 mi", 482.8, DistanceText.Unit.MILE, 1);
        check("200 मी", 200, DistanceText.Unit.METRE, 0);
        check("1.2 किमी", 1200, DistanceText.Unit.KILOMETRE, 1);
        check("300 м", 300, DistanceText.Unit.METRE, 0);
    }

    @Test
    public void wholeTextOnlyUnlessSearching() {
        Assert.assertNull(DistanceText.parse("Turn left onto MG Road"));
        Assert.assertNull(DistanceText.parse("In 250 m turn left"));
        Assert.assertNull(DistanceText.parse("5 min"));
        Assert.assertNull(DistanceText.parse("250 m · Turn left"));
        Assert.assertNull(DistanceText.parse(null));
        Assert.assertEquals(250, DistanceText.find("In 250 m turn left").metres(), 0.01);
        Assert.assertEquals("In  turn left", DistanceText.withoutDistances("In 250 m turn left"));
    }
}
