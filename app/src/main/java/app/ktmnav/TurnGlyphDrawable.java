package app.ktmnav;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import app.ktmnav.backend.TurnIcon;

/** Draws a TurnGlyph scaled to its bounds. */
final class TurnGlyphDrawable extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TurnGlyph glyph;
    private final Path[] paths;
    private final int routeColor;
    private final int roadColor;
    private final int size;

    TurnGlyphDrawable(TurnIcon icon, int routeColor, int roadColor, int size) {
        this.glyph = TurnGlyph.of(icon);
        this.routeColor = routeColor;
        this.roadColor = roadColor;
        this.size = size;
        paths = new Path[glyph.shapes.size()];
        for (int i = 0; i < paths.length; i++) {
            paths[i] = path(glyph.shapes.get(i));
        }
        paint.setStrokeWidth(TurnGlyph.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    private static Path path(TurnGlyph.Shape shape) {
        Path path = new Path();
        path.moveTo(shape.points[0], shape.points[1]);
        for (int i = 2; i < shape.points.length; i += 2) {
            path.lineTo(shape.points[i], shape.points[i + 1]);
        }
        if (shape.filled) {
            path.close();
        }
        return path;
    }

    @Override
    public void draw(Canvas canvas) {
        Rect b = getBounds();
        float scale = Math.min(b.width(), b.height()) / TurnGlyph.SIZE;
        canvas.save();
        canvas.translate(b.exactCenterX(), b.exactCenterY());
        canvas.scale(scale, scale);
        canvas.translate(-TurnGlyph.SIZE / 2, -TurnGlyph.SIZE / 2);
        for (int i = 0; i < paths.length; i++) {
            TurnGlyph.Shape shape = glyph.shapes.get(i);
            paint.setColor(shape.route ? routeColor : roadColor);
            paint.setStyle(shape.filled ? Paint.Style.FILL : Paint.Style.STROKE);
            canvas.drawPath(paths[i], paint);
        }
        canvas.restore();
    }

    @Override
    public int getIntrinsicWidth() {
        return size;
    }

    @Override
    public int getIntrinsicHeight() {
        return size;
    }

    @Override
    public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter filter) {
        paint.setColorFilter(filter);
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
