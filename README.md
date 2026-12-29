# PayBack Tracker

**Download Latest APK:** [Download app-latest.apk](https://github.com/Rchavda1036/Cashback-or-Refund-Tracking/releases/latest/download/app-latest.apk)

A lightweight, 100% offline-first Android utility app for tracking cashback, refunds, reward vouchers, and personal money lent — built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Clean Architecture + MVVM**.

**Created by Roniapps**

---

## Key Highlights

- **Zero Network Access:** Neither `android.permission.INTERNET` nor `ACCESS_NETWORK_STATE` is declared. Zero ads, zero analytics, zero cloud SDKs.
- **Hardware-Backed Encryption:**
  - **SQLCipher (AES-256)** encrypted Room database.
  - **AndroidKeyStore Envelope Encryption:** A non-exportable AES-256-GCM master key (StrongBox-preferred with TEE fallback) wraps both the SQLCipher database passphrase and a fast in-process AES-256-GCM field/file DEK.
  - **Field-Level Encryption:** `receiveInAccount`, `cardLast4`, preferences, and receipt/PDF attachments are encrypted with AES-256-GCM (only nickname + last 4 digits stored — never full card numbers, CVVs, or PINs).
- **Fast 4-Field Entry:** Only `Type`, `Platform / Person`, `Expected Amount`, and `Status` are required. Optional fields are collapsible and toggled via **Settings → Visible Modules**.
- **Compact Table & Card Views:** Virtualized `LazyColumn` rendering for 10,000+ entries with a sticky header row, sticky first column (`Platform / Person`), shared horizontal scrolling, column sorting, and smooth 180ms transitions.
- **Smart Local SMS Auto-Check:** Pure-Kotlin, on-demand `TransactionMatcherEngine` behind an `IncomingMessageSource` interface (`SmsInboxSource` active; `NotificationListenerSource` stub ready for Play Store builds). Ranks Order ID/PNR/Support ID, amount (exact/partial), masked account ending, and platform/date window with human-in-the-loop confirmation. Raw SMS text is never stored permanently.
- **Encrypted Backups & CSV Export:** Password-protected `.enc` JSON backups (PBKDF2WithHmacSHA256, 150k iterations + AES-256-GCM, carrying `Created by Roniapps` metadata). Plain CSV export requires explicit confirmation and neutralizes spreadsheet formula injection.
- **Privacy Compliance (GDPR / India DPDP Act / CCPA):** Just-in-time `READ_SMS` and `READ_CONTACTS` prompts with plain-language rationale dialogs, Android Auto Backup / device-transfer exclusions, optional `BiometricPrompt` App Lock, Privacy & Legal notice, and one-tap **Delete All Local Data & Reset Encryption Keys**.

---

## Architecture

```
app/src/main/java/com/roniapps/paybacktracker/
├── di/AppContainer.kt                  # Lightweight manual DI container (no Hilt/reflection overhead)
├── domain/                             # Pure Kotlin (zero Android imports)
│   ├── model/                          # Enums, TrackerEntry, AccountItem, AppSettings, SMS & Backup DTOs
│   ├── repository/                     # Repository interfaces
│   └── matcher/                        # IncomingMessageSource, TransactionMatcherEngine, DefaultSeedData
├── data/
│   ├── crypto/                         # KeystoreCryptoManager (envelope + PBKDF2 backup), FieldEncryptor, Hashing
│   ├── db/                             # Indexed Room entities, DAOs, Converters, SQLCipher AppDatabase
│   ├── preferences/                    # AES-256-GCM encrypted preferences store
│   ├── source/                         # SmsInboxSource, NotificationListenerSource stub, ContactsHelper
│   ├── storage/                        # EncryptedAttachmentStorage (app-private AES-256-GCM blobs)
│   ├── backup/                         # BackupManager (.enc export/import + formula-safe CSV formatter)
│   └── repository/                     # TrackerRepositoryImpl, AccountRepositoryImpl
└── ui/
    ├── theme/                          # Minimalist Light/Dark/System Material 3 palette & tabular numerals
    ├── components/                     # Lightweight AppIcons, StatusPill, Formatters, BiometricLockOverlay, Nav shell
    ├── home/                           # HomeViewModel, HomeScreen, CompactTableView, MinimalCardView, Bottom Sheets
    ├── accounts/                       # AccountsViewModel, AccountsScreen (encrypted vault)
    └── settings/                       # SettingsViewModel, SettingsScreen, BackupDialogs, PrivacyScreen
```

---

## Rebranding

Edit `app_name` (and `brand_credit` if needed) in:
`app/src/main/res/values/strings.xml`

---

## Build & Test Commands

Requires JDK 17+ and Android SDK (API 35).

```bash
# Run JVM unit tests (TransactionMatcherEngine, backup encryption, CSV escaping, domain logic)
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Build minified R8 release APK (unsigned; configure signingConfigs for store/sideload distribution)
./gradlew assembleRelease
```

---

## How to Publish a New APK Release

GitHub Actions (`.github/workflows/release.yml`) automatically builds `./gradlew assembleDebug` and updates the rolling **`latest`** GitHub Release with `app-latest.apk` whenever:

- Changes are pushed to `main` (or `master`), or
- You click **Run workflow** under **Actions → Build and Publish APK Release**.

Always download the newest APK directly from:
`https://github.com/Rchavda1036/Cashback-or-Refund-Tracking/releases/latest/download/app-latest.apk`

---

## Encryption Design Notes

1. **Key Hierarchy:**
   - `payback_master_kek_v1` in `AndroidKeyStore` (AES-256-GCM, StrongBox-preferred).
   - Wrapped random 32-byte SQLCipher passphrase (`noBackupFilesDir/keystore_envelope/db_passphrase.bin`).
   - Wrapped random 32-byte field/attachment DEK (`noBackupFilesDir/keystore_envelope/field_dek.bin`).
2. **Envelope Performance:** Unwrapping the DEK once in memory avoids Binder IPC overhead per row when rendering 10,000+ entries.
3. **Backup Format (`.enc`):** `PBKENC01` (8-byte magic) + 16-byte random salt + 12-byte GCM IV + AES-256-GCM ciphertext (with magic + salt bound as AAD). Key derived via `PBKDF2WithHmacSHA256` (150,000 iterations).
4. **Right to Erase:** Closes Room DB, deletes DB/WAL/SHM/journal files, wipes `proofs/` and `proof_preview/` cache, deletes encrypted preferences, deletes envelope key files, removes `payback_master_kek_v1` from `AndroidKeyStore`, zeroes in-memory keys, and re-initializes a fresh seeded encrypted database.

---

*Created by Roniapps*
