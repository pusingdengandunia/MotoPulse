package com.motopulse.app.domain;

import com.motopulse.app.data.TrackPoint;

import java.util.ArrayList;
import java.util.List;

public final class RoutePoints {
    private RoutePoints() {
    }

    public static List<TrackPoint> thin(List<TrackPoint> points, int limit) {
        if (points.size() <= limit) {
            return points;
        }
        List<TrackPoint> result = new ArrayList<>(limit);
        for (int index = 0; index < limit; index++) {
            int original = (int) ((long) index * (points.size() - 1) / (limit - 1));
            result.add(points.get(original));
        }
        return result;
    }
}
