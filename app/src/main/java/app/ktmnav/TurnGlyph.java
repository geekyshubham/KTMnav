package app.ktmnav;

import app.ktmnav.backend.RoundaboutGlyph;
import app.ktmnav.backend.TurnIcon;
import java.util.ArrayList;
import java.util.List;

/** Picture of a dashboard turn symbol as plain lines on a 48 x 48 grid; the route is bright, the road around it faint. */
final class TurnGlyph {
    static final float SIZE = 48f;
    static final float STROKE = 4.5f;
    private static final float HEAD = 8.5f;
    private static final float RING = 9f;
    private static final float RING_Y = 23f;

    static final class Shape {
        final float[] points;
        final boolean route;
        final boolean filled;

        Shape(float[] points, boolean route, boolean filled) {
            this.points = points;
            this.route = route;
            this.filled = filled;
        }
    }

    final List<Shape> shapes = new ArrayList<>();
    private final boolean mirrored;

    private TurnGlyph(boolean mirrored) {
        this.mirrored = mirrored;
    }

    static TurnGlyph of(TurnIcon icon) {
        TurnGlyph glyph = new TurnGlyph(icon.name().contains("LEFT"));
        if (RoundaboutGlyph.isRoundabout(icon)) {
            glyph.roundabout(RoundaboutGlyph.sector(icon), RoundaboutGlyph.isLeftHand(icon));
        } else {
            glyph.draw(icon);
        }
        return glyph;
    }

    private void draw(TurnIcon icon) {
        switch (icon) {
            case GO_STRAIGHT:
                arrow(24, 42, 24, 7);
                break;
            case UTURN_RIGHT: case UTURN_LEFT:
                arrow(join(new float[]{14, 42}, arc(23.5f, 17, 9.5f, 180, 360), new float[]{33, 35}));
                break;
            case KEEP_RIGHT: case KEEP_LEFT:
                line(false, bend(24, 36, 24, 24, 12, 24, 12, 8));
                arrow(join(new float[]{24, 42}, bend(24, 36, 24, 23, 35, 23, 35, 10), new float[]{35, 7}));
                break;
            case KEEP_MIDDLE:
                line(false, bend(24, 38, 24, 26, 10, 26, 10, 12));
                line(false, bend(24, 38, 24, 26, 38, 26, 38, 12));
                arrow(24, 42, 24, 7);
                break;
            case LIGHT_RIGHT: case LIGHT_LEFT:
                arrow(join(new float[]{17, 42}, bend(17, 32, 17, 25, 19, 23, 23, 19), new float[]{35, 7}));
                break;
            case QUITE_RIGHT: case QUITE_LEFT:
                arrow(join(new float[]{13, 42}, arc(20, 23, 7, 180, 270), new float[]{40, 16}));
                break;
            case HEAVY_RIGHT: case HEAVY_LEFT:
                arrow(join(new float[]{13, 42}, arc(18, 13, 5, 180, 315), new float[]{38, 31}));
                break;
            case ENTER_HIGHWAY_RIGHT_LANE: case ENTER_HIGHWAY_LEFT_LANE:
                road(33, 42, 33, 32);
                arrow(join(new float[]{13, 42}, bend(13, 38, 13, 26, 33, 28, 33, 14), new float[]{33, 6}));
                break;
            case LEAVE_HIGHWAY_RIGHT_LANE: case LEAVE_HIGHWAY_LEFT_LANE:
                road(15, 26, 15, 6);
                arrow(join(new float[]{15, 42}, bend(15, 36, 15, 28, 18, 26, 22, 23.5f), new float[]{38, 13}));
                break;
            case HIGHWAY_KEEP_RIGHT: case HIGHWAY_KEEP_LEFT:
                lanes();
                arrow(33.5f, 42, 33.5f, 7);
                break;
            case CHANGE_LINE:
                lanes();
                arrow(join(new float[]{14.5f, 42}, bend(14.5f, 36, 14.5f, 24, 33.5f, 26, 33.5f, 14), new float[]{33.5f, 7}));
                break;
            case START:
                fill(true, 24, 6, 38, 40, 24, 33, 10, 40);
                break;
            case HEAD_TO:
                fill(true, arc(24, 38, 5, 0, 360));
                arrow(24, 28, 24, 7);
                break;
            case END:
                fill(true, join(arc(24, 19, 13, 155, 385), new float[]{24, 44}));
                fill(false, arc(24, 19, 5, 0, 360));
                break;
            case FERRY:
                fill(true, 7, 27, 41, 27, 36, 36, 12, 36);
                fill(true, 14, 23, 14, 16, 34, 16, 34, 23);
                line(true, 24, 14, 24, 8);
                line(false, 6, 42, 12, 40, 18, 42, 24, 40, 30, 42, 36, 40, 42, 42);
                break;
            case PASS_STATION:
                line(true, 24, 43, 24, 35);
                line(true, arc(24, 28, 6, 0, 360));
                arrow(24, 21, 24, 6);
                break;
            case UNKNOWN:
                line(true, join(arc(24, 17, 8, 180, 400), new float[]{24, 29}));
                fill(true, arc(24, 38, 3, 0, 360));
                break;
            default:
                for (int x = 12; x <= 36; x += 12) {
                    fill(false, arc(x, 24, 3, 0, 360));
                }
        }
    }

