package app.ktmnav.backend;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Sorts Google Maps notification fields by content, because the classic and Live Updates layouts place them differently. */
final class GoogleMapsTexts {
    private static final Pattern PART_SEPARATOR = Pattern.compile("\\s*[·•|]\\s*");
    private static final Pattern CLOCK = Pattern.compile("(?<!\\d)\\d{1,2}[:.]\\d{2}(?!\\d)");
    private static final Pattern LEADING_PUNCTUATION = Pattern.compile("^[\\s,;:·•|\\-–—]+");
    private static final Set<String> LEAD_WORDS = new HashSet<>(Arrays.asList(
            "", "in", "nach", "dans", "en", "a", "tra", "fra", "em", "over", "após"));

    private GoogleMapsTexts() {
    }

    static NavUpdate read(String title, String text, String subText, String chip, String... others) {
        List<String> main = new ArrayList<>();
        addClean(main, title);
        addClean(main, text);
        for (String other : others) {
            addClean(main, other);
        }
        String distance = null;
        String road = null;
        for (String field : main) {
            if (isTripSummary(field)) {
                continue;
            }
            if (DistanceText.parse(field) != null) {
                distance = distance != null ? distance : field;
                continue;
            }
            DistanceText leading = leadingDistance(field);
            if (distance == null && leading != null) {
                distance = field.substring(leading.start, leading.end);
            }
            road = road != null ? road : leading != null ? instructionAfter(field, leading.end) : field;
        }
        String cleanChip = clean(chip);
        if (distance == null && DistanceText.parse(cleanChip) != null) {
            distance = cleanChip;
        }
        String[] trip = trip(clean(subText), main);
        if (distance == null && road == null) {
            return null;
        }
        return new NavUpdate(distance, road, trip[0], trip[1], null, null);
    }

    private static String[] trip(String subText, List<String> main) {
        String[] trip = NavTexts.parseEtaAndRemainingDistance(subText);
        for (String field : main) {
            if (trip[0] != null || trip[1] != null) {
                break;
            }
            if (isTripSummary(field)) {
                trip = NavTexts.parseEtaAndRemainingDistance(field);
            }
        }
        return trip;
    }

    /** "12 min · 5.2 km · 14:12", in any order and with any of the parts missing. */
    static boolean isTripSummary(String field) {
        String[] parts = PART_SEPARATOR.split(field);
        if (parts.length < 2) {
            return false;
        }
        int facts = 0;
        for (String part : parts) {
            if (DistanceText.parse(part) != null || CLOCK.matcher(part).find()) {
                facts++;
            }
        }
        return CLOCK.matcher(field).find() || facts >= 2;
    }

    private static DistanceText leadingDistance(String field) {
        DistanceText found = DistanceText.find(field);
        boolean leads = found != null && LEAD_WORDS.contains(field.substring(0, found.start).trim().toLowerCase(Locale.ROOT));
        return leads ? found : null;
    }

    private static String instructionAfter(String field, int end) {
        String rest = NavTexts.blankToNull(LEADING_PUNCTUATION.matcher(field.substring(end)).replaceFirst(""));
        return rest == null ? null : rest.substring(0, 1).toUpperCase(Locale.ROOT) + rest.substring(1);
    }

    private static void addClean(List<String> list, String field) {
        String clean = clean(field);
        if (clean != null && !list.contains(clean)) {
            list.add(clean);
        }
    }

    private static String clean(String field) {
        return NavTexts.blankToNull(NavTexts.normalizeSpaces(field));
    }
}
