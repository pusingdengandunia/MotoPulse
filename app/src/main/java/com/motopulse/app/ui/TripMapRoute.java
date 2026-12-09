package com.motopulse.app.ui;

import android.content.Context;
import android.view.View;

import androidx.core.content.ContextCompat;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import com.motopulse.app.R;
import com.motopulse.app.data.TrackPoint;
import com.motopulse.app.domain.RoutePoints;
import com.motopulse.app.util.Constants;

import java.util.ArrayList;
import java.util.List;

final class TripMapRoute {
    private final List<Polyline> lines = new ArrayList<>();
    private List<TrackPoint> lastRoute;
    private GoogleMap renderedMap;

    void show(Context context, GoogleMap map, List<TrackPoint> route) {
        if (map == renderedMap && route == lastRoute) {
            return;
        }
        if (map != renderedMap) {
            clear();
        }
        lastRoute = route;
        renderedMap = map;

        int color = ContextCompat.getColor(context, R.color.colorAccent);
        int width = context.getResources().getDimensionPixelSize(R.dimen.trip_route_width);
        List<LatLng> segment = new ArrayList<>();
        int previousSegment = -1;
        int lineIndex = 0;
        for (TrackPoint point : RoutePoints.thin(route, Constants.ROUTE_RENDER_TARGET_POINTS)) {
            if (point.segment != previousSegment) {
                lineIndex = updateLine(map, segment, color, width, lineIndex);
                segment.clear();
                previousSegment = point.segment;
            }
            segment.add(new LatLng(point.lat, point.lng));
        }
        lineIndex = updateLine(map, segment, color, width, lineIndex);
        while (lines.size() > lineIndex) {
            lines.remove(lines.size() - 1).remove();
        }
    }

    void clear() {
        for (Polyline line : lines) {
            line.remove();
        }
        lines.clear();
        lastRoute = null;
        renderedMap = null;
    }

    void fit(GoogleMap map, View mapView, List<TrackPoint> route) {
        if (route.isEmpty()) {
            return;
        }
        LatLng first = new LatLng(route.get(0).lat, route.get(0).lng);
        boolean different = false;
        LatLngBounds.Builder bounds = LatLngBounds.builder();
        for (TrackPoint point : route) {
            LatLng coordinate = new LatLng(point.lat, point.lng);
            bounds.include(coordinate);
            different |= !first.equals(coordinate);
        }
        int padding = mapView.getResources().getDimensionPixelSize(R.dimen.space_lg);
        if (different && mapView.getWidth() > 2 * padding && mapView.getHeight() > 2 * padding) {
            map.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds.build(),
                    mapView.getWidth(), mapView.getHeight(), padding));
        } else {
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(first, Constants.TRACKING_MAP_ZOOM));
        }
    }

    private int updateLine(GoogleMap map, List<LatLng> points, int color, int width, int index) {
        if (points.size() < 2) {
            return index;
        }
        if (index < lines.size()) {
            lines.get(index).setPoints(points);
        } else {
            lines.add(map.addPolyline(new PolylineOptions().addAll(points).color(color).width(width)));
        }
        return index + 1;
    }
}
