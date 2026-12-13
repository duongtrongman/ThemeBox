# ThemeBox – MTZ import edition

This project has been updated to recognize Xiaomi MIUI `.mtz` theme packages.

## MTZ workflow

1. Open ThemeBox and go to **Đã nhập**.
2. Choose **Nhập thêm gói Theme từ bộ nhớ** and select a `.mtz` file.
3. ThemeBox stores the original MTZ file unchanged and reads limited metadata/preview assets.
4. Open the imported item and tap **Chia sẻ MTZ để nhập vào Themes**.
5. If Xiaomi Themes is not offered in Android's share sheet, save the MTZ and use the import option inside Xiaomi Themes if that option exists in the installed ROM/app version.

**Important:** ThemeBox is an ordinary third-party app. It cannot silently install or apply MIUI system themes. Whether manual MTZ import is available depends on Xiaomi Themes version, ROM region, account/permission state, and Xiaomi policy. The app does not bypass those restrictions.

## Build APK

Requirements: Android Studio, JDK 17, Android SDK Platform 36 (including the compile SDK minor API requested by the Gradle file).

1. Open this project folder in Android Studio.
2. Let Gradle sync and install any missing SDK components.
3. Build > Build Bundle(s) / APK(s) > Build APK(s).
4. Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.

The build was not run in the editing environment because it has no Android SDK and could not download the Gradle distribution. Please build and test on Android Studio before installing on the phone.
