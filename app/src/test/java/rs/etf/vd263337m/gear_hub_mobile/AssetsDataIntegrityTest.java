package rs.etf.vd263337m.gear_hub_mobile;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import org.junit.Test;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import rs.etf.vd263337m.gear_hub_mobile.model.Equipment;
import rs.etf.vd263337m.gear_hub_mobile.model.IssueReport;
import rs.etf.vd263337m.gear_hub_mobile.model.Rental;
import rs.etf.vd263337m.gear_hub_mobile.model.User;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Proverava konzistentnost lokalnih JSON podataka i postojanje svih priloženih slika u assets/.
 */
public class AssetsDataIntegrityTest {

    private final Gson gson = new Gson();

    private File resolveAssetsDir() {
        File direct = new File("src/main/assets");
        if (direct.isDirectory()) return direct;
        File fromRoot = new File("app/src/main/assets");
        if (fromRoot.isDirectory()) return fromRoot;
        throw new IllegalStateException("Assets folder nije pronađen iz direktorijuma: "
                + new File(".").getAbsolutePath());
    }

    private <T> List<T> loadList(String relativeJsonPath, Type listType) throws IOException {
        File file = new File(resolveAssetsDir(), relativeJsonPath);
        assertTrue("Nedostaje JSON fajl: " + file.getPath(), file.isFile());
        try (FileReader reader = new FileReader(file, StandardCharsets.UTF_8)) {
            List<T> data = gson.fromJson(reader, listType);
            assertNotNull(data);
            return data;
        }
    }

    @Test
    public void usersJson_hasExpectedSeededAccountsAndUniqueUsernames() throws IOException {
        List<User> users = loadList("data/users.json", new TypeToken<List<User>>() {}.getType());
        assertFalse(users.isEmpty());

        Set<String> usernames = new HashSet<>();
        boolean hasMarko = false;
        boolean hasAdmin = false;

        for (User u : users) {
            assertNotNull(u.id);
            assertNotNull(u.username);
            assertNotNull(u.password);
            assertTrue("Duplikat korisničkog imena: " + u.username,
                    usernames.add(u.username.toLowerCase()));

            if ("marko.m".equals(u.username) && "User123!".equals(u.password) && "USER".equals(u.role)) {
                hasMarko = true;
            }
            if ("ADMIN".equals(u.role)) {
                hasAdmin = true;
            }
        }
        assertTrue("Nedostaje test nalog marko.m", hasMarko);
        assertTrue("Nedostaje ADMIN nalog", hasAdmin);
    }

    @Test
    public void equipmentJson_hasValidFieldsAndExistingAssetImages() throws IOException {
        List<Equipment> equipmentList = loadList("data/equipment.json", new TypeToken<List<Equipment>>() {}.getType());
        assertFalse(equipmentList.isEmpty());

        Set<String> validStatuses = new HashSet<>(Arrays.asList("AVAILABLE", "RENTED", "MAINTENANCE", "DISABLED"));
        Set<String> ids = new HashSet<>();
        File assetsDir = resolveAssetsDir();

        for (Equipment eq : equipmentList) {
            assertNotNull(eq.id);
            assertTrue("Duplikat ID opreme: " + eq.id, ids.add(eq.id));
            assertNotNull(eq.name);
            assertTrue("Cena po satu mora biti > 0 za " + eq.id, eq.hourlyRate > 0);
            assertTrue("Nevažeći status opreme: " + eq.status, validStatuses.contains(eq.status));
            assertNotNull(eq.photoUrl);

            String relPhoto = eq.photoUrl.startsWith("assets/")
                    ? eq.photoUrl.substring("assets/".length())
                    : eq.photoUrl;
            File imgFile = new File(assetsDir, relPhoto);
            assertTrue("Nedostaje slika opreme: " + imgFile.getPath(), imgFile.isFile());
        }
    }

    @Test
    public void rentalsAndIssuesJson_referenceValidUsersAndEquipment() throws IOException {
        List<User> users = loadList("data/users.json", new TypeToken<List<User>>() {}.getType());
        List<Equipment> equipmentList = loadList("data/equipment.json", new TypeToken<List<Equipment>>() {}.getType());
        List<Rental> rentals = loadList("data/rentals.json", new TypeToken<List<Rental>>() {}.getType());
        List<IssueReport> issues = loadList("data/issues.json", new TypeToken<List<IssueReport>>() {}.getType());

        Set<String> userIds = new HashSet<>();
        for (User u : users) userIds.add(u.id);

        Set<String> equipmentIds = new HashSet<>();
        for (Equipment eq : equipmentList) equipmentIds.add(eq.id);

        for (Rental r : rentals) {
            assertTrue("Nepoznat userId u rental " + r.id, userIds.contains(r.userId));
            assertTrue("Nepoznat equipmentId u rental " + r.id, equipmentIds.contains(r.equipmentId));
        }
        for (IssueReport issue : issues) {
            assertTrue("Nepoznat reportedByUserId u issue " + issue.id, userIds.contains(issue.reportedByUserId));
            assertTrue("Nepoznat equipmentId u issue " + issue.id, equipmentIds.contains(issue.equipmentId));
        }
    }
}
