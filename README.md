# Where Did It Go?

An Android personal-finance app for tracking transactions, accounts, budgets, and debts. Ledger data is stored in the app's local Room database. Android cloud backup and device-transfer backup are disabled for app data; export a CSV from Settings if you need a portable copy.

## Build a debug APK

Open the project in Android Studio or run:

```sh
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Debug builds are for development and direct testing, not store submission.

## Network and voice services

Finance headlines are fetched from the Google News RSS feed over HTTPS. Voice commands use Android's installed speech-recognition service and may be processed by that provider according to the device's settings. The app has no configured Gemini key, Firebase backend, sign-in service, or custom finance API.

## Prepare a store release

Before publishing, choose the permanent package ID, app branding, and privacy-policy contact details. Keep the package ID unchanged after the first store release and increment `versionCode` for each update.

The release signing configuration expects a private upload keystore with alias `upload`. Supply its path with `KEYSTORE_PATH` and its passwords through `STORE_PASSWORD` and `KEY_PASSWORD`. Keep the keystore and passwords outside the repository. Never submit the debug APK as a store release.
