package app.ktmnav;

import app.ktmnav.backend.TurnIcon;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import org.junit.Assert;
import org.junit.Test;

public class TurnGlyphTest {

    private static String signature(TurnIcon icon) {
        StringBuilder s = new StringBuilder();
        for (TurnGlyph.Shape shape : TurnGlyph.of(icon).shapes) {
            s.append(shape.route).append(shape.filled).append(Arrays.toString(shape.points));
        }
        return s.toString();
    }

    private static float tipX(TurnIcon icon) {
        TurnGlyph glyph = TurnGlyph.of(icon);
        return glyph.shapes.get(glyph.shapes.size() - 1).points[2];
    }

    @Test
    public void everySymbolHasItsOwnPictureInsideTheGrid() {
        Map<String, TurnIcon> seen = new HashMap<>();
        for (TurnIcon icon : TurnIcon.values()) {
            Assert.assertNull(icon + " looks like another symbol", seen.put(signature(icon), icon));
            for (TurnGlyph.Shape shape : TurnGlyph.of(icon).shapes) {
                Assert.assertTrue(icon.name(), shape.points.length >= 4 && shape.points.length % 2 == 0);
                for (float v : shape.points) {
                    Assert.assertTrue(icon + " leaves the grid at " + v, v >= 0 && v <= TurnGlyph.SIZE);
                }
            }
        }
    }

    @Test
    public void leftSymbolsMirrorTheirRightCounterpart() {
        for (TurnIcon left : TurnIcon.values()) {
            if (left.name().contains("LEFT")) {
                TurnIcon right = TurnIcon.valueOf(left.name().replace("LEFT", "RIGHT"));
                Assert.assertEquals(left.name(), TurnGlyph.SIZE - tipX(right), tipX(left), 0.01f);
                Assert.assertTrue(left.name(), tipX(left) < TurnGlyph.SIZE / 2);
            }
        }
    }

    @Test
    public void roundaboutArrowsPointToTheirExit() {
        for (String side : new String[]{"_RH", "_LH"}) {
            Assert.assertTrue(tipX(TurnIcon.valueOf("RAB_SECT_4" + side)) > 40);
            Assert.assertEquals(24, tipX(TurnIcon.valueOf("RAB_SECT_8" + side)), 0.01f);
            Assert.assertTrue(tipX(TurnIcon.valueOf("RAB_SECT_12" + side)) < 8);
        }
    }

    @Test
    public void everySymbolHasAReadableName() {
        for (TurnIcon icon : TurnIcon.values()) {
            Assert.assertEquals(icon, TurnNames.parse(icon.name()));
            Assert.assertFalse(icon.name(), TurnNames.english(icon).contains("_"));
        }
        Assert.assertEquals(TurnIcon.UNDEFINED, TurnNames.parse("IDLE"));
        Assert.assertEquals(TurnIcon.UNDEFINED, TurnNames.parse(null));
    }
}
