package app.ktmnav.backend;

/** Roundabout symbols: the sector is the direction you leave in (4 right, 8 straight on, 12 left, 16 back). */
public final class RoundaboutGlyph {
    private static final int SECTORS = 16;
    private static final String PREFIX = "RAB_SECT_";

    private RoundaboutGlyph() {
    }

    /** Estimates the direction of an exit number on a four-exit roundabout for the current traffic side. */
    public static TurnIcon forExit(int exit) {
        return forExit(exit, TrafficSide.isLeftHand());
    }

    static TurnIcon forExit(int exit, boolean leftHandTraffic) {
        int sector = exit < 1 ? 8 : exit > 3 ? 14 : exit * 4;
        return rightHand(leftHandTraffic ? SECTORS - sector : sector);
    }

    static TurnIcon rightHand(int sector) {
        return TurnIcon.valueOf(PREFIX + sector + "_RH");
    }

    public static boolean isRoundabout(TurnIcon icon) {
        return icon != null && icon.name().startsWith(PREFIX);
    }

    public static boolean isLeftHand(TurnIcon icon) {
        return isRoundabout(icon) && icon.name().endsWith("_LH");
    }

    /** Sector 1 to 16, or 0 when the icon is not a roundabout. */
    public static int sector(TurnIcon icon) {
        return isRoundabout(icon) ? Integer.parseInt(icon.name().substring(PREFIX.length(), icon.name().length() - 3)) : 0;
    }

    public static TurnIcon toRightHand(TurnIcon icon) {
        return isLeftHand(icon) ? rightHand(sector(icon)) : icon;
    }

    /** The same exit direction drawn with clockwise traffic. */
    public static TurnIcon toLeftHand(TurnIcon icon) {
        return isRoundabout(icon) ? TurnIcon.valueOf(PREFIX + sector(icon) + "_LH") : icon;
    }
}
