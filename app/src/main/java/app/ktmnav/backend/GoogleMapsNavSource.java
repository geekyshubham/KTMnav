package app.ktmnav.backend;

import android.app.Notification;
import android.content.Context;
import android.os.Bundle;
import android.service.notification.StatusBarNotification;

/**
 * Parser for Google Maps turn-by-turn navigation notifications.
 */
public final class GoogleMapsNavSource implements NavSource {
    public static final String PACKAGE_NAME = "com.google.android.apps.maps";
    private static final String EXTRA_SHORT_CRITICAL_TEXT = "android.shortCriticalText";

    private String guidanceKey;

    @Override
    public String getPackageName() {
        return PACKAGE_NAME;
    }

    @Override
    public NavUpdate parse(Context context, StatusBarNotification sbn) {
        Notification notification = sbn.getNotification();
        if (notification == null || !Notification.CATEGORY_NAVIGATION.equals(notification.category)
                || (notification.flags & Notification.FLAG_GROUP_SUMMARY) != 0) {
            return null;
        }
        Bundle extras = notification.extras;
        if (extras == null) {
            return null;
        }
        String title = NavTexts.charSequence(extras, Notification.EXTRA_TITLE);
        String text = NavTexts.charSequence(extras, Notification.EXTRA_TEXT);
        String bigText = NavTexts.charSequence(extras, Notification.EXTRA_BIG_TEXT);
        NavUpdate texts = GoogleMapsTexts.read(title, text,
                NavTexts.charSequence(extras, Notification.EXTRA_SUB_TEXT),
                NavTexts.charSequence(extras, EXTRA_SHORT_CRITICAL_TEXT),
                bigText,
                NavTexts.charSequence(extras, Notification.EXTRA_INFO_TEXT),
                NavTexts.charSequence(extras, Notification.EXTRA_SUMMARY_TEXT));
        if (texts == null) {
            return null;
        }
        int[] arrowPixels = ArrowIcons.loadArrowPixels(context, sbn);
        if (arrowPixels == null && texts.getDistanceText() == null && !sbn.getKey().equals(guidanceKey)) {
            return null;
        }
        guidanceKey = sbn.getKey();
        return texts.withArrow(turnIcon(context, arrowPixels, title, text, bigText), arrowPixels);
    }

    private static TurnIcon turnIcon(Context context, int[] arrowPixels, String... instructions) {
        ManeuverText.Result phrase = ManeuverText.parse(instructions);
        if (arrowPixels == null) {
            return phrase != null ? RoundaboutGlyph.toRightHand(phrase.icon) : null;
        }
        IconCalibrationStore calibration = IconCalibrationStore.get(context);
        TurnIcon calibrated = phrase != null && phrase.exact && phrase.roundaboutExit == 0 ? null : calibration.lookup(PACKAGE_NAME, arrowPixels);
        ManeuverResolver.Resolution resolution = ManeuverResolver.resolve(phrase, calibrated,
                () -> ManeuverClassifier.classify(context, arrowPixels));
        if (resolution.source != ManeuverResolver.Source.TEXT && resolution.source != ManeuverResolver.Source.CALIBRATION) {
            calibration.noteCapture(PACKAGE_NAME, arrowPixels, resolution.icon, resolution.source, System.currentTimeMillis());
        }
        return RoundaboutGlyph.toRightHand(resolution.icon);
    }
}
