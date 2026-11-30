# Gear Hub Mobile (ETF Oprema)

Android mobile application (`rs.etf.vd263337m.gear_hub_mobile`) for organizing, reserving, tracking, and maintaining university technical equipment (cameras, microphones, laptops, audio recorders, projectors, and accessories) at the **School of Electrical Engineering (ETF), University of Belgrade** — built for the *User Interface Programming (13M111PKI)* course.

> **Scope:** This repository implements the **User (`Korisnik`) mobile client**. Administrator workflows are separated onto the companion web interface.

---

## Design & Engineering Emphasis

The primary focus of this project is **clean, faithful User Interface (UI) and User Experience (UX) engineering** translated directly from the interactive prototype (`Mobilna aplikacija.pdf`) into native Android XML Views and Java:

- **Prototype-Faithful Academic Visual Identity:** Consistent light theme featuring ETF navy (`#16325C` / `#0F2443`), gold accent dividers (`#D4A017`), crisp bordered cards, structured data tables, semantic status indicators (green, amber, red), and a persistent 5-tab bottom navigation bar (**Katalog**, **Termini**, **Aktivno**, **Kvar**, **Profil**).
- **Real Validation Over Prototype Stubs:** Prototype-only error-simulation buttons were intentionally excluded and replaced with real, reactive validation states — inline red error banners, highlighted input borders that preserve user input for correction, and blocked/disabled actions until prerequisites (such as attaching return proof photos) are satisfied.
- **Responsive Edge-to-Edge & Keyboard Handling:** Proper `WindowInsetsCompat` (`systemBars() | ime()`) handling ensures forms resize cleanly above the software keyboard and temporarily hide the bottom navigation bar while typing.
- **Consistent End-to-End Business Rules:** All UI flows are backed by local persistence and enforce domain constraints (preventing overlapping reservations, blocking past time slots on the current day, enforcing the 1-hour pickup window, live rental cost calculation, and mandatory photo evidence on return).

---

## Implemented Features

1. **Authentication & Session Management (`ui/auth/`)**
   - Login screen (`LoginActivity`) with automatic session restoration (`getCurrentUser()`), `USER`-role enforcement (administrator accounts are rejected on mobile), and inline error feedback that preserves entered credentials.
   - Registration screen (`RegisterActivity`) with required-field checks, email format validation (`Patterns.EMAIL_ADDRESS`), minimum 6-character password rule, duplicate-username detection, and auto-scroll to error banners.
2. **Equipment Catalog & Availability Calendar (`ui/catalog/`)**
   - Searchable catalog (`CatalogFragment`, `EquipmentAdapter`) excluding disabled devices, with live filtering by equipment name and type, cached asset thumbnails (`AssetImageLoader`), and availability badges (`DOSTUPNO`, `NA ODRŽAVANJU`).
   - Equipment details (`EquipmentDetailFragment`) with a `DatePickerDialog` (past dates disabled), 2-hour daily availability slots (`10:00 – 20:00`), automatic graying-out of past slots on the current day, and overlap-free reservation creation.
3. **Reservations & Pickup (`ui/reservations/`)**
   - Chronological reservation list (`ReservationsFragment`, `ReservationAdapter`) distinguishing ready-for-pickup slots (`SPREMNO ZA PREUZIMANJE`, within 1 hour of start time) from scheduled future slots (`ZAKAZANO`, button disabled).
   - Empty-state card when no active reservations exist.
4. **Active Rental Tracking & Mandatory-Photo Return (`ui/active/`)**
   - Live active rental view (`ActiveRentalFragment`) updating elapsed usage duration and running cost every 5 seconds via a lifecycle-safe `Handler` (`onResume()` / `onPause()` / `onDestroyView()`).
   - Return equipment flow (`ReturnEquipmentFragment`) enforcing mandatory condition photography before completion — supports both camera capture (`TakePicturePreview`, saved as JPEG in internal storage) and gallery selection (`GetContent`), updating final duration and billing before completing the rental.
5. **Rental History (`ui/reservations/HistoryFragment`)**
   - Read-only table of completed rentals sorted newest-first, with confirmation banners after equipment return and a clean empty state.
6. **Issue Reporting (`ui/issue/`)**
   - Fault/damage report form (`ReportIssueFragment`) with equipment selector (`Spinner`), problem description, gallery image attachment (`GetContent` + readable filename resolution via `OpenableColumns.DISPLAY_NAME`), and a post-submission summary card.
