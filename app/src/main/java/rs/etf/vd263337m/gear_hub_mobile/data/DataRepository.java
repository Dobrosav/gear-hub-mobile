package rs.etf.vd263337m.gear_hub_mobile.data;

import android.content.Context;
import android.content.SharedPreferences;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import rs.etf.vd263337m.gear_hub_mobile.model.Equipment;
import rs.etf.vd263337m.gear_hub_mobile.model.IssueReport;
import rs.etf.vd263337m.gear_hub_mobile.model.Rental;
import rs.etf.vd263337m.gear_hub_mobile.model.User;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DataRepository {

    private static final String PREFS_NAME = "gear_hub_mobile_prefs";
    private static final String KEY_USERS = "users_json";
    private static final String KEY_EQUIPMENT = "equipment_json";
    private static final String KEY_RENTALS = "rentals_json";
    private static final String KEY_ISSUES = "issues_json";
    private static final String KEY_CURRENT_USER_ID = "current_user_id";

    private static final long ONE_HOUR_MS = 60L * 60L * 1000L;
    private static final String ISO_PATTERN = "yyyy-MM-dd'T'HH:mm:ss";

    private static DataRepository instance;

    private final Context appContext;
    private final SharedPreferences prefs;
    private final Gson gson = new Gson();

    private List<User> users;
    private List<Equipment> equipmentList;
    private List<Rental> rentals;
    private List<IssueReport> issues;

    private DataRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        initStorage();
    }

    public static synchronized DataRepository getInstance(Context context) {
        if (instance == null) {
            instance = new DataRepository(context);
        }
        return instance;
    }

    private void initStorage() {
        users = loadOrSeed(KEY_USERS, "data/users.json", new TypeToken<List<User>>() {
        }.getType());
        equipmentList = loadOrSeed(KEY_EQUIPMENT, "data/equipment.json", new TypeToken<List<Equipment>>() {
        }.getType());
        rentals = loadOrSeed(KEY_RENTALS, "data/rentals.json", new TypeToken<List<Rental>>() {
        }.getType());
        issues = loadOrSeed(KEY_ISSUES, "data/issues.json", new TypeToken<List<IssueReport>>() {
        }.getType());
    }

    /**
     * Vraća sve podatke na početno stanje iz assets/data/*.json (zgodno za reset na odbrani).
     */
    public void resetToDefaults() {
        prefs.edit().clear().apply();
        initStorage();
    }

    // ==================== AUTH I PROFIL ====================

    public User login(String username, String password) {
        if (username == null || password == null) return null;
        String trimmed = username.trim();
        for (User u : users) {
            if (u.username.equals(trimmed) && u.password.equals(password) && "USER".equals(u.role)) {
                prefs.edit().putString(KEY_CURRENT_USER_ID, u.id).apply();
                return u;
            }
        }
        return null;
    }

    public void logout() {
        prefs.edit().remove(KEY_CURRENT_USER_ID).apply();
    }

    public User getCurrentUser() {
        String id = prefs.getString(KEY_CURRENT_USER_ID, null);
        if (id == null) return null;
        for (User u : users) {
            if (u.id.equals(id)) return u;
        }
        return null;
    }

    /**
     * Vraća null ako je korisničko ime zauzeto, inače novog korisnika.
     */
    public User register(String firstName, String lastName, String phone,
                         String email, String username, String password) {
        String trimmedUsername = username.trim();
        for (User u : users) {
            if (u.username.equalsIgnoreCase(trimmedUsername)) {
                return null;
            }
        }
        User created = new User();
        created.id = String.format(Locale.US, "usr-%03d", users.size() + 1);
        created.firstName = firstName.trim();
        created.lastName = lastName.trim();
        created.phone = phone.trim();
        created.email = email.trim();
        created.username = trimmedUsername;
        created.password = password;
        created.role = "USER";

        users.add(created);
        save(KEY_USERS, users);
        return created;
    }

    public boolean updateCurrentUserProfile(String firstName, String lastName,
                                            String phone, String email, String newPassword) {
        User current = getCurrentUser();
        if (current == null) return false;

        current.firstName = firstName.trim();
        current.lastName = lastName.trim();
        current.phone = phone.trim();
        current.email = email.trim();
        if (newPassword != null && !newPassword.trim().isEmpty()) {
            current.password = newPassword;
        }
        save(KEY_USERS, users);
        return true;
    }

    // ==================== KATALOG OPREME ====================

    /**
     * Vraća opremu koja nije isključena ili na održavanju (za katalog korisnika).
     */
    public List<Equipment> getCatalogEquipment() {
        List<Equipment> result = new ArrayList<>();
        for (Equipment eq : equipmentList) {
            if (!"DISABLED".equals(eq.status) && !"MAINTENANCE".equals(eq.status)) {
                result.add(eq);
            }
        }
        return result;
    }

    public List<Equipment> getAllEquipment() {
        return new ArrayList<>(equipmentList);
    }

    public Equipment getEquipmentById(String equipmentId) {
        for (Equipment eq : equipmentList) {
            if (eq.id.equals(equipmentId)) return eq;
        }
        return null;
    }

    // ==================== KALENDAR I REZERVACIJE ====================

    public List<Rental> getRentalsForEquipment(String equipmentId) {
        List<Rental> result = new ArrayList<>();
        for (Rental r : rentals) {
            if (r.equipmentId.equals(equipmentId) && !"COMPLETED".equals(r.status)) {
                result.add(r);
            }
        }
        return result;
    }

    /**
     * Proverava da li postoji preklapanje za izabranu opremu i period.
     */
    public boolean isSlotAvailable(String equipmentId, long startMs, long endMs) {
        if (endMs <= startMs) return false;
        Equipment eq = getEquipmentById(equipmentId);
        if (eq == null || "MAINTENANCE".equals(eq.status) || "DISABLED".equals(eq.status)) {
            return false;
        }
        for (Rental r : rentals) {
            if (!r.equipmentId.equals(equipmentId)) continue;
            if ("COMPLETED".equals(r.status)) continue;

            long rStart = parseIso(r.reservedStart);
            long rEnd = parseIso(r.reservedEnd);
            if (startMs < rEnd && endMs > rStart) {
                return false; // Preklapanje termina
            }
        }
        return true;
    }

    /**
     * Kreira novu rezervaciju ako je termin slobodan; vraća null u slučaju konflikta.
     */
    public Rental createReservation(String equipmentId, long startMs, long endMs) {
        User current = getCurrentUser();
        Equipment eq = getEquipmentById(equipmentId);
        if (current == null || eq == null || !isSlotAvailable(equipmentId, startMs, endMs)) {
            return null;
        }

        Rental rental = new Rental();
        rental.id = String.format(Locale.US, "rnt-%03d", rentals.size() + 1);
        rental.equipmentId = equipmentId;
        rental.userId = current.id;
        rental.reservedStart = formatIso(startMs);
        rental.reservedEnd = formatIso(endMs);
        rental.actualStart = null;
        rental.actualEnd = null;
        rental.hourlyRate = eq.hourlyRate;
        rental.totalPrice = null;
        rental.status = "RESERVED";
        rental.returnPhotoUrl = null;

        rentals.add(rental);
        save(KEY_RENTALS, rentals);
        return rental;
    }

    // ==================== PREUZIMANJE, AKTIVNO I VRAĆANJE ====================

    /**
     * Pravilo: preuzimanje je moguće najranije 1 sat pre početka rezervacije.
     */
    public boolean canConfirmPickup(Rental rental) {
        if (rental == null || !"RESERVED".equals(rental.status)) return false;
        long startMs = parseIso(rental.reservedStart);
        long nowMs = System.currentTimeMillis();
        return nowMs >= (startMs - ONE_HOUR_MS);
    }

    public boolean confirmPickup(String rentalId) {
        Rental rental = getRentalById(rentalId);
        if (!canConfirmPickup(rental)) return false;

        rental.actualStart = formatIso(System.currentTimeMillis());
        rental.status = "ACTIVE";
        save(KEY_RENTALS, rentals);

        Equipment eq = getEquipmentById(rental.equipmentId);
        if (eq != null) {
            eq.status = "RENTED";
            save(KEY_EQUIPMENT, equipmentList);
        }
        return true;
    }

    /**
     * Računa proteklo vreme u milisekundama za aktivno iznajmljivanje.
     */
    public long getElapsedMillis(Rental rental) {
        if (rental == null || rental.actualStart == null) return 0L;
        long startMs = parseIso(rental.actualStart);
        long endMs = rental.actualEnd != null ? parseIso(rental.actualEnd) : System.currentTimeMillis();
        return Math.max(0L, endMs - startMs);
    }

    /**
     * Računa trenutni ili konačni iznos na osnovu vremena korišćenja i cene po satu.
     */
    public int calculatePrice(Rental rental) {
        long elapsedMs = getElapsedMillis(rental);
        double hours = elapsedMs / (double) ONE_HOUR_MS;
        return (int) Math.round(hours * rental.hourlyRate);
    }

    /**
     * Završava iznajmljivanje; fotografija je obavezna.
     */
    public Rental returnEquipment(String rentalId, String photoPathOrUri) {
        if (photoPathOrUri == null || photoPathOrUri.trim().isEmpty()) {
            return null;
        }
        Rental rental = getRentalById(rentalId);
        if (rental == null || !"ACTIVE".equals(rental.status)) {
            return null;
        }

        rental.actualEnd = formatIso(System.currentTimeMillis());
        rental.totalPrice = calculatePrice(rental);
        rental.returnPhotoUrl = photoPathOrUri.trim();
        rental.status = "COMPLETED";
        save(KEY_RENTALS, rentals);

        Equipment eq = getEquipmentById(rental.equipmentId);
        if (eq != null && "RENTED".equals(eq.status)) {
            eq.status = "AVAILABLE";
            save(KEY_EQUIPMENT, equipmentList);
        }
        return rental;
    }

    public Rental getRentalById(String rentalId) {
        for (Rental r : rentals) {
            if (r.id.equals(rentalId)) return r;
        }
        return null;
    }

    public List<Rental> getMyRentalsByStatus(String status) {
        User current = getCurrentUser();
        List<Rental> result = new ArrayList<>();
        if (current == null) return result;
        for (Rental r : rentals) {
            if (r.userId.equals(current.id) && status.equals(r.status)) {
                result.add(r);
            }
        }
        return result;
    }

    // ==================== PRIJAVA KVARA ====================

    public IssueReport reportIssue(String equipmentId, String rentalId,
                                   String description, String photoPathOrUri) {
        User current = getCurrentUser();
        if (current == null || description == null || description.trim().isEmpty()) {
            return null;
        }

        IssueReport issue = new IssueReport();
        issue.id = String.format(Locale.US, "iss-%03d", issues.size() + 1);
        issue.equipmentId = equipmentId;
        issue.rentalId = rentalId;
        issue.reportedByUserId = current.id;
        issue.reportedAt = formatIso(System.currentTimeMillis());
        issue.description = description.trim();
        issue.photoUrl = photoPathOrUri != null ? photoPathOrUri.trim() : "";
        issue.status = "OPEN";
        issue.adminDecision = "PENDING";
        issue.adminNote = "";
        issue.resolvedAt = null;

        issues.add(issue);
        save(KEY_ISSUES, issues);
        return issue;
    }

    // ==================== POMOĆNE METODE ====================

    private <T> List<T> loadOrSeed(String prefKey, String assetPath, Type listType) {
        String saved = prefs.getString(prefKey, null);
        if (saved != null) {
            List<T> parsed = gson.fromJson(saved, listType);
            if (parsed != null) return parsed;
        }
        String rawJson = readAssetText(assetPath);
        List<T> seeded = gson.fromJson(rawJson, listType);
        if (seeded == null) seeded = new ArrayList<>();
        save(prefKey, seeded);
        return seeded;
    }

    private void save(String prefKey, Object data) {
        prefs.edit().putString(prefKey, gson.toJson(data)).apply();
    }

    private String readAssetText(String assetPath) {
        StringBuilder sb = new StringBuilder();
        try (InputStream is = appContext.getAssets().open(assetPath);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        } catch (IOException e) {
            e.printStackTrace();
            return "[]";
        }
        return sb.toString();
    }

    public static long parseIso(String iso) {
        if (iso == null) return 0L;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat(ISO_PATTERN, Locale.US);
            Date date = sdf.parse(iso);
            return date != null ? date.getTime() : 0L;
        } catch (ParseException e) {
            return 0L;
        }
    }

    public static String formatIso(long millis) {
        SimpleDateFormat sdf = new SimpleDateFormat(ISO_PATTERN, Locale.US);
        return sdf.format(new Date(millis));
    }
}