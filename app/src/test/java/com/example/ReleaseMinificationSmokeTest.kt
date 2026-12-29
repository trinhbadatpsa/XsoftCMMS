package com.example

/**
 * Manual Release Minification (R8) Smoke Test Checklist — NOT an automated unit test.
 *
 * Execute on a physical Android device after setting `isMinifyEnabled = true`
 * in `app/build.gradle.kts` (`buildTypes.release`):
 *
 * 1. Build release APK:
 *    `./gradlew :app:assembleRelease`
 * 2. Install release APK on device and clear logcat (`adb logcat -c`).
 * 3. Google Sign-In flow (validates Credential Manager & GoogleId reflection rules).
 * 4. Open Camera AI Vision online (validates Firebase AI Logic streaming & App Check keep rules).
 * 5. Open AR Repair Guidance (validates ARCore & CameraX keep rules).
 * 6. Trigger an offline write and reconnect (validates Firestore POJO & SyncOp keep rules).
 * 7. Inspect logcat for `ClassNotFoundException`, `NoSuchFieldException`, or `MissingTypeParameterException`.
 * 8. Verify release APK size decreased significantly (< 15 MB target where applicable).
 * 9. If any crash occurs, add `-keep` rule to `app/proguard-rules.pro`, rebuild, and repeat steps 2-8.
 * 10. Only after all checks pass, commit `isMinifyEnabled = true` and updated ProGuard rules.
 */
object ReleaseMinificationSmokeTest
