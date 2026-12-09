package com.motopulse.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import androidx.core.content.ContextCompat;

import com.motopulse.app.R;
import com.motopulse.app.data.TrackPoint;
import com.motopulse.app.domain.RoutePoints;
import com.motopulse.app.util.Constants;

import java.util.Collections;
import java.util.List;

public final class TripRouteThumbnail extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path line = new Path();
    private List<TrackPoint> points = Collections.emptyList();

    public TripRouteThumbnail(Context context, AttributeSet attributes) {
        super(context, attributes);
        paint.setColor(ContextCompat.getColor(context, R.color.colorAccent));
        paint.setStrokeWidth(getResources().getDimension(R.dimen.trip_thumbnail_line_width));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    void show(List<TrackPoint> route) {
        points = RoutePoints.thin(route, Constants.ROUTE_RENDER_TARGET_POINTS);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float padding = getResources().getDimension(R.dimen.space_sm);
        if (points.size() < 2) {
            canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, paint.getStrokeWidth(), paint);
            return;
        }
        TrackPoint first = points.get(0);
        double minLat = first.lat;
        double maxLat = first.lat;
        double minLng = first.lng;
        double maxLng = first.lng;
        for (TrackPoint point : points) {
            minLat = Math.min(minLat, point.lat);
            maxLat = Math.max(maxLat, point.lat);
            minLng = Math.min(minLng, point.lng);
            maxLng = Math.max(maxLng, point.lng);
        }
        double latScale = maxLat == minLat ? Double.POSITIVE_INFINITY
                : (getHeight() - padding * 2) / (maxLat - minLat);
        double lngScale = maxLng == minLng ? Double.POSITIVE_INFINITY
                : (getWidth() - padding * 2) / (maxLng - minLng);
        double scale = Math.min(latScale, lngScale);
        if (!Double.isFinite(scale)) {
            return;
        }
        double centerLat = (minLat + maxLat) / 2;
        double centerLng = (minLng + maxLng) / 2;
        int segment = -1;
        line.reset();
        for (TrackPoint point : points) {
            float x = getWidth() / 2f + (float) ((point.lng - centerLng) * scale);
            float y = getHeight() / 2f - (float) ((point.lat - centerLat) * scale);
            if (point.segment != segment) {
                line.moveTo(x, y);
                segment = point.segment;
            } else {
                line.lineTo(x, y);
            }
        }
        canvas.drawPath(line, paint);
    }
}
