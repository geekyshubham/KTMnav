package app.ktmnav;

import android.content.Context;
import app.ktmnav.backend.BccuProtocol;
import app.ktmnav.backend.RoundaboutGlyph;
import app.ktmnav.backend.TurnIcon;
import java.util.Locale;

/** Readable, translated names and icons for the dashboard's symbols. */
final class TurnNames {
    private TurnNames() {
    }

    static TurnIcon parse(String name) {
        for (TurnIcon icon : TurnIcon.values()) {
            if (icon.name().equals(name)) {
                return icon;
            }
        }
        return TurnIcon.UNDEFINED;
    }

    static String of(Context context, TurnIcon icon) {
        if (RoundaboutGlyph.isRoundabout(icon)) {
            String pattern = RoundaboutGlyph.isLeftHand(icon) ? "Roundabout %d of 16, clockwise" : "Roundabout %d of 16, anticlockwise";
            return String.format(Locale.getDefault(), UiText.translate(context, pattern), RoundaboutGlyph.sector(icon));
        }
        return UiText.translate(context, english(icon));
    }

    static String english(TurnIcon icon) {
        switch (icon) {
            case UNKNOWN: return "Unknown";
            case GO_STRAIGHT: return "Go straight";
            case UTURN_RIGHT: return "U-turn right";
            case UTURN_LEFT: return "U-turn left";
            case KEEP_RIGHT: return "Keep right";
            case LIGHT_RIGHT: return "Slight right";
            case QUITE_RIGHT: return "Turn right";
            case HEAVY_RIGHT: return "Sharp right";
            case KEEP_MIDDLE: return "Keep in the middle";
            case KEEP_LEFT: return "Keep left";
            case LIGHT_LEFT: return "Slight left";
            case QUITE_LEFT: return "Turn left";
            case HEAVY_LEFT: return "Sharp left";
            case ENTER_HIGHWAY_RIGHT_LANE: return "Merge right";
            case ENTER_HIGHWAY_LEFT_LANE: return "Merge left";
            case LEAVE_HIGHWAY_RIGHT_LANE: return "Exit right";
            case LEAVE_HIGHWAY_LEFT_LANE: return "Exit left";
            case HIGHWAY_KEEP_RIGHT: return "Right lane";
            case HIGHWAY_KEEP_LEFT: return "Left lane";
            case START: return "Start";
            case END: return "Destination";
            case FERRY: return "Ferry";
            case PASS_STATION: return "Waypoint";
            case HEAD_TO: return "Head out";
            case CHANGE_LINE: return "Change lane";
            default: return "No symbol";
        }
    }

    static int iconOf(BccuProtocol.NotificationIcon icon) {
        switch (icon) {
            case NOTIFICATION_REROUTING: return R.drawable.ic_autorenew;
            case NOTIFICATION_WAYPOINT: return R.drawable.ic_location_on;
            case TARGET_REACHED: return R.drawable.ic_flag;
            case GPS_LOST: return R.drawable.ic_location_off;
            case WARNING: return R.drawable.ic_warning;
            case INFORMATION: return R.drawable.ic_info;
            case SPEED: return R.drawable.ic_speed;
            default: return R.drawable.ic_help;
        }
    }

    static String english(BccuProtocol.NotificationIcon icon) {
        switch (icon) {
            case NOTIFICATION_REROUTING: return "Rerouting";
            case NOTIFICATION_WAYPOINT: return "Waypoint";
            case TARGET_REACHED: return "Destination reached";
            case GPS_LOST: return "GPS signal lost";
            case WARNING: return "Warning";
            case INFORMATION: return "Information";
            case SPEED: return "Speed";
            default: return "Unknown";
        }
    }
}
