package rs.etf.vd263337m.gear_hub_mobile;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

import rs.etf.vd263337m.gear_hub_mobile.data.DataRepository;
import rs.etf.vd263337m.gear_hub_mobile.model.Equipment;
import rs.etf.vd263337m.gear_hub_mobile.model.IssueReport;
import rs.etf.vd263337m.gear_hub_mobile.model.Rental;
import rs.etf.vd263337m.gear_hub_mobile.model.User;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Instrumentirani testovi repozitorijuma za završene funkcionalnosti:
 * prijava, registracija, katalog/rezervacija i prijava problema.
 */
@RunWith(AndroidJUnit4.class)
public class DataRepositoryCompletedFeaturesTest {

    private DataRepository repo;

    @Before
    public void setUp() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        repo = DataRepository.getInstance(context);
        repo.resetToDefaults();
    }

    @Test
    public void login_acceptsValidUserAndRejectsInvalidOrAdmin() {
        assertNull(repo.getCurrentUser());

        User invalid = repo.login("marko.m", "pogresna");
        assertNull(invalid);
        assertNull(repo.getCurrentUser());

        // Administratorski nalog ne sme da se prijavi u mobilnu aplikaciju za korisnika
        User admin = repo.login("admin", "Admin1234!");
        assertNull(admin);

        // Ispravan korisnik (sa razmacima oko korisničkog imena)
        User valid = repo.login("  marko.m  ", "User123!");
        assertNotNull(valid);
        assertEquals("usr-003", valid.id);
        assertNotNull(repo.getCurrentUser());
        assertEquals("marko.m", repo.getCurrentUser().username);

        repo.logout();
        assertNull(repo.getCurrentUser());
    }

    @Test
    public void register_createsUserAndRejectsDuplicateUsernameCaseInsensitively() {
        User duplicate = repo.register("Test", "Korisnik", "+381 60 111 222",
                "test@student.etf.bg.ac.rs", "MARKO.M", "Lozinka123!");
        assertNull(duplicate);

        User created = repo.register("Nikola", "Nikolić", "+381 64 987 6543",
                "nn20260200@student.etf.bg.ac.rs", "nikola.n", "Tajna123!");
        assertNotNull(created);
        assertEquals("USER", created.role);
        assertEquals("nikola.n", created.username);

        User loggedIn = repo.login("nikola.n", "Tajna123!");
        assertNotNull(loggedIn);
        assertEquals(created.id, loggedIn.id);
    }

    @Test
    public void catalogAndReservation_checksAvailabilityAndPreventsOverlaps() {
        List<Equipment> all = repo.getAllEquipment();
        List<Equipment> catalog = repo.getCatalogEquipment();
        assertEquals(8, all.size());
        // eq-003 (MAINTENANCE) i eq-007 (DISABLED) su isključeni iz getCatalogEquipment()
        assertEquals(6, catalog.size());

        assertNotNull(repo.login("marko.m", "User123!"));

        long startMs = DataRepository.parseIso("2026-12-15T10:00:00");
        long endMs = DataRepository.parseIso("2026-12-15T12:00:00");

        assertTrue(repo.isSlotAvailable("eq-002", startMs, endMs));
        Rental created = repo.createReservation("eq-002", startMs, endMs);
        assertNotNull(created);
        assertEquals("RESERVED", created.status);
        assertEquals("eq-002", created.equipmentId);

        // Isti ili delimično preklopljeni termin mora biti odbijen
        assertFalse(repo.isSlotAvailable("eq-002", startMs, endMs));
        assertNull(repo.createReservation("eq-002", startMs, endMs));

        long overlapStart = DataRepository.parseIso("2026-12-15T11:00:00");
        long overlapEnd = DataRepository.parseIso("2026-12-15T13:00:00");
        assertFalse(repo.isSlotAvailable("eq-002", overlapStart, overlapEnd));
        assertNull(repo.createReservation("eq-002", overlapStart, overlapEnd));

        // Oprema na održavanju / isključena ili neispravan opseg vremena
        assertFalse(repo.isSlotAvailable("eq-003", startMs, endMs));
        assertFalse(repo.isSlotAvailable("eq-007", startMs, endMs));
        assertFalse(repo.isSlotAvailable("eq-002", endMs, startMs));
    }

    @Test
    public void reportIssue_requiresLoggedInUserAndNonEmptyDescription() {
        // Bez prijavljenog korisnika vraća null
        assertNull(repo.reportIssue("eq-002", null, "Opis kvara", "content://img/1"));

        assertNotNull(repo.login("marko.m", "User123!"));

        // Prazan opis vraća null
        assertNull(repo.reportIssue("eq-002", null, "   ", "content://img/1"));

        IssueReport created = repo.reportIssue(
                "eq-002", null, "Prekida signal na predajniku.", "content://media/image/42");
        assertNotNull(created);
        assertEquals("eq-002", created.equipmentId);
        assertEquals("usr-003", created.reportedByUserId);
        assertEquals("OPEN", created.status);
        assertEquals("PENDING", created.adminDecision);
        assertEquals("content://media/image/42", created.photoUrl);
    }

    @Test
    public void pickupActiveReturnLifecycle_enforcesOneHourRuleAndRequiredPhoto() {
        assertNotNull(repo.login("marko.m", "User123!"));

        long now = System.currentTimeMillis();
        // Rezervacija za 3 sata od sada -> preuzimanje još nije moguće
        Rental futureRental = repo.createReservation(
                "eq-004", now + 3L * 3600_000L, now + 5L * 3600_000L);
        assertNotNull(futureRental);
        assertFalse(repo.canConfirmPickup(futureRental));
        assertFalse(repo.confirmPickup(futureRental.id));

        // Rezervacija koja počinje za 30 minuta -> preuzimanje je dozvoljeno
        Rental readyRental = repo.createReservation(
                "eq-002", now + 30L * 60_000L, now + 150L * 60_000L);
        assertNotNull(readyRental);
        assertTrue(repo.canConfirmPickup(readyRental));
        assertTrue(repo.confirmPickup(readyRental.id));

        Rental active = repo.getRentalById(readyRental.id);
        assertNotNull(active);
        assertEquals("ACTIVE", active.status);
        assertEquals("RENTED", repo.getEquipmentById("eq-002").status);

        // Vraćanje bez fotografije mora biti odbijeno
        assertNull(repo.returnEquipment(readyRental.id, "   "));
        assertEquals("ACTIVE", repo.getRentalById(readyRental.id).status);

        // Vraćanje sa fotografijom završava iznajmljivanje i vraća opremu u AVAILABLE
        Rental completed = repo.returnEquipment(readyRental.id, "file:///returns/proof.jpg");
        assertNotNull(completed);
        assertEquals("COMPLETED", completed.status);
        assertNotNull(completed.totalPrice);
        assertEquals("file:///returns/proof.jpg", completed.returnPhotoUrl);
        assertEquals("AVAILABLE", repo.getEquipmentById("eq-002").status);
    }

    @Test
    public void profileUpdateAndPasswordChange_persistsAndAllowsRelogin() {
        assertNotNull(repo.login("marko.m", "User123!"));

        boolean updated = repo.updateCurrentUserProfile(
                "Marko", "Marković-Novi", "+381 64 999 8888", "marko.novi@etf.bg.ac.rs", "NovaLozinka123!");
        assertTrue(updated);

        User current = repo.getCurrentUser();
        assertNotNull(current);
        assertEquals("Marković-Novi", current.lastName);
        assertEquals("+381 64 999 8888", current.phone);
        assertEquals("marko.novi@etf.bg.ac.rs", current.email);

        repo.logout();
        assertNull(repo.login("marko.m", "User123!"));
        assertNotNull(repo.login("marko.m", "NovaLozinka123!"));
    }
}
