# HisabPro — Personal Expense Tracker (হিসাবপ্রো)

A production-ready, offline-first Android personal finance application built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, **Room Database**, **DataStore**, and **Navigation Compose**.

## Key Features
- **Bilingual UI**: Bengali (`বাংলা`, default) & English with instant in-app switching.
- **Exact Integer Poisha Accounting**: `100 Poisha = ৳1` to avoid floating-point rounding errors.
- **Multi-User Local Auth & Security**: Email registration, login, password reset (salted SHA-256), 4-digit App PIN lock, and Android `BiometricPrompt` lock.
- **Dashboard**: Total balance, monthly income/expense/savings, month navigation, quick actions, wallet summary carousel, budget progress, savings progress, Income vs Expense chart, Expense breakdown donut, and recent transactions.
- **Transactions**: Full CRUD for Income, Expense, Refund, and linked Wallet Transfers (transfers excluded from income/expense). Date grouping, search, category/wallet/type filters, sorting, and delete confirmation.
- **Wallets**: Cash, Bank Account, bKash, Nagad, Rocket, and custom wallets with live balances and wallet transaction history.
- **Budgets**: Monthly overall and category budgets with progress bars, history, and **deduplicated** local notifications at `70%`, `90%`, and `100%`.
- **Savings Goals**: Target amount, target date, deposit/withdraw allocations tracked separately from expenses, allocation history, and goal completion notification.
- **Loans & Dues**: Money Lent & Money Borrowed, partial/full repayments, remaining balance, and payment history excluded from income/expense.
- **Recurring Transactions**: Daily, Weekly, Monthly, and Yearly rules generating each occurrence **at most once** using a unique `occurrenceId`.
- **Calendar View**: Monthly grid with daily income/expense indicators and net daily balance.
- **Reports & Exports**: Daily, Weekly, Monthly, Yearly, and Custom date ranges with 5 Compose Canvas charts and real **PDF**, **CSV (UTF-8 BOM)**, and **Excel (`.xlsx`)** export via `FileProvider`.
- **Offline Sync Queue & Backup**: Every local change is stored immediately in Room with record `version`, `updatedAt`, and a `sync_queue` entry. Full **JSON Backup & Restore** is built into Settings.

## Connecting Firebase Later (Optional)
Firebase setup was skipped during initial build, so HisabPro runs fully offline on Room DB right now. To enable Firebase Realtime Database / Firestore cloud sync:
1. Create a project in the [Firebase Console](https://console.firebase.google.com/) and register package `com.aistudio.hisabpro.kqzmvr`.
2. Download `google-services.json` and place it inside `app/`.
3. Enable **Authentication** (Email/Password and/or Google Sign-In) and **Realtime Database**.
4. Deploy `database.rules.json` from the project root:
   ```bash
   firebase deploy --only database
   ```
5. Uncomment the Firebase dependencies in `app/build.gradle.kts` and connect your remote sync worker to flush `sync_queue`.

## Build Instructions

### Signed Release APK
```bash
export KEYSTORE_PATH=/path/to/your-release-key.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password
./gradlew :app:assembleRelease
```
Output: `app/build/outputs/apk/release/app-release.apk`

### Signed Android App Bundle (AAB for Google Play)
```bash
./gradlew :app:bundleRelease
```
Output: `app/build/outputs/bundle/release/app-release.aab`

### Run Unit Tests
```bash
./gradlew :app:testDebugUnitTest
```
