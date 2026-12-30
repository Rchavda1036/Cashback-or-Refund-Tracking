# PayBack Tracker

**Download Latest APK:** [Download PayBackTracker-v1.3.0.apk](https://github.com/Rchavda1036/Cashback-or-Refund-Tracking/releases/download/v1.3.0/PayBackTracker-v1.3.0.apk)

A lightweight, 100% offline-first Android utility app for tracking cashback, refunds, reward vouchers, and personal money lent — built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Clean Architecture + MVVM**.

**Created by Roniapps**

---

## Key Highlights

- **Zero Sensitive Permissions & Zero Network Access:** No `READ_SMS`, `RECEIVE_SMS`, `READ_CONTACTS`, `BIND_NOTIFICATION_LISTENER_SERVICE`, Accessibility, Storage, `INTERNET`, or `ACCESS_NETWORK_STATE` permissions. Zero ads, zero analytics, zero cloud SDKs.
- **Offline Smart SMS Paste & Share Parser:**
  - Tap **Paste SMS / Message** on the Add Entry screen to parse clipboard text offline and auto-fill type, platform, amount, Order ID/PNR, support ticket ID, account ending, and date.
  - Select any SMS, email, or WhatsApp message and tap **Share → PayBack Tracker** (`ACTION_SEND`, `text/plain`) to pre-fill a new entry or match an existing open entry.
- **Permission-Free Contact Picker:** Money Lent uses Android's native `ContactsContract` picker (`ACTION_PICK`) to return only the selected display name without requesting `READ_CONTACTS`.
- **Hardware-Backed Encryption:**
  - **SQLCipher (AES-256)** encrypted Room database, initialized strictly off the main UI thread.
  - **AndroidKeyStore Envelope Encryption:** Non-exportable AES-256-GCM master key (StrongBox-preferred with TEE fallback) wrapping the SQLCipher passphrase and a fast in-memory AES-256-GCM field/file DEK.
  - **Field-Level Encryption:** `receiveInAccount`, `cardLast4`, preferences, and receipt/PDF attachments are encrypted with AES-256-GCM (only nickname + last 4 digits stored — never full card numbers, CVVs, or PINs).
- **8 Accent Color Themes & 120fps Polish:** Light / Dark / System modes plus 8 animated accent palettes (`Teal`, `Indigo`, `Ocean`, `Emerald`, `Violet`, `Amber`, `Rose`, `Mono`), GPU-composited animations, saveable navigation back stack with Android 13+ predictive back support, virtualized `LazyColumn`/`LazyVerticalGrid` layouts for 10,000+ entries, cached day-start status checks, responsive `NavigationRail` on wide screens (`>= 600dp`), full landscape support, and zero `screenOrientation` locks.
- **Encrypted Backups & CSV Export:** Password-protected `.enc` JSON backups (PBKDF2WithHmacSHA256, 150k iterations + AES-256-GCM, carrying `Created by Roniapps` metadata) and RFC-4180 CSV export with warning dialog and formula-injection neutralization.
- **Modern Adaptive Icon:** Deep slate-teal geometric wallet/card icon with rupee mark and circular return arrow, including PNG fallbacks (`mdpi`–`xxxhdpi`) and an Android 13+ monochrome themed icon.
- **Privacy Compliance (GDPR / India DPDP Act / CCPA):** Android Auto Backup & device-transfer exclusions, optional `BiometricPrompt` App Lock, Privacy & Legal notice, and one-tap **Delete All Local Data & Reset Encryption Keys**.

---

## Architecture

```
app/src/main/java/com/roniapps/paybacktracker/
├── di/AppContainer.kt                  # Lightweight manual DI with off-main-thread crypto/DB init
├── domain/                             # Pure Kotlin (zero Android imports)
│   ├── model/                          # Enums, TrackerEntry, AccountItem, AppSettings, DTOs
│   ├── repository/                     # Repository interfaces
│   └── matcher/                        # SmartMessageParser, TransactionMatcherEngine, DefaultSeedData
├── data/
│   ├── crypto/                         # KeystoreCryptoManager (envelope + PBKDF2 backup), FieldEncryptor, Hashing
│   ├── db/                             # Indexed Room entities, DAOs, Converters, SQLCipher AppDatabase
│   ├── preferences/                    # Async AES-256-GCM encrypted preferences store
│   ├── storage/                        # EncryptedAttachmentStorage (app-private AES-256-GCM blobs)
│   ├── backup/                         # BackupManager (.enc export/import + formula-safe CSV formatter)
│   └── repository/                     # TrackerRepositoryImpl, AccountRepositoryImpl
└── ui/
    ├── theme/                          # Minimalist Light/Dark/System Material 3 palette & motion tokens
    ├── components/                     # Lightweight AppIcons, StatusPill, Formatters, BiometricLockOverlay, responsive Nav shell
    ├── home/                           # HomeViewModel, HomeScreen, CompactTableView, MinimalCardView, Bottom Sheets
    ├── accounts/                       # AccountsViewModel, AccountsScreen (encrypted vault, adaptive grid)
    └── settings/                       # SettingsViewModel, SettingsScreen, BackupDialogs, PrivacyScreen
```

---

## Build & Test Commands

Requires JDK 17+ and Android SDK (API 35). Supports Android 7.0+ (`minSdk 24`) across `armeabi-v7a`, `arm64-v8a`, and `x86_64`.

```bash
# Run JVM unit tests (SmartMessageParser, TransactionMatcherEngine, backup encryption, CSV escaping)
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Build signed universal release APK (v1 + v2 + v3 signing via env vars or keystore.properties)
./gradlew assembleRelease
```

---

## How to Publish a New APK Release

GitHub Actions (`.github/workflows/release.yml`) automatically runs unit tests, builds the signed universal release APK (`armeabi-v7a`, `arm64-v8a`, `x86_64`, `minSdk 24`, v1 + v2 + v3 signing), verifies signatures with `apksigner`, and publishes `PayBackTracker-v<versionName>.apk` to **GitHub Releases** whenever:

- Changes are pushed to `main` (or `master`), or
- You click **Run workflow** under **Actions → Build and Publish Signed APK Release**.

Required GitHub Actions repository secrets for consistent in-place updates:
- `ANDROID_KEYSTORE_BASE64`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

---

## Encryption Design Notes

1. **Key Hierarchy:**
   - `payback_master_kek_v1` in `AndroidKeyStore` (AES-256-GCM, StrongBox-preferred).
   - Wrapped random 32-byte SQLCipher passphrase (`noBackupFilesDir/keystore_envelope/db_passphrase.bin`).
   - Wrapped random 32-byte field/attachment DEK (`noBackupFilesDir/keystore_envelope/field_dek.bin`).
2. **Envelope Performance:** Unwrapping the DEK once off the main thread avoids Binder IPC overhead per row when rendering 10,000+ entries.
3. **Backup Format (`.enc`):** `PBKENC01` (8-byte magic) + 16-byte random salt + 12-byte GCM IV + AES-256-GCM ciphertext (with magic + salt bound as AAD). Key derived via `PBKDF2WithHmacSHA256` (150,000 iterations).
4. **Right to Erase:** Closes Room DB, deletes DB/WAL/SHM/journal files, wipes `proofs/` and `proof_preview/` cache, deletes encrypted preferences, deletes envelope key files, removes `payback_master_kek_v1` from `AndroidKeyStore`, zeroes in-memory keys, and re-initializes a fresh seeded encrypted database.

---

*Created by Roniapps*
