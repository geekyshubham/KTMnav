package app.ktmnav.backend;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A distance exactly as a navigation app wrote it: number, unit and shown precision. */
public final class DistanceText {

    public enum Unit {
        KILOMETRE(1000.0, "km"), METRE(1.0, "m"), MILE(1609.344, "mi"), FOOT(0.3048, "ft"), YARD(0.9144, "yd");

        public final double metres;
        public final String symbol;

        Unit(double metres, String symbol) {
            this.metres = metres;
            this.symbol = symbol;
        }

        public boolean isLarge() {
            return this == KILOMETRE || this == MILE;
        }

        public boolean isMetric() {
            return this == KILOMETRE || this == METRE;
        }
    }

    private static final Pattern DISTANCE = Pattern.compile(
            "(\\d[\\d.,\\u00A0\\u202F\\u2009']*\\d|\\d)[\\s\\u00A0\\u202F\\u2009]*"
                    + "(kilometres|kilometers|km|miles|mile|mi|metres|meters|m|feet|ft|yards|yd|км|м"
                    + "|किलोमीटर|किमी|कि॰मी॰|मीटर|मी॰|मी)(?![\\p{L}\\p{M}])",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    public final double value;
    public final Unit unit;
    public final int decimals;
    public final char decimalSeparator;
    public final int start;
    public final int end;

    private DistanceText(double value, Unit unit, int decimals, char decimalSeparator, int start, int end) {
        this.value = value;
        this.unit = unit;
        this.decimals = decimals;
        this.decimalSeparator = decimalSeparator;
        this.start = start;
        this.end = end;
    }

    public double metres() {
        return value * unit.metres;
    }

    /** The distance when it is the entire text ("250 m"), otherwise null. */
    public static DistanceText parse(String text) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        Matcher m = DISTANCE.matcher(trimmed);
        return m.matches() ? from(m) : null;
    }

    /** The first distance anywhere in the text ("In 250 m turn left"), or null. */
    public static DistanceText find(String text) {
        if (text == null) {
            return null;
        }
        Matcher m = DISTANCE.matcher(text);
        return m.find() ? from(m) : null;
    }

    public static String withoutDistances(String text) {
        return text == null ? null : DISTANCE.matcher(text).replaceAll("");
    }

    private static DistanceText from(Matcher m) {
        Unit unit = unitOf(m.group(2).toLowerCase(Locale.ROOT));
        String digits = m.group(1).replaceAll("[\\u00A0\\u202F\\u2009']", "");
        int dots = count(digits, '.');
        int commas = count(digits, ',');
        int separatorAt = -1;
        if (dots > 0 && commas > 0) {
            separatorAt = Math.max(digits.lastIndexOf('.'), digits.lastIndexOf(','));
        } else if (dots + commas == 1) {
            int at = Math.max(digits.indexOf('.'), digits.indexOf(','));
            boolean grouping = !unit.isLarge() && digits.length() - at - 1 == 3 && at <= 3;
            separatorAt = grouping ? -1 : at;
        }
        String whole = (separatorAt < 0 ? digits : digits.substring(0, separatorAt)).replaceAll("[.,]", "");
        String fraction = separatorAt < 0 ? "" : digits.substring(separatorAt + 1);
        try {
            double value = Double.parseDouble(fraction.isEmpty() ? whole : whole + "." + fraction);
            char separator = separatorAt < 0 ? 0 : digits.charAt(separatorAt);
            return new DistanceText(value, unit, fraction.length(), separator, m.start(), m.end());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Unit unitOf(String symbol) {
        switch (symbol) {
            case "km": case "kilometres": case "kilometers": case "км": case "किलोमीटर": case "किमी": case "कि॰मी॰":
                return Unit.KILOMETRE;
            case "mi": case "mile": case "miles":
                return Unit.MILE;
            case "ft": case "feet":
                return Unit.FOOT;
            case "yd": case "yards":
                return Unit.YARD;
            default:
                return Unit.METRE;
        }
    }

    private static int count(String s, char c) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == c) {
                n++;
            }
        }
        return n;
    }
}
