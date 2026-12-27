package app.ktmnav.backend;

import android.content.Context;
import android.os.SystemClock;
import android.telephony.TelephonyManager;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Which side of the road traffic drives on, from the mobile network's country first and the phone's region last. */
public final class TrafficSide {
    private static final Set<String> LEFT_HAND_COUNTRIES = new HashSet<>(Arrays.asList(
            "IN", "GB", "IE", "AU", "NZ", "JP", "ZA", "PK", "BD", "LK", "NP", "BT", "MY", "SG", "TH", "ID",
            "HK", "MO", "KE", "UG", "TZ", "ZM", "ZW", "MW", "MZ", "BW", "NA", "LS", "SZ", "MU", "CY", "MT",
            "JM", "TT", "BS", "BB", "GY", "SR", "FJ", "PG", "BN", "TL", "MV", "IM", "JE", "GG", "SC", "LC",
            "VC", "GD", "DM", "AG", "KN", "SB", "TO", "TV", "WS", "KI", "NR", "BM", "KY", "FK",
            "VG", "VI", "AI", "MS", "TC", "CK", "NU", "SH"));

    private static final long REFRESH_MS = 60_000L;

    private static volatile boolean leftHand;
    private static volatile long refreshedAtMs = -REFRESH_MS;

    private TrafficSide() {
    }

    public static boolean isLeftHand() {
        return leftHand;
    }

    /** Cheap enough to call with every update; asks the phone at most once a minute. */
    public static void refresh(Context context) {
        long now = SystemClock.elapsedRealtime();
        if (now - refreshedAtMs < REFRESH_MS) {
            return;
        }
        refreshedAtMs = now;
        String network = null;
        String sim = null;
        try {
            TelephonyManager phone = context.getSystemService(TelephonyManager.class);
            if (phone != null) {
                network = phone.getNetworkCountryIso();
                sim = phone.getSimCountryIso();
            }
        } catch (RuntimeException e) {
            AppLog.w("TrafficSide", "Mobile network country unavailable: " + e.getMessage());
        }
        leftHand = leftHand(network, sim, Locale.getDefault().getCountry());
    }

    static boolean leftHand(String... countriesByTrust) {
        for (String country : countriesByTrust) {
            if (country != null && !country.trim().isEmpty()) {
                return LEFT_HAND_COUNTRIES.contains(country.trim().toUpperCase(Locale.ROOT));
            }
        }
        return false;
    }

    static void setForTest(boolean value) {
        leftHand = value;
    }
}
