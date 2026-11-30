package rs.etf.vd263337m.gear_hub_mobile;

import org.junit.Test;

import java.util.Calendar;

import rs.etf.vd263337m.gear_hub_mobile.data.DataRepository;
import rs.etf.vd263337m.gear_hub_mobile.model.User;
import rs.etf.vd263337m.gear_hub_mobile.util.FormatUtils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Lokalni unit testovi za pomoćne metode formatiranja i ISO datuma.
 */
public class FormatUtilsTest {

    @Test
    public void formatCurrency_formatsSerbianThousandsAndSuffix() {
        assertEquals("0 RSD", FormatUtils.formatCurrency(0));
        assertEquals("450 RSD", FormatUtils.formatCurrency(450));
        assertEquals("1.500 RSD", FormatUtils.formatCurrency(1500));
    }

    @Test
    public void formatDateAndTime_handlesInvalidAndValidTimestamps() {
        assertEquals("-", FormatUtils.formatDate(0L));
        assertEquals("-", FormatUtils.formatDate(-100L));
        assertEquals("--:--", FormatUtils.formatTime(0L));
        assertEquals("--:--", FormatUtils.formatTime(-100L));

        Calendar cal = Calendar.getInstance();
        cal.set(2026, Calendar.DECEMBER, 10, 9, 50, 0);
        cal.set(Calendar.MILLISECOND, 0);
        long ms = cal.getTimeInMillis();

        assertEquals("10.12.2026.", FormatUtils.formatDate(ms));
        assertEquals("09:50", FormatUtils.formatTime(ms));
    }

    @Test
    public void formatDurationLong_handlesSingularAndPluralHours() {
        long min = 60_000L;
        assertEquals("00 sati 45 min", FormatUtils.formatDurationLong(45 * min));
        assertEquals("01 sat 20 min", FormatUtils.formatDurationLong(80 * min));
        assertEquals("02 sata 00 min", FormatUtils.formatDurationLong(120 * min));
        assertEquals("05 sati 10 min", FormatUtils.formatDurationLong(310 * min));
    }

    @Test
    public void formatDurationShort_formatsHoursAndMinutes() {
        long min = 60_000L;
        assertEquals("0h 00m", FormatUtils.formatDurationShort(-500L));
        assertEquals("1h 30m", FormatUtils.formatDurationShort(90 * min));
        assertEquals("2h 00m", FormatUtils.formatDurationShort(120 * min));
    }

    @Test
    public void fullName_formatsUserAndHandlesFallback() {
        User u = new User();
        u.firstName = "  Ana ";
        u.lastName = " Ilić ";
        assertEquals("Ana Ilić", FormatUtils.fullName(u));

        assertEquals("Marko Marković", FormatUtils.fullName(null));

        User empty = new User();
        assertEquals("Marko Marković", FormatUtils.fullName(empty));
    }

    @Test
    public void isoRoundTrip_andInvalidInputs() {
        assertEquals(0L, DataRepository.parseIso(null));
        assertEquals(0L, DataRepository.parseIso("neispravan-datum"));

        Calendar cal = Calendar.getInstance();
        cal.set(2026, Calendar.NOVEMBER, 29, 14, 30, 0);
        cal.set(Calendar.MILLISECOND, 0);
        long originalMs = cal.getTimeInMillis();

        String iso = DataRepository.formatIso(originalMs);
        assertEquals("2026-11-29T14:30:00", iso);
        assertEquals(originalMs, DataRepository.parseIso(iso));
        assertTrue(DataRepository.parseIso("2026-11-29T16:30:00") > originalMs);
    }
}