    /** Enters from below; the exit points in the sector's direction, counted anticlockwise in 22.5 degree steps. */
    private void roundabout(int sector, boolean clockwise) {
        double turned = sector * 22.5;
        boolean returns = sector <= 1 || sector >= 15;
        double leaves = sector <= 1 ? 50 : returns ? 310 : turned;
        line(false, arc(24, RING_Y, RING, 0, 360));
        float[] travel = arc(24, RING_Y, RING, 90, clockwise ? 450 - leaves : 90 - leaves);
        double radians = Math.toRadians(90 - turned);
        float[] end = returns ? new float[]{sector <= 1 ? 40 : sector == 15 ? 7 : 11, sector == 16 ? 44 : 42}
                : new float[]{(float) (24 + 21 * Math.cos(radians)), (float) (RING_Y + 21 * Math.sin(radians))};
        arrow(join(new float[]{24, 45}, travel, end));
    }

    private void lanes() {
        for (int y = 40; y >= 8; y -= 12) {
            road(24, y, 24, y - 5);
        }
        road(4, 42, 4, 6);
        road(44, 42, 44, 6);
    }

    private void road(float... points) {
        line(false, points);
    }

    private void arrow(float... points) {
        int n = points.length;
        float tipX = points[n - 2];
        float tipY = points[n - 1];
        double heading = Math.atan2(tipY - points[n - 3], tipX - points[n - 4]);
        double spread = Math.toRadians(138);
        line(true, points);
        line(true, tipX + HEAD * (float) Math.cos(heading + spread), tipY + HEAD * (float) Math.sin(heading + spread), tipX, tipY,
                tipX + HEAD * (float) Math.cos(heading - spread), tipY + HEAD * (float) Math.sin(heading - spread));
    }

    private void line(boolean route, float... points) {
        shapes.add(new Shape(mirror(points), route, false));
    }

    private void fill(boolean route, float... points) {
        shapes.add(new Shape(mirror(points), route, true));
    }

    private float[] mirror(float[] points) {
        for (int i = 0; mirrored && i < points.length; i += 2) {
            points[i] = SIZE - points[i];
        }
        return points;
    }

    private static float[] arc(float cx, float cy, float radius, double fromDegrees, double toDegrees) {
        int steps = Math.max(2, (int) Math.ceil(Math.abs(toDegrees - fromDegrees) / 6));
        float[] points = new float[(steps + 1) * 2];
        for (int i = 0; i <= steps; i++) {
            double angle = Math.toRadians(fromDegrees + (toDegrees - fromDegrees) * i / steps);
            points[i * 2] = (float) (cx + radius * Math.cos(angle));
            points[i * 2 + 1] = (float) (cy + radius * Math.sin(angle));
        }
        return points;
    }

    /** Cubic curve from the first to the last of four points. */
    private static float[] bend(float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3) {
        int steps = 12;
        float[] points = new float[(steps + 1) * 2];
        for (int i = 0; i <= steps; i++) {
            float t = (float) i / steps;
            float u = 1 - t;
            points[i * 2] = u * u * u * x0 + 3 * u * u * t * x1 + 3 * u * t * t * x2 + t * t * t * x3;
            points[i * 2 + 1] = u * u * u * y0 + 3 * u * u * t * y1 + 3 * u * t * t * y2 + t * t * t * y3;
        }
        return points;
    }

    private static float[] join(float[]... parts) {
        int length = 0;
        for (float[] part : parts) {
            length += part.length;
        }
        float[] all = new float[length];
        int at = 0;
        for (float[] part : parts) {
            System.arraycopy(part, 0, all, at, part.length);
            at += part.length;
        }
        return all;
    }
}
