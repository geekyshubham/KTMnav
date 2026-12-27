package app.ktmnav.backend;

import org.junit.Assert;
import org.junit.Test;

public class RoundaboutGlyphTest {

    @Test
    public void testRightHandForExit() {
        // Exit 1 -> sector 4
        Assert.assertEquals(TurnIcon.RAB_SECT_4_RH, RoundaboutGlyph.forExit(1, false));
        // Exit 2 -> sector 8
        Assert.assertEquals(TurnIcon.RAB_SECT_8_RH, RoundaboutGlyph.forExit(2, false));
        // Exit 3 -> sector 12
        Assert.assertEquals(TurnIcon.RAB_SECT_12_RH, RoundaboutGlyph.forExit(3, false));
        // Exit > 3 -> sector 14
        Assert.assertEquals(TurnIcon.RAB_SECT_14_RH, RoundaboutGlyph.forExit(4, false));
        Assert.assertEquals(TurnIcon.RAB_SECT_14_RH, RoundaboutGlyph.forExit(5, false));
        Assert.assertEquals(TurnIcon.RAB_SECT_14_RH, RoundaboutGlyph.forExit(8, false));

        // Exit < 1 defaults to sector 8
        Assert.assertEquals(TurnIcon.RAB_SECT_8_RH, RoundaboutGlyph.forExit(0, false));
        Assert.assertEquals(TurnIcon.RAB_SECT_8_RH, RoundaboutGlyph.forExit(-1, false));
    }

    @Test
    public void testToRightHandConversion() {
        // LH roundabouts map to corresponding RH roundabouts
        Assert.assertEquals(TurnIcon.RAB_SECT_4_RH, RoundaboutGlyph.toRightHand(TurnIcon.RAB_SECT_4_LH));
        Assert.assertEquals(TurnIcon.RAB_SECT_8_RH, RoundaboutGlyph.toRightHand(TurnIcon.RAB_SECT_8_LH));
        Assert.assertEquals(TurnIcon.RAB_SECT_12_RH, RoundaboutGlyph.toRightHand(TurnIcon.RAB_SECT_12_LH));
        Assert.assertEquals(TurnIcon.RAB_SECT_14_RH, RoundaboutGlyph.toRightHand(TurnIcon.RAB_SECT_14_LH));

        // Non-LH icons are returned unchanged
        Assert.assertEquals(TurnIcon.RAB_SECT_4_RH, RoundaboutGlyph.toRightHand(TurnIcon.RAB_SECT_4_RH));
        Assert.assertEquals(TurnIcon.QUITE_LEFT, RoundaboutGlyph.toRightHand(TurnIcon.QUITE_LEFT));
        Assert.assertEquals(TurnIcon.QUITE_RIGHT, RoundaboutGlyph.toRightHand(TurnIcon.QUITE_RIGHT));
        Assert.assertEquals(TurnIcon.GO_STRAIGHT, RoundaboutGlyph.toRightHand(TurnIcon.GO_STRAIGHT));
        Assert.assertNull(RoundaboutGlyph.toRightHand(null));
    }

    @Test
    public void exitsAreCountedFromTheLeftInLeftHandTraffic() {
        Assert.assertEquals("1st exit leaves to the left", TurnIcon.RAB_SECT_12_RH, RoundaboutGlyph.forExit(1, true));
        Assert.assertEquals("2nd exit goes straight on", TurnIcon.RAB_SECT_8_RH, RoundaboutGlyph.forExit(2, true));
        Assert.assertEquals("3rd exit leaves to the right", TurnIcon.RAB_SECT_4_RH, RoundaboutGlyph.forExit(3, true));
        Assert.assertEquals(TurnIcon.RAB_SECT_2_RH, RoundaboutGlyph.forExit(4, true));
    }

    @Test
    public void switchingTheTrafficSideKeepsTheExitDirection() {
        for (TurnIcon icon : TurnIcon.values()) {
            TurnIcon clockwise = RoundaboutGlyph.toLeftHand(icon);
            Assert.assertEquals(RoundaboutGlyph.isRoundabout(icon), RoundaboutGlyph.isLeftHand(clockwise));
            Assert.assertEquals(RoundaboutGlyph.sector(icon), RoundaboutGlyph.sector(clockwise));
        }
        Assert.assertEquals(TurnIcon.QUITE_LEFT, RoundaboutGlyph.toLeftHand(TurnIcon.QUITE_LEFT));
    }
}
