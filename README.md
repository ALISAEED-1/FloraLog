# FloraLog — Botanical Care & Micro-Garden Companion (Java + XML)

FloraLog is an Android application developed in **Java and XML** covering **Assignments 1, 2, 3, and 4** (Feasibility Study, Common Screens, Adapters/SQLite/Menus/Navigation, and Offline ContentProvider + Firebase Cloud Sync, Web Services + Postman Collection, WebView Mini-Browser, Instant Notification Broadcasts, and Google ML Kit OCR).

## Demo Credentials
- **Email:** `maya@floralog.app`
- **Password:** `Flora123!`
*(Or tap **Fill Demo Account** on the Login screen, or create your own local account via **Create Account**.)*

---

## Assignment 1 — Feasibility Study Summary
- **Core Idea:** Personal plant care & micro-garden journal for tracking watering cycles, room placement, sunlight needs, and care history offline and in the cloud.
- **Tech Stack:** Java 11, Android XML Layouts, Material 3 Components (`com.google.android.material`), `ConstraintLayout`, `LinearLayout`, `GridLayout`, `DrawerLayout`, `TabLayout`, `ViewPager2`, `RecyclerView`, `ListView`, `SQLiteOpenHelper`, `SharedPreferences`, `ContentProvider`, Firebase Firestore + Google Sign-In (`CredentialManager`), Retrofit + OkHttp, `WebView`, `BroadcastReceiver` + `NotificationCompat`, and Google ML Kit Text Recognition.
- **Key Risks & Limitations:** Network latency for live botanical REST lookups and cloud backup, device camera/photo clarity for nursery label OCR, and Android 13+ runtime notification permissions.
- **Open-Source Alternatives:** Jetpack Compose / Flutter (UI), Room / SQLCipher (storage), Supabase / Appwrite (backend sync), Volley / Ktor (networking), Tesseract (OCR).

---

## Assignment 2 — Common Screens & Core Android Features
| Screen | Activity & Layout | Layout Type Demonstrated |
| :--- | :--- | :--- |
| **Splash Screen** | `SplashActivity` (`activity_splash.xml`) | `ConstraintLayout` |
| **Login Screen** | `LoginActivity` (`activity_login.xml`) | `ConstraintLayout` + `LinearLayout` |
| **Registration Screen** | `RegisterActivity` (`activity_register.xml`) | `LinearLayout` inside `ScrollView` |
| **Forgot Password Screen** | `ForgotPasswordActivity` (`activity_forgot_password.xml`) | `ConstraintLayout` |
| **Reset Password Screen** | `ResetPasswordActivity` (`activity_reset_password.xml`) | `LinearLayout` |
| **Landing / Dashboard** | `DashboardActivity` (`activity_dashboard.xml`) | `DrawerLayout` + `GridLayout` (modules & 3-column stats) |
| **Profile Screen** | `ProfileActivity` (`activity_profile.xml`) | `ConstraintLayout` + `LinearLayout` |

- **Default & Alternative Resources:** All copy externalized in `res/values/strings.xml`; light botanical conservatory palette in `res/values/colors.xml` and alternative dark conservatory colors in `res/values-night/colors.xml` + `res/values-night/themes.xml` with live runtime toggle.
- **Input Validation & Intents:** Email format checks, minimum password length, confirm password matching, and explicit `Intent` navigation between all activities.

---

## Assignment 3 — Adapters, Data Source, Menus & Navigation
- **SQLite Data Source (`FloraDatabaseHelper.java`):** Local `floralog.db` with three tables (`users`, `plants`, `care_logs`) pre-seeded with 8 houseplants and 5 care entries, supporting full Create/Read/Update/Delete operations.
- **Custom Adapters:**
  - `PlantRecyclerAdapter` (`RecyclerView.Adapter`) for plant cards inside tabbed views.
  - `CareLogListAdapter` (`ArrayAdapter<CareLog>`) for classic `ListView` rows in `CareScheduleActivity`.
