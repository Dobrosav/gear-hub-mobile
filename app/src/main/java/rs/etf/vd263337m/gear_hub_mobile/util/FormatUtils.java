package rs.etf.vd263337m.gear_hub_mobile.util;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import rs.etf.vd263337m.gear_hub_mobile.data.DataRepository;
import rs.etf.vd263337m.gear_hub_mobile.model.User;

/**
 * Pomoćne metode za formatiranje datuma, vremena, trajanja, cena i korisnika za prikaz u UI-u.
 */
public final class FormatUtils {

    private static final Locale SERBIAN_LATIN = new Locale("sr", "RS");

    private FormatUtils() {
    }

    public static String formatDate(long millis) {
        if (millis <= 0L) return "-";
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy.", Locale.US);
        return sdf.format(new Date(millis));
    }

    public static String formatTime(long millis) {
        if (millis <= 0L) return "--:--";
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.US);
        return sdf.format(new Date(millis));
    }

    public static String formatCurrency(int amount) {
        NumberFormat nf = NumberFormat.getIntegerInstance(new Locale("de", "DE"));
        return nf.format(amount) + " RSD";
    }

    public static String formatDurationLong(long millis) {
        long totalMinutes = Math.max(0L, millis / 60000L);
        long hours = totalMinutes / 60L;
        long minutes = totalMinutes % 60L;
        String hourWord;
        if (hours == 1) {
            hourWord = "sat";
        } else if (hours >= 2 && hours <= 4) {
            hourWord = "sata";
        } else {
            hourWord = "sati";
        }
        return String.format(Locale.US, "%02d %s %02d min", hours, hourWord, minutes);
    }

    public static String formatDurationShort(long millis) {
        long totalMinutes = Math.max(0L, millis / 60000L);
        long hours = totalMinutes / 60L;
        long minutes = totalMinutes % 60L;
        return String.format(Locale.US, "%dh %02dm", hours, minutes);
    }

    /**
     * Vraća trenutno prijavljenog korisnika ili podrazumevanog korisnika (Marko Marković)
     * kako bi svi ekrani mogli da se pregledaju i dok prijava nije potpuno povezana.
     */
    public static User getPreviewUser(DataRepository repo) {
        if (repo != null && repo.getCurrentUser() != null) {
            return repo.getCurrentUser();
        }
        User fallback = new User();
        fallback.id = "usr-003";
        fallback.firstName = "Marko";
        fallback.lastName = "Marković";
        fallback.phone = "+381 64 123 4567";
        fallback.email = "mm20260012@student.etf.bg.ac.rs";
        fallback.username = "marko.m";
        fallback.password = "User123!";
        fallback.role = "USER";
        return fallback;
    }

    public static String fullName(User user) {
        if (user == null) return "Marko Marković";
        String first = user.firstName != null ? user.firstName.trim() : "";
        String last = user.lastName != null ? user.lastName.trim() : "";
        String combined = (first + " " + last).trim();
        return combined.isEmpty() ? "Marko Marković" : combined;
    }
}
