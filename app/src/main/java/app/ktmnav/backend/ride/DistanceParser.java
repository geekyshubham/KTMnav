package app.ktmnav.backend.ride;

import app.ktmnav.backend.DistanceText;

public final class DistanceParser {
    public static final int UNKNOWN = -1;

    private DistanceParser() {
    }

    public static int metres(String text) {
        DistanceText distance = DistanceText.find(text);
        if (distance == null || distance.metres() > Integer.MAX_VALUE) return UNKNOWN;
        return (int) Math.round(distance.metres());
    }
}