- **Tab Navigation (`PlantCatalogActivity`):** `TabLayout` + `ViewPager2` (`PlantTabsPagerAdapter`) switching between **All**, **Needs Water**, and **Favorites** tabs.
- **Navigation Drawer (`DashboardActivity`):** `DrawerLayout` + `NavigationView` with custom botanical header (`nav_header_main.xml`) linking Dashboard, My Plants, Care History, Add Plant, Profile, Connected & Smart Tools, Night Mode, and Logout.
- **All Three Android Menus:**
  - **Options Menu:** Toolbar menus on Dashboard (`menu_dashboard_options.xml`) and Plant Catalog (`menu_catalog_options.xml` with live `SearchView`, Sort by Name, Sort by Water Urgency, Water All Due, and Night Mode toggle).
  - **Context Menu:** Long-press any plant card (`menu_plant_context.xml`) or any Care History `ListView` item (`menu_carelog_context.xml`) to water, edit, or delete.
  - **Popup Menu:** Tap the `⋮` overflow icon on any plant card (`menu_plant_popup.xml`) to Mark as Watered, Toggle Favorite, Edit, Share Care Card, or Delete.

---

## Assignment 4 — Offline ContentProvider + Cloud Sync, Web Services, WebView, Alerts & ML Kit OCR
1. **Offline Support, Internal ContentProvider & Cloud Sync (`FloraContentProvider`, `CloudSyncRepository`, `CloudSyncActivity`):**
   - Private internal `ContentProvider` (`content://com.aistudio.floralog.kpvntq.provider/plants` and `/care_logs`) backed by SQLite + `SharedPreferences` (`SessionManager`).
   - Bidirectional **Firebase Firestore** sync (`/users/{uid}/plants` and `/users/{uid}/care_logs`) protected by zero-trust `firestore.rules` and authenticated via **Google Sign-In (Jetpack Credential Manager)**.
2. **Web Services + Postman API Testing (`BotanicalApiService`, `PlantLookupActivity`, `FloraLog_Postman_Collection.json`):**
   - Live Retrofit + OkHttp REST integration querying the Wikimedia Botanical REST API (`GET /api/rest_v1/page/summary/{title}`), with formatted JSON response inspection and 1-tap import into local SQLite via `ContentResolver`.
   - Import `FloraLog_Postman_Collection.json` directly into Postman to test all botanical endpoints and automated assertions.
3. **Embedded WebView Mini-Browser (`WebGuideActivity`, `assets/flora_guide.html`):**
   - Built-in botanical mini-browser featuring an embedded offline HTML care handbook (`file:///android_asset/flora_guide.html`), URL/search bar, quick bookmark chips, progress bar, and Back/Forward/Reload controls.
4. **In-App Instant Alerts & Notification Broadcast (`FloraNotificationHelper`, `FloraAlertReceiver`):**
   - Reusable `sendInstantAlert()` and internal `BroadcastReceiver` (`com.example.ACTION_FLORA_ALERT`) with Android 13+ `POST_NOTIFICATIONS` runtime permission handling.
5. **On-Device Google ML Kit OCR Scanner (`OcrScannerActivity`):**
   - Integrates `com.google.mlkit:text-recognition` with Android's zero-permission Photo Picker (`PickVisualMedia`) plus a built-in sample nursery tag generator to extract plant names, sunlight, and watering intervals straight into the garden database.

---

## Navigation Flow
```text
SplashActivity
  └──► LoginActivity ──► RegisterActivity ──► DashboardActivity
            │                                       ├──► Navigation Drawer & Options Menu (+ Instant Alert Broadcast)
            ├──► ForgotPasswordActivity             ├──► PlantCatalogActivity (TabLayout + ViewPager2 + RecyclerView + Menus)
            │         └──► ResetPasswordActivity    ├──► CareScheduleActivity (ListView + Custom Adapter + Context Menu)
            │                   └──► LoginActivity  ├──► ProfileActivity (Stats, Night Mode Switch, Edit Name, Logout)
            │                                       ├──► CloudSyncActivity (ContentProvider + Google Sign-In + Firestore Sync)
            │                                       ├──► PlantLookupActivity (Retrofit REST API + JSON Inspector)
            │                                       ├──► WebGuideActivity (WebView Mini-Browser + Offline HTML Guide)
            │                                       └──► OcrScannerActivity (Google ML Kit OCR Label Scanner)
            └──────────────────────────────────────────────────────────────────────────────────────────────────────────────────
```
