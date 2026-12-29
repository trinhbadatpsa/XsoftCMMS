# Startup Benchmark

## Prerequisites
- Physical device (Pixel 6 or equivalent, Android 14 / API 34).
- Install the debug APK (`./gradlew :app:installDebug`) and also measure a signed release APK (`./gradlew :app:assembleRelease`).
- Keep the screen unlocked and do not run from an emulator when recording production targets.

## Cold Start (3× median)
```bash
adb shell am force-stop com.aistudio.xsoftcmms.q7v2nm
adb shell am start -W -n com.aistudio.xsoftcmms.q7v2nm/com.example.MainActivity
```
Record `TotalTime` from 3 consecutive runs and take the median.

## Warm Start (3× median)
Leave the app in memory (press Home), then launch again:
```bash
adb shell am start -W -n com.aistudio.xsoftcmms.q7v2nm/com.example.MainActivity
```
Record `TotalTime` from 3 consecutive runs and take the median.

## Frame Drop (Jank)
Reset stats, scroll through Dashboard → Operations → Equipment → Maintenance, then inspect:
```bash
adb shell dumpsys gfxinfo com.aistudio.xsoftcmms.q7v2nm reset
# Interact with the app for ~30 seconds
adb shell dumpsys gfxinfo com.aistudio.xsoftcmms.q7v2nm framestats | grep "Janky frames"
```

## Baseline Profile (Recommended Before Play Release)
1. Add a `:baselineprofile` Macrobenchmark module to `settings.gradle.kts`:
   ```kotlin
   include(":baselineprofile")
   ```
2. Generate profile rules on a connected API 33+ device:
   ```bash
   ./gradlew :baselineprofile:pixel6Api34BenchmarkAndroidTest
   ```
3. Copy the generated `baseline-prof.txt` into `app/src/main/baseline-prof.txt`.
4. Rebuild the release bundle/APK and re-measure cold start to verify improvement.

## Recorded Results Template
| Metric | Debug (Median) | Release (Median) | Target | Status |
|---|---|---|---|---|
| Cold start | _pending device run_ | _pending device run_ | < 1.5s | Pending |
| Warm start | _pending device run_ | _pending device run_ | < 500ms | Pending |
| Janky frames | _pending device run_ | _pending device run_ | < 5% | Pending |