7. **User Profile & Password Management (`ui/profile/`)**
   - Personal details editor (`ProfileFragment`) with full-name splitting, email validation, password change (requiring current password verification and minimum length), saved confirmation summary, and full back-stack clearing logout.

---

## Project Structure

```text
app/src/main/
├── assets/
│   ├── data/                  # Seed JSON data (users, equipment, rentals, issues)
│   └── images/                # Equipment, issue, and return sample photos
├── java/rs/etf/vd263337m/gear_hub_mobile/
│   ├── MainActivity.java      # Fragment host + 5-tab bottom bar + IME handling
│   ├── data/
│   │   └── DataRepository.java
│   ├── model/                 # User, Equipment, Rental, IssueReport
│   ├── util/                  # AssetImageLoader (LruCache), FormatUtils
│   └── ui/
│       ├── auth/              # LoginActivity, RegisterActivity
│       ├── catalog/           # CatalogFragment, EquipmentAdapter, EquipmentDetailFragment
│       ├── reservations/      # ReservationsFragment, ReservationAdapter, HistoryFragment
│       ├── active/            # ActiveRentalFragment, ReturnEquipmentFragment
│       ├── issue/             # ReportIssueFragment
│       └── profile/           # ProfileFragment
└── res/
    ├── drawable/              # Custom ETF button, card, banner, tab, and input shapes
    ├── layout/                # Activity, Fragment, item row, and bottom nav XMLs
    └── values/                # Palette colors, strings, light-enforced Material 3 theme
```

---

## Local Persistence

No external database server is required. On first launch, `DataRepository` seeds data from `assets/data/*.json` via `Gson` and persists all updates in `SharedPreferences` (`gear_hub_mobile_prefs`). Calling `DataRepository.getInstance(context).resetToDefaults()` restores the initial seed state.

---

## Demo User Accounts

Pre-seeded in `app/src/main/assets/data/users.json` (all standard mobile user accounts use password `User123!`):

| Username | Password | Role | Access |
| :--- | :--- | :--- | :--- |
| `marko.m` | `User123!` | `USER` | Mobile app (has sample active/reserved data) |
| `jovan.j` | `User123!` | `USER` | Mobile app |
| `ana.i` | `User123!` | `USER` | Mobile app |
| `petar.p` | `User123!` | `USER` | Mobile app |
| `milica.n` | `User123!` | `USER` | Mobile app |
| `admin` | `Admin1234!` | `ADMIN` | Rejected on mobile (web-only) |

---

## Tech Stack

- **Language:** Java 11
- **UI Toolkit:** Android XML Views, Material Components (`1.10.0`), AppCompat (`1.6.1`), ConstraintLayout (`2.1.4`)
- **Serialization:** Gson (`2.11.0`)
- **SDK:** Min SDK `24` (Android 7.0) / Compile & Target SDK `36`
- **Build System:** Android Gradle Plugin `9.3.3`

---

## Build & Testing

On Windows PowerShell / CMD, use `.\gradlew.bat` instead of `./gradlew`.

```bash
# Build debug APK
./gradlew assembleDebug

# Run local JVM unit tests (FormatUtilsTest, AssetsDataIntegrityTest, ExampleUnitTest)
./gradlew testDebugUnitTest

# Build and run Android instrumented & Espresso UI tests (requires device/emulator)
./gradlew connectedDebugAndroidTest

# Install debug APK on a connected device or emulator
./gradlew installDebug
```

### Test Coverage

- **Unit Tests (`app/src/test/`):**
  - `FormatUtilsTest` — currency, date/time, Serbian pluralized durations, full name formatting, and ISO timestamp round-trips.
  - `AssetsDataIntegrityTest` — schema & referential integrity across `users.json`, `equipment.json`, `rentals.json`, `issues.json`, and verification that all referenced equipment images exist in `assets/`.
- **Instrumented & Espresso UI Tests (`app/src/androidTest/`):**
  - `DataRepositoryCompletedFeaturesTest` — login/role enforcement, registration & duplicate checks, non-overlapping reservations, 1-hour pickup rule, mandatory-photo return lifecycle, issue reporting, and profile/password updates.
  - `AuthAndFlowUiTest` — end-to-end Espresso tests for login error/success states, registration validations, catalog navigation, and issue form validation.
