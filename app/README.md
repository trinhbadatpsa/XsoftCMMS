# Xsoft CMMS — Ứng dụng Android Native (Kotlin + Jetpack Compose, v7.1.0)

[![Android CI](https://github.com/trinhbadatpsa/XsoftCMMS/actions/workflows/android.yml/badge.svg?branch=main)](https://github.com/trinhbadatpsa/XsoftCMMS/actions/workflows/android.yml)
[![Version](https://img.shields.io/badge/version-7.1.0-blue.svg)](../CHANGELOG.md)
[![minSdk](https://img.shields.io/badge/minSdk-26-green.svg)](https://developer.android.com/guide/topics/manifest/uses-sdk-element)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-purple.svg)](../gradle/libs.versions.toml)
[![License](https://img.shields.io/badge/license-Proprietary-red.svg)](../LICENSE)

Ứng dụng Android native **Xsoft CMMS** (**Android 8.0+ / API 26+**) được đặt tại module Gradle `/app` (root workspace là Gradle root project của AI Studio) với **51 tệp mã nguồn Kotlin chính + 1 tệp debug-only (`src/debug/`) + 26 tệp unit test (+1 tệp instrumented test mẫu = 79 tổng cộng)**, xây dựng trên Jetpack Compose, Material Design 3, Manual DI (`AppModule`), Firebase Firestore / Auth (Credential Manager) / App Check / AI Logic / Crashlytics / Analytics, Canvas Signature Pad, AR Repair Guidance và hàng đợi đồng bộ ngoại tuyến bền vững.

- **Package / Application ID**: `com.aistudio.xsoftcmms.q7v2nm` (`namespace = "com.example"`)
- **Phiên bản**: `versionName = "7.1.0"`, `versionCode` đọc từ biến môi trường `VERSION_CODE` (mặc định `1`)
- **DI**: Manual DI qua object `AppModule` (không dùng annotation processor)
- **Gói export**: `xsoft-cmms-v7.1.0-*.tar.gz`
- **Quản trị dự án**: [LICENSE](../LICENSE) · [CHANGELOG.md](../CHANGELOG.md) · [CONTRIBUTING.md](../CONTRIBUTING.md)

> Lưu ý: `namespace = "com.example"` là chủ đích — đường dẫn package Kotlin giữ nguyên theo codebase gốc, còn `applicationId = "com.aistudio.xsoftcmms.q7v2nm"` là định danh ứng dụng phát hành trên Play Store. Hai giá trị này tách biệt theo thiết kế.

---

## Xem trước Giao diện (UI Preview Mockups)
> Các hình dưới đây là bản mockup minh họa theo giao diện Material 3 Obsidian/Gold/Crimson của ứng dụng; thay thế bằng ảnh chụp thiết bị thật sau khi nghiệm thu QA.

| Màn hình | Xem trước |
|---|---|
| Đăng nhập Google | ![Auth](../docs/screenshots/auth.jpg) |
| Dashboard + Sync Badge | ![Dashboard](../docs/screenshots/dashboard.jpg) |
| Sổ vận hành | ![Operations](../docs/screenshots/operations.jpg) |
| Thiết bị + nút AR Repair | ![Equipment](../docs/screenshots/equipment.jpg) |
| Camera AI Vision | ![AI Vision](../docs/screenshots/ai-vision.jpg) |
| AR Repair Guidance | ![AR Repair](../docs/screenshots/ar-repair.jpg) |

### Danh sách tệp Screenshot
| Tệp | Màn hình | Chú thích | Trạng thái |
|---|---|---|---|
| `docs/screenshots/auth.jpg` | Auth | Đăng nhập bằng Google qua Credential Manager | Mockup → thay sau QA |
| `docs/screenshots/dashboard.jpg` | Dashboard | Dashboard 17 hệ thống + Sync Badge ở header | Mockup → thay sau QA |
| `docs/screenshots/operations.jpg` | Operations | Sổ vận hành BM.QT.KT.04.03 + chữ ký canvas | Mockup → thay sau QA |
| `docs/screenshots/equipment.jpg` | Equipment | Danh mục thiết bị + nút AR Repair | Mockup → thay sau QA |
| `docs/screenshots/ai-vision.jpg` | AI Vision | Camera AI đọc HMI/đồng hồ | Mockup → thay sau QA |
| `docs/screenshots/ar-repair.jpg` | AR Repair | AR overlay neo theo RepairStep | Mockup → thay sau QA |

### Quy trình chụp ảnh thật
1. Cài Debug APK lên thiết bị thật (API 26+).
2. Điều hướng đến từng màn hình.
3. Chụp bằng `adb exec-out screencap -p > docs/screenshots/<name>.jpg` (hoặc công cụ screenshot của Android Studio).
4. Ghi đè file mockup tương ứng và đổi cột `Trạng thái` thành `Live (YYYY-MM-DD)`.

### Checklist cập nhật sau QA (Refresh Checklist)
- [ ] `auth.jpg` — Auth (Google Sign-In) — chụp trên thiết bị API 34
- [ ] `dashboard.jpg` — Dashboard + Sync Badge
- [ ] `operations.jpg` — Sổ vận hành (BM.QT.KT.04.03)
- [ ] `equipment.jpg` — Danh mục thiết bị + nút AR
- [ ] `ai-vision.jpg` — Camera AI Vision (`CLOUD_PRIMARY`)
- [ ] `ar-repair.jpg` — AR Repair Guidance
- [ ] Cập nhật cột `Trạng thái` thành `Live (YYYY-MM-DD)`.

---

## 1. Yêu cầu Môi trường trên Máy Cá nhân (PC / Mac / Linux)

- **JDK**: JDK 17 hoặc JDK 21 (đã xác minh với Eclipse Adoptium `21.0.13.1` trong môi trường này)
- **IDE**: Android Studio **Ladybug (2024.2.1)+** hoặc Meerkat
- **Android SDK**:
  - Android SDK Platform 36 (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26` — Android 8.0+)
  - Android SDK Build-Tools 35.0.0+
- **Gradle Wrapper**: `9.3.1` (đã xác minh bằng `./gradlew --version` — build time `2026-01-29`, `gradle/wrapper/gradle-wrapper.properties`)
- **Android Gradle Plugin (AGP)**: `9.1.1` (`gradle/libs.versions.toml`)
- **Kotlin**: `2.4.21` (`gradle/libs.versions.toml`; runtime Kotlin DSL nhúng trong Gradle 9.3.1 là `2.2.21`)
- **Compose BOM**: `2024.09.00` (`gradle/libs.versions.toml`)
- **Firebase BOM**: `35.1.0` (`gradle/libs.versions.toml`)
- **Secrets Gradle Plugin**: `2.0.1` (`gradle/libs.versions.toml`)
- **BuildConfig**: `buildFeatures.buildConfig = true` đã bật trong `app/build.gradle.kts` (cung cấp `BuildConfig.DEBUG` và `BuildConfig.IS_DEBUG`)
- **Firebase CLI**: `npm install -g firebase-tools` (để chạy `firebase emulators:exec` / `firebase deploy`)
- **Node.js**: 20+ (để chạy `firestore.test.js` với `node --test` / `npm run test:rules`)
- **Application ID**: `com.aistudio.xsoftcmms.q7v2nm`
- **Firebase / API Secrets**:
  - File `.env` ở thư mục gốc (sao chép từ `.env.example`, quản lý bởi Secrets Gradle Plugin — **không** dùng `local.properties` để lưu API key) và `app/google-services.json`.

> **Ghi chú phiên bản đã xác minh**: Các phiên bản nêu trên là giá trị ghim thực tế được xác minh trong workspace này vào ngày `2026-12-29` (`./gradlew --version` build time `2026-01-29`, `gradle/libs.versions.toml`). Tài liệu release notes:
> - Gradle 9.3.1: https://docs.gradle.org/9.3.1/release-notes.html
> - AGP 9.1.1: https://developer.android.com/build/releases/past-releases/agp-9-1-0-release-notes
> - Kotlin 2.4.21: https://kotlinlang.org/docs/whatsnew24.html
> - Firebase BOM 35.1.0: https://firebase.google.com/support/release-notes/android
> Không tự ý hạ phiên bản nếu chưa kiểm tra tương thích plugin.

### Bảo mật Secrets & Git (Secrets & Git Safety)
- **Không** commit `.env` lên Git — chỉ sao chép từ `.env.example`.
- **Không** commit keystore `*.jks` / `*.keystore`.
- `app/google-services.json` — chỉ giữ trong repo mẫu; với dự án doanh nghiệp riêng tư hãy bỏ comment dòng tương ứng trong `.gitignore`.
- Xác nhận `.gitignore` đã loại trừ: `.env`, `*.jks`, `local.properties`, `*.apk`, `*.aab`, log emulator và báo cáo test.

> `debug.keystore.base64` trong repo là keystore debug mã hóa base64 phục vụ ký debug nhất quán. Giải mã bằng `base64 -d debug.keystore.base64 > debug.keystore`. Trên máy cá nhân, Android Studio cũng tự tạo `~/.android/debug.keystore`.

### 1.1. Cấu hình Firebase Console (một lần cho mỗi dự án)

#### 1. Tạo / chọn dự án Firebase
- Firebase Console → **Add project** → đặt tên `xsoft-cmms` (hoặc tên dự án doanh nghiệp).
- Bật **Google Analytics** (khuyến nghị).

#### 2. Đăng ký ứng dụng Android
- Project Settings → **Your apps** → **Add app** → **Android**.
- Android package name: `com.aistudio.xsoftcmms.q7v2nm` (khớp `applicationId`).
- App nickname: `Xsoft CMMS Android`.

#### 3. Đăng ký SHA-1 / SHA-256 (BẮT BUỘC cho Google Sign-In)
- Lấy vân tay từ máy của bạn:
  ```bash
  # Debug (keystore trong repo hoặc ~/.android/debug.keystore)
  keytool -list -v -keystore debug.keystore \
    -alias androiddebugkey -storepass android -keypass android
  # Release
  keytool -list -v -keystore my-upload-key.jks -alias upload
  ```
- Sao chép cả **SHA-1** và **SHA-256** vào Project Settings → **Your apps** → Android app → **Add fingerprint**.
- Tải `google-services.json` mới về đặt vào `app/google-services.json`.
- Nếu bỏ qua bước này, Google Sign-In sẽ báo lỗi `ApiException: 10 (DEVELOPER_ERROR)`.

> **Kiểm tra SHA-1 trong `google-services.json`**: Sau khi tải về, mở file và xác nhận trường `oauth_client[].android_info[].certificate_hash` khớp SHA-1 của keystore (chữ thường, không dấu `:`). Lệch → `ApiException: 10`.

#### 4. Bật Google Sign-In
- Firebase Console → **Authentication** → **Sign-in method** → **Google** → **Enable**.
- Cấu hình màn hình đồng ý OAuth (email hỗ trợ, tên app, phạm vi: `email`, `profile`, `openid`).
- Đảm bảo `default_web_client_id` đã có trong `google-services.json` (được `AuthRepository.kt` dùng với `GetSignInWithGoogleOption`).

#### 5. Tạo Firestore database có tên (Named DB)
- Firebase Console → **Firestore Database** → **Create database** (Native mode, Start in production mode).
- Database ID (không dùng `(default)`): dự án này đang dùng `ai-studio-android-xsoftcmm-bbebf201-ecd9-486e-bf12-aff1da4f5c5d`. Với dự án riêng, tạo named DB (ví dụ `xsoft-cmms-prod`).

> Named database ID được đọc từ `R.string.firestore_database_id` trong `app/src/main/res/values/firebase_applet_config.xml`. Khi đổi dự án Firebase, hãy cập nhật cả resource này (và kiểm tra `AppModule.kt`).

- Region: chọn gần người dùng nhất (ví dụ `asia-southeast1`).
- Triển khai rules và indexes:
  ```bash
  firebase deploy --only firestore:rules,firestore:indexes
  ```

#### 6. Bật Firebase AI Logic
- Firebase Console → **Build** → **AI Logic** → **Get started**.
- Bật **Gemini Developer API** (không cần Vertex AI).
- Kiểm tra mô hình khả dụng: `gemini-4-hydrogen` (primary) và `gemini-3.5-flash-lite` (fallback).
- **Không** đặt Gemini API key trong `.env` — Firebase AI Logic xác thực thông qua Firebase App Check.

#### 6b. Bật Crashlytics
- Firebase Console → **Build** → **Crashlytics** → **Enable**.
- Build lại và chạy app 1 lần để xác nhận `"Crashlytics: enabled"` trong logcat.
- Kiểm tra custom keys `version_name`, `is_debug`, `vision_source` trên các ngoại lệ ghi nhận.

#### 7. Cấu hình App Check (BẮT BUỘC cho AI Vision & tăng cường bảo mật Firestore)
- Firebase Console → **Build** → **App Check** → **Apps** → chọn Android app.
- **Debug provider (dev)**: [`app/src/main/java/com/example/core/AppCheckHelper.kt`](src/main/java/com/example/core/AppCheckHelper.kt) tự cài `DebugAppCheckProviderFactory` khi `BuildConfig.DEBUG` là true. Lấy UUID debug token từ logcat (`DebugAppCheckProvider`) hoặc truyền qua intent extra `FIREBASE_APPCHECK_DEBUG_TOKEN`, sau đó thêm vào **Manage debug tokens**.
- **Release provider**: workspace hiện cài `RecaptchaAppCheckProviderFactory` sử dụng `R.string.recaptcha_site_key` từ `firebase_applet_config.xml`.

> **Ghi chú về `RecaptchaAppCheckProviderFactory`**: Workspace dùng `RecaptchaAppCheckProviderFactory` do AI Studio cấu hình mặc định. Trên Android phát hành Play Store, khuyến nghị chuyển sang **Play Integrity** (`PlayIntegrityAppCheckProviderFactory`):
> 1. Đăng ký SHA-256 release tại Firebase Console → App Check → Apps → Play Integrity.
> 2. Thay `RecaptchaAppCheckProviderFactory` bằng `PlayIntegrityAppCheckProviderFactory` trong `AppCheckHelper.kt`.
> 3. Gỡ `R.string.recaptcha_site_key` khỏi `firebase_applet_config.xml`.

- Chỉ bật Enforce App Check trên Firestore / AI Logic sau khi tất cả client đã gửi token hợp lệ.

#### 8. Xác minh triển khai
- Chạy app trên thiết bị thật, đăng nhập Google → kiểm tra Firestore có `users/{uid}` với `lastLoginAt`.
- Gọi AI Vision khi có mạng → kiểm tra `source = CLOUD_PRIMARY` (`gemini-4-hydrogen`).
- Nếu gặp `PERMISSION_DENIED`: kiểm tra lại debug token (dev) hoặc release provider key (release).

---

## 2. Kiến trúc, Điểm nhấn & Cấu trúc Thư mục (v7.1.0)

### Tính năng đã port & triển khai
- **Google Sign-In & Cloud Sync**: Jetpack Credential Manager (`GetSignInWithGoogleOption`) qua `AuthRepository` / `AuthViewModel` kết nối Cloud Firestore (named database với zero-trust per-user rules và gắn `updatedBy`).
- **Dashboard & Control Room Overview**: Tóm tắt KPI realtime cho các hệ thống kỹ thuật, trạng thái thiết bị và phiếu công việc chờ xử lý.
- **Sổ vận hành (Operations Logbook)**: Biểu mẫu động `BM.QT.KT.04.03`, đánh giá ngưỡng bất thường và bảng ký số `SignaturePadCanvas`.
- **Danh mục thiết bị (Equipment Register)**: CRUD đầy đủ, theo dõi chu kỳ bảo trì/sửa chữa và nút mở nhanh **AR Repair Guidance**.
- **Bảo trì & Phiếu công việc (Maintenance & Work Orders)**: Phiếu `PM`/`CM`/`INSPECTION`, hoàn tất checklist, khóa terminal state khi `COMPLETED`, tự động cập nhật thiết bị.
- **Camera AI Vision Scanner**: Đọc thông số HMI/đồng hồ bằng Firebase AI Logic (`gemini-4-hydrogen` với `ThinkingLevel.LOW`, tự động failover sang `gemini-3.5-flash-lite` với `ThinkingLevel.MINIMAL`), bảo vệ bởi Firebase App Check, kèm phân loại lỗi offline (`LOCAL`).
- **AR Repair Guidance (`ar_repair/{assetId}`)**: Kiểm tra ARCore tùy chọn (`ArAvailability`) kèm fallback CameraX 2D preview, neo hướng dẫn theo bước (`RepairStep`, `AnchorType`, `Vec3`), đồng bộ checklist hoàn tất lên Firestore.
- **Offline Sync Queue & Status Badge**: Giám sát mạng (`ConnectivityMonitor`), lưu bền vững `SyncOp` vào bộ nhớ trong (`context.filesDir/xsoft_sync_ops.json`) nên không mất khi app bị kill giữa drain, retry exponential backoff (`MAX_SYNC_ATTEMPTS = 5`), xử lý xung đột theo timestamp (`SyncConflictResolver`), hiển thị `SyncStatusBadge` trên thanh tiêu đề.
- **Báo cáo, Kho nhanh & Kiểm tra chéo**: Xuất báo cáo `BM.QT.KT.04.03`, kiểm kê nhanh, cross-audit và phê duyệt quy trình.

### Đa ngôn ngữ (Localization)
- Ngôn ngữ mặc định: Tiếng Anh (`app/src/main/res/values/strings.xml`).
- Tiếng Việt: `app/src/main/res/values-vi/strings.xml`.
- Ngôn ngữ theo ứng dụng (Android 13+): khai báo qua `app/src/main/res/xml/locales_config.xml` và `android:localeConfig` trong `AndroidManifest.xml` (**Cài đặt → Ứng dụng → Xsoft CMMS → Ngôn ngữ**).
- Thêm ngôn ngữ mới: tạo `values-<code>/strings.xml` và bổ sung vào `res/xml/locales_config.xml`.

### Thuật toán SyncConflictResolver
Khi drain một `SyncOp` trong hàng đợi, bộ giải quyết so sánh `local.enqueuedAt` (UTC epoch ms) với `remoteUpdatedAt`:
- `SKIP`: `remoteUpdatedAt > local.enqueuedAt` (máy chủ mới hơn; đánh dấu `CONFLICT` và bỏ qua ghi đè).
- `MERGE_FIELDS`: `remoteUpdatedAt == local.enqueuedAt && local.op == OpType.UPDATE` (trùng thời điểm khi cập nhật; hợp nhất trường thay vì ghi đè mù).
- `APPLY`: các trường hợp còn lại (bản ghi cục bộ mới hơn hoặc tạo mới).

Bảo vệ trạng thái kết thúc (terminal-state): `firestore.rules` luôn từ chối mọi cập nhật khi `WorkOrder.status` là `COMPLETED` hoặc `CANCELLED`, bất kể timestamp phía client.

### Ghi chú ProGuard / R8
`app/proguard-rules.pro` đã bao gồm keep rules cho:
- Firebase core + Firestore + serialization POJO (`com.example.data.model.**`, `SyncOp`, `SensorReading`)
- Firebase AI Logic (`com.google.ai.**`, `com.google.firebase.ai.**`)
- Jetpack Credential Manager (`androidx.credentials.**`, `com.google.android.libraries.identity.googleid.**`)
- ARCore (`com.google.ar.core.**`, `com.google.ar.**`)
- CameraX (`androidx.camera.**`)
- Các trường volatile của Kotlin Coroutines

Nếu thêm data class mới lưu trong Firestore, hãy bổ sung dòng `-keep` tương ứng vào `app/proguard-rules.pro`.

### Điểm nhấn thư mục
- `core/AppModule.kt` — Manual DI (không dùng annotation processor)
- `core/AppCheckHelper.kt` — Xác thực Firebase App Check (`AppCheckException`, `ensureAppCheckToken`)
- `ar/` — `ArAvailability`, `ArGuidanceEngine`
- `data/ar/` — `ArGuidanceService`
- `data/auth/` — `AuthRepository` (Credential Manager Google Sign-In)
- `data/ai/` — `VisionScannerService`, `VisionResult`, `ThinkingLevelCompat`, `OfflineVisionDefectClassifier`
- `app/src/debug/java/com/example/data/export/FirestoreRulesValidator.kt` — Chỉ có ở bản debug (tự động loại khỏi release APK)
- `data/firestore/` — `FirestoreErrors` (`firestoreExceptionToUiMessage`)
- `data/sync/` — `OfflineSyncQueue`, `SyncConflictResolver`
- `data/iot/` — Stub IoT hoãn triển khai (`FeatureFlags.IOT_ENABLED = false`)
- `ui/ar/` — `ArRepairScreen`, `ArRepairViewModel`
- `docs/adr/` — 4 tài liệu ADR (0001–0004)
- `docs/screenshots/` — 6 ảnh preview giao diện minh họa

### Cây thư mục đầy đủ
```text
├── .editorconfig                     # Quy tắc định dạng mã
├── .github/
│   ├── dependabot.yml                # Cập nhật Gradle, npm & Actions hàng tuần
│   ├── PULL_REQUEST_TEMPLATE.md
│   ├── PULL_REQUEST_TEMPLATE.vi.md   # Mẫu PR tiếng Việt
│   ├── ISSUE_TEMPLATE/{bug_report,bug_report.vi,feature_request}.md
│   └── workflows/android.yml         # CI: unit-tests, debug-apk, firestore-rules
├── .gitignore                        # Secrets, keystores, build outputs, IDE, logs
├── .env.example                      # Mẫu biến môi trường Secrets Gradle Plugin
├── LICENSE                           # Giấy phép độc quyền
├── CHANGELOG.md                      # Lịch sử phiên bản (7.0.0 → 7.1.0)
├── CONTRIBUTING.md                   # Hướng dẫn đóng góp
├── package.json                      # Phụ thuộc Node & script test:rules (@firebase/rules-unit-testing)
├── build.gradle.kts
├── settings.gradle.kts
├── gradle/
│   ├── libs.versions.toml            # Version Catalog (Compose BOM, Firebase BOM, Credential Manager, CameraX, ARCore, ProfileInstaller, Coroutines, Robolectric)
│   └── wrapper/gradle-wrapper.properties # Gradle 9.3.1
├── firebase.json                     # Firestore rules + indexes + emulator (cổng 8085)
├── firestore.rules                   # Zero-trust per-user rules
├── firestore.indexes.json            # Composite indexes
├── firestore.test.js                 # Bộ test rules trên emulator (6 test)
├── README.md                         # Tài liệu tiếng Anh
├── docs/
│   ├── adr/
│   │   ├── 0001-mqtt-iot-deferred.md
│   │   ├── 0002-2fa-passkey-deferred.md
│   │   ├── 0003-digital-twin-3d-deferred.md
│   │   ├── 0004-minio-worm-deferred.md
│   │   ├── 0005-shared-firebase-project-risk.md
│   │   ├── 0006-play-integrity-migration.md
│   │   └── 0007-resilience-root-tamper.md
│   ├── performance/
│   │   ├── STARTUP_BENCHMARK.md      # Quy trình đo startup & Baseline Profile
│   │   └── MINIFY_VERIFICATION.md    # Báo cáo kiểm tra R8 / minify
│   ├── play/
│   │   └── RELEASE_NOTES_v7.1.0.md   # Mẫu release notes Google Play
│   ├── assetlinks.json.example       # Mẫu xác minh App Links tùy chọn
│   └── screenshots/                  # 6 ảnh UI preview minh họa
└── app/
    ├── build.gradle.kts              # Cấu hình module :app (applicationId, minSdk=26, versionName=7.1.0, BuildConfig.IS_DEBUG, JaCoCo, signingConfigs)
    ├── google-services.json          # Cấu hình Firebase project
    ├── proguard-rules.pro            # R8 / ProGuard keep rules
    ├── README.md                     # Tài liệu tiếng Việt (tài liệu này)
    └── src/
        ├── debug/java/com/example/
        │   └── data/export/FirestoreRulesValidator.kt   # Chỉ dùng debug build
        ├── main/
        │   ├── AndroidManifest.xml   # CAMERA, INTERNET, ARCore optional, backup/locale config
        │   ├── baseline-prof.txt     # Baseline Profile placeholder cho startup
        │   ├── res/
        │   │   ├── values/
        │   │   │   ├── firebase_applet_config.xml    # R.string.firestore_database_id, R.string.recaptcha_site_key
        │   │   │   ├── strings.xml                   # Chuỗi tiếng Anh mặc định
        │   │   │   └── themes.xml
        │   │   ├── values-vi/
        │   │   │   └── strings.xml                   # Bản dịch tiếng Việt
        │   │   └── xml/
        │   │       ├── backup_rules.xml
        │   │       ├── data_extraction_rules.xml
        │   │       ├── file_paths.xml
        │   │       ├── locales_config.xml
        │   │       └── network_security_config.xml
        │   └── java/com/example/
        │       ├── MainActivity.kt   # Entry point + enableEdgeToEdge()
        │       ├── core/{AppModule,AppCheckHelper}.kt
        │       ├── ar/{ArAvailability,ArGuidanceEngine}.kt
        │       ├── data/
        │       │   ├── ai/{VisionScannerService,VisionResult,ThinkingLevelCompat,OfflineVisionDefectClassifier}.kt
        │       │   ├── ar/ArGuidanceService.kt
        │       │   ├── auth/AuthRepository.kt
        │       │   ├── catalog/{TechnicalCatalog,OperationFormsCatalog}.kt
        │       │   ├── export/ReportExporter.kt
        │       │   ├── firestore/FirestoreErrors.kt
        │       │   ├── iot/{FeatureFlags,IotGateway,SensorReading}.kt
        │       │   ├── model/CmmsModels.kt
        │       │   ├── privacy/AnalyticsConsentStore.kt
        │       │   ├── repository/CmmsRepository.kt
        │       │   └── sync/{OfflineSyncQueue,SyncConflictResolver}.kt
        │       ├── ui/
        │       │   ├── MainShell.kt
        │       │   ├── ar/{ArRepairScreen,ArRepairViewModel}.kt
        │       │   ├── auth/{AuthScreen,AuthHelpers,AuthViewModel}.kt
        │       │   ├── components/CmmsComponents.kt   # Gồm SyncStatusBadge
        │       │   ├── forms/{DynamicFieldComponents,SignaturePadCanvas}.kt
        │       │   ├── screens/{AccountDeletionScreen,AnalyticsConsentScreen,
        │       │   │            ArGuidanceOverlay,DashboardScreen,EquipmentScreen,
        │       │   │            MaintenanceScreen,OperationsScreen,OperationLogDialog,
        │       │   │            ReportsScreen,WorkflowApprovalScreen,InventoryQuickScreen,
        │       │   │            CrossAuditScreen,CameraAiScreen}.kt
        │       │   ├── theme/{Color,Theme,Type}.kt
        │       │   └── viewmodel/CmmsViewModel.kt
        │       └── util/{ConnectivityMonitor,ImageCompressor}.kt
        ├── test/java/com/example/    # JUnit + Robolectric + Compose UI + MockK + Turbine (26 tệp: 25 suite / 111 test + 1 checklist thủ công)
        │   ├── ArGuidanceAndVisionTest.kt
        │   ├── ExampleRobolectricTest.kt
        │   ├── ExampleUnitTest.kt
        │   ├── ReleaseMinificationSmokeTest.kt
        │   ├── ar/ArGuidanceServiceTest.kt
        │   ├── core/NetworkSecurityConfigTest.kt
        │   ├── data/ai/{OfflineVisionDefectClassifierTest,ThinkingLevelCompatTest,VisionScannerServiceTest}.kt
        │   ├── data/auth/{AuthRepositoryTest,AuthViewModelTest}.kt
        │   ├── data/firestore/FirestoreErrorsTest.kt
        │   ├── data/privacy/AnalyticsConsentStoreTest.kt
        │   ├── data/repository/{CmmsRepositoryTest,CmmsRepositoryValidationTest}.kt
        │   ├── data/sync/OfflineSyncQueueTest.kt
        │   ├── ui/forms/SignaturePadCanvasTest.kt
        │   ├── ui/screens/{AccountDeletionScreenTest,AnalyticsConsentScreenTest,
        │   │               CameraAiScreenTest,DashboardScreenTest,EquipmentScreenTest,
        │   │               MaintenanceScreenTest,OperationsScreenTest}.kt
        │   └── util/{ConnectivityMonitorTest,ImageCompressorTest}.kt
        └── androidTest/java/com/example/
            └── ExampleInstrumentedTest.kt
```

### Bộ Test (Test Suite)
Chạy cục bộ trên JVM bằng JUnit 4, Robolectric (`sdk = [36]`), Compose UI Test (`ui-test-junit4`), `kotlinx-coroutines-test`, MockK và Turbine (**111 unit test & UI test pass qua 25 suite**, kèm 1 tệp checklist R8 thủ công), và **6 test Firestore rules trên emulator** (`firestore.test.js`).

#### Phân bổ Test (111 tổng cộng)
| Tệp | Số test | Phạm vi |
|---|---|---|
| `AuthRepositoryTest` | 15 | `currentUser`, `authState` null→user→null (Turbine), `signIn` success/cancel/`ApiException(10)`/cred sai/thiếu Activity, `signOut`, `deleteAccount` và lỗi |
| `VisionScannerServiceTest` | 11 | `CLOUD_PRIMARY`, `CLOUD_FALLBACK` (503 / `RESOURCE_EXHAUSTED` / `DEADLINE_EXCEEDED`), lỗi 403 không fallback, cả 2 fail, offline `LOCAL`, App Check |
| `AuthViewModelTest` | 9 | Turbine `Loading`→`Error`/`Success`, throw exception, chặn gọi trùng khi Loading, hủy, `signOut`, `deleteAccount` |
| `ConnectivityMonitorTest` | 9 | khởi tạo offline, refresh, register/unregister callback, service null, `awaitOnline` immediate/suspend/timeout, nhãn transport, `SecurityException` |
| `OfflineVisionDefectClassifierTest` | 9 | overheat, corrosion, leak, crack, ưu tiên hỗn hợp, 1×1, normal + cache, giới hạn 15 mục + JSON hỏng, mẫu WO |
| `CmmsRepositoryTest` | 8 | CRUD tài sản + biên + `updatedBy`, lọc log, ép trạng thái OPEN, khóa COMPLETED, batch CM, ánh xạ `PERMISSION_DENIED` |
| `AnalyticsConsentStoreTest` | 4 | mặc định `false`, `setConsent(true/false)`, ghi đồng thời last-wins |
| `ImageCompressorTest` | 4 | ảnh nhỏ không upscale, ảnh lớn nén ≤1920px, SHA-256 nhất quán, file thiếu |
| `OfflineSyncQueueTest` | 4 | enqueue + drain, backoff 5× tới `FAILED`, conflict `SKIP`, resume sau kill |
| `OperationsScreenTest` | 4 | render biểu mẫu, chuyển tháng, mở dialog quét, ô tìm kiếm |
| `ThinkingLevelCompatTest` | 4 | `LOW` (0), `MINIMAL` (128), `MEDIUM`/`HIGH`, fallback unknown |
| `AccountDeletionScreenTest` | 3 | xác nhận thành công (`onDone`), lỗi hiển thị, hủy |
| `CameraAiScreenTest` | 3 | render nút thao tác, chip mẫu gỉ sét hiện kết quả, nút tạo WO |
| `DashboardScreenTest` | 3 | empty state nút nạp danh mục, error banner, nút AI Scan & Export |
| `EquipmentScreenTest` | 3 | render thiết bị, mở dialog thêm, nút AR Repair |
| `MaintenanceScreenTest` | 3 | WO mở & nghiệm thu, WO hoàn thành, mở dialog tạo WO |
| `AnalyticsConsentScreenTest` | 2 | Enable → `true`, Skip → `false` |
| `ArGuidanceAndVisionTest` | 2 | điều hướng bước AR, độ chính xác phân loại lỗi offline |
| `ArGuidanceServiceTest` | 2 | nạp `RepairStep` theo `order` + đồng bộ checklist, fallback `ArAvailability` |
| `CmmsRepositoryValidationTest` | 2 | `FirestoreRulesValidator` (debug-only), `SyncConflictResolver` `SKIP`/`MERGE_FIELDS`/`APPLY` |
| `FirestoreErrorsTest` | 2 | ánh xạ mã lỗi, unwrap cause |
| `NetworkSecurityConfigTest` | 2 | `cleartextTrafficPermitted="false"`, trust anchor hệ thống, liên kết resource |
| `SignaturePadCanvasTest` | 1 | thứ tự nét vẽ, undo, clear |
| `ExampleUnitTest` | 1 | smoke test JVM cơ bản |
| `ExampleRobolectricTest` | 1 | smoke test Robolectric cơ bản |

#### Độ phủ (JaCoCo Coverage)
Chạy `./gradlew :app:jacocoTestReport` → báo cáo HTML tại `app/build/reports/jacoco/jacocoTestReport/html/index.html` và XML tại `app/build/reports/jacoco/jacocoTestReport/jacocoTestReport.xml`. CI tự động tải lên artifact báo cáo độ phủ.

**Baseline → Hiện tại (v7.1.0)**: tổng thể tăng từ `10.3% dòng / 8.7% nhánh` lên **`44.4% dòng / 30.3% nhánh`**. Tầng dữ liệu gộp 4 package đạt **`58.3% dòng / 46.8% nhánh`**.

| Package | Dòng % | Nhánh % |
|---|---|---|
| `data/repository` | 59.9% (169/282) | 47.5% (58/122) |
| `data/sync` | 55.6% (154/277) | 45.0% (45/100) |
| `data/ai` | 54.3% (292/538) | 45.1% (119/264) |
| `data/auth` | 88.1% (74/84) | 75.0% (15/20) |
| **Tầng dữ liệu (4 pkg)** | **58.3% (689/1181)** | **46.8% (237/506)** |
| `data/firestore` | 79.0% (49/62) | 56.9% (29/51) |
| `data/privacy` | 100.0% (13/13) | 100.0% (2/2) |
| `util` | 98.0% (100/102) | 75.0% (45/60) |
| `ui/screens` | 57.1% (1565/2743) | 35.7% (308/863) |
| **Tổng thể (gồm Compose UI)** | **44.4% (3166/7138)** | **30.3% (713/2351)** |

Độ phủ dòng từng màn hình (5 màn hình chính + 2 màn hình riêng tư): `AnalyticsConsentScreenKt` **100.0%**, `OperationsScreenKt` **96.0%**, `AccountDeletionScreenKt` **95.7%**, `EquipmentScreenKt` **90.7%**, `CameraAiScreenKt` **81.9%**, `MaintenanceScreenKt` **79.7%**, `DashboardScreenKt` **78.4%**.

### CI (GitHub Actions)
Workflow: [`.github/workflows/android.yml`](../.github/workflows/android.yml)
Tự động chạy trên mỗi push/PR vào `main` hoặc `develop` (JDK 21):
- Job `unit-tests`: `111` unit test & Compose UI test JVM/Robolectric + JaCoCo coverage + artifact
- Job `debug-apk`: `:app:assembleDebug` + artifact `app-debug.apk`
- Job `firestore-rules`: `6` test rules trên emulator cổng `8085`

#### Dependabot
[`.github/dependabot.yml`](../.github/dependabot.yml) mở PR hàng tuần cho:
- Thư viện Gradle (gom nhóm: Firebase, AndroidX, Kotlin)
- Phụ thuộc npm (`package.json`)
- Phiên bản GitHub Actions

---

## Tính năng hoãn & ADR (Architecture Decision Records)
- [ADR-0001: Live MQTT / IoT Sensor Ingestion](../docs/adr/0001-mqtt-iot-deferred.md)
- [ADR-0002: Server-Side 2FA & Passkey Management](../docs/adr/0002-2fa-passkey-deferred.md)
- [ADR-0003: 3D Digital Twin Web Views](../docs/adr/0003-digital-twin-3d-deferred.md)
- [ADR-0004: MinIO WORM Log Archiving](../docs/adr/0004-minio-worm-deferred.md)
- [ADR-0005: Shared Firebase Project for Debug and Release](../docs/adr/0005-shared-firebase-project-risk.md)
- [ADR-0006: Migrate App Check from Recaptcha to Play Integrity](../docs/adr/0006-play-integrity-migration.md)
- [ADR-0007: Resilience — Root Detection and Anti-Tamper](../docs/adr/0007-resilience-root-tamper.md)

## Hạn chế đã biết (Known Limitations)
- **Phiên bản Android tối thiểu**: Android 8.0 (API 26) trở lên.
- **ARCore tùy chọn**: Thiết bị không hỗ trợ ARCore hoặc từ chối quyền camera sẽ fallback sang CameraX 2D preview / overlay mô phỏng.
- **App Check & Cloud AI**: Gọi AI Vision cần mạng và App Check attestation hợp lệ; phân loại defect offline chạy cục bộ trên thiết bị.
- **Bảo mật mạng (Network Security)**: `network_security_config.xml` cưỡng chế `cleartextTrafficPermitted="false"`, đã xác minh qua `NetworkSecurityConfigTest`. TLS pinning được comment tùy chọn (xem mục OWASP MASVS).
- **Báo cáo lỗi (Crash Reporting)**: Đã bật Firebase Crashlytics + Analytics. Xem lỗi tại Firebase Console → Crashlytics. Ngoại lệ không nghiêm trọng từ `AppCheckHelper` được ghi kèm custom keys (`version_name`, `is_debug`, `vision_source`).
- **Theo dõi ANR**: Android Vitals (Play Console) theo dõi ANR sau khi phát hành. Kiểm tra cục bộ: `adb shell am monitor` → kích hoạt ANR → `adb bugreport`.
- **Lưu trữ hàng đợi ngoại tuyến**: `SyncOp` được persist trong bộ nhớ trong ứng dụng (`context.filesDir/xsoft_sync_ops.json`) nên không mất dữ liệu khi app bị kill giữa drain.
- **Quy tắc sao lưu (Backup Rules)**: `android:allowBackup="false"` cùng các mục loại trừ `xsoft_sync_ops.json`, `xsoft_offline_queue.json`, `firebase_app_check.xml` (`backup_rules.xml` + `data_extraction_rules.xml`) ngăn rò rỉ dữ liệu hàng đợi và token App Check.
- **Baseline Profile**: Đã tích hợp `androidx.profileinstaller:1.4.0` và tệp mẫu `app/src/main/baseline-prof.txt`; cần sinh rule Macrobenchmark trên thiết bị/emulator API 33+ trước khi phát hành Play Store. Xem [`docs/performance/STARTUP_BENCHMARK.md`](../docs/performance/STARTUP_BENCHMARK.md) và [hướng dẫn Baseline Profiles](https://developer.android.com/topic/performance/baselineprofiles/overview).
- **Lộ trình bật Thu gọn mã Release (R8/Minify)**: Giữ mặc định `isMinifyEnabled = false` an toàn (xem [`docs/performance/MINIFY_VERIFICATION.md`](../docs/performance/MINIFY_VERIFICATION.md) và `ReleaseMinificationSmokeTest.kt`). Các bước bật:
  1. Chạy `./gradlew :app:assembleRelease` với `isMinifyEnabled = true`.
  2. Cài APK lên thiết bị thật.
  3. Đăng nhập Google (kiểm tra reflection Credential Manager).
  4. Mở AI Vision (kiểm tra Firebase AI Logic).
  5. Mở AR Repair (kiểm tra reflection ARCore).
  6. Kiểm tra hàng đợi Offline Sync (serialization Firestore).
  7. Xác nhận không có `ClassNotFoundException` / `NoSuchFieldException` trong logcat.
  8. Nếu crash: bổ sung `-keep` trong `proguard-rules.pro`, build lại và test lại.
  9. Khi xanh toàn bộ: chạy Release QA Test Matrix (Mục 5).
  10. Commit `isMinifyEnabled = true` + `proguard-rules.pro` đã cập nhật.
- **Phiên bản Release**: `versionCode` đọc từ biến môi trường `VERSION_CODE` (mặc định `1`); `versionName = "7.1.0"`.
- **Debug-only Validator**: `FirestoreRulesValidator` nằm trong `app/src/debug/` nên không xuất hiện trong bản release APK.

---

## 3. Các bước Cấu hình & Build APK trên PC

### Bước 1: Mở Project trong Android Studio
1. Giải nén gói export `xsoft-cmms-v7.1.0-*.tar.gz`.
2. Mở **Android Studio Ladybug+** → **File → Open** → chọn thư mục gốc dự án (nơi chứa `settings.gradle.kts`).
3. Đợi Gradle Sync hoàn tất.

### Bước 2: Cấu hình `local.properties` (chỉ trỏ `sdk.dir` trên PC)
> Lưu ý: Chỉ tạo `local.properties` trên máy cá nhân nếu không mở qua Android Studio để Gradle tìm thấy đường dẫn Android SDK. **Không** đặt API key vào `local.properties`.

```properties
# Windows:
sdk.dir=C:\\Users\\<TenUser>\\AppData\\Local\\Android\\Sdk

# macOS:
sdk.dir=/Users/<TenUser>/Library/Android/sdk

# Linux:
sdk.dir=/home/<TenUser>/Android/Sdk
```

### Bước 3: Cấu hình Secrets & Firebase
```bash
cp .env.example .env
# Điền các giá trị thật (nếu tích hợp dịch vụ bên thứ 3) vào .env
```
- Nếu kết nối tới dự án Firebase riêng của doanh nghiệp, tải `google-services.json` mới từ Firebase Console và ghi đè vào `app/google-services.json`.

### Bước 4: Tạo Keystore cho bản Release / Play Store
Chạy 1 lần duy nhất và lưu giữ file `.jks` an toàn (không commit lên Git):

```bash
keytool -genkey -v -keystore my-upload-key.jks -alias upload \
  -keyalg RSA -keysize 2048 -validity 10000
```

Với bản Debug, bạn có thể giải mã `debug.keystore` sẵn có hoặc kiểm tra SHA-1 / SHA-256:
```bash
base64 -d debug.keystore.base64 > debug.keystore
keytool -list -v -keystore debug.keystore -alias androiddebugkey -storepass android -keypass android
```

### Bước 5: Build Debug APK
```bash
./gradlew --version
./gradlew :app:assembleDebug
```
File APK Debug đầu ra:
`app/build/outputs/apk/debug/app-debug.apk`

Cài đặt trực tiếp lên điện thoại Android thật qua USB Debugging:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Bước 6: Build Release APK & App Bundle (`.aab`)
```bash
export VERSION_CODE="$(git rev-list --count HEAD)"  # hoặc số nguyên dương
export KEYSTORE_PATH="$(pwd)/my-upload-key.jks"
export STORE_PASSWORD="<MAT_KHAU_KEYSTORE>"
export KEY_PASSWORD="<MAT_KHAU_ALIAS>"

./gradlew :app:assembleRelease :app:bundleRelease
```
Thành phẩm đầu ra:
- **Release APK**: `app/build/outputs/apk/release/app-release.apk`
- **Release AAB (Google Play)**: `app/build/outputs/bundle/release/app-release.aab`

#### Application ID bản Debug vs Release
- **Workspace hiện tại**: Cả `debug` và `release` dùng chung `com.aistudio.xsoftcmms.q7v2nm` để khớp `app/google-services.json` và emulator AI Studio (phân biệt bằng `BuildConfig.IS_DEBUG`).
- **Tùy chọn cài song song**: Để cài đồng thời bản debug và release trên cùng một máy, thêm `applicationIdSuffix = ".debug"` và `versionNameSuffix = "-debug"` vào `buildTypes.debug`, đăng ký `com.aistudio.xsoftcmms.q7v2nm.debug` (+ SHA-1/SHA-256) làm app thứ 2 trên Firebase Console, rồi tải lại `google-services.json`.

### Bước 7: Chạy Unit Test, JaCoCo Coverage & Firestore Rules Test
```bash
./gradlew :app:testDebugUnitTest :app:jacocoTestReport
npm run test:rules
```

### Phát hành Google Play (Internal Testing)
1. Build AAB: `./gradlew :app:bundleRelease` (với `VERSION_CODE` và keystore env vars).
2. Tải lên **Play Console → Internal testing → Create new release**.
3. Thêm danh sách email tester nội bộ → Save → Review → Start rollout.
4. Sau khi QA pass: promote lên **Closed testing** → **Open testing** → **Production**.
5. Bật **Play App Signing** (khuyến nghị) và sao lưu an toàn upload keystore.
- Mẫu ghi chú phát hành (Release notes template): [`docs/play/RELEASE_NOTES_v7.1.0.md`](../docs/play/RELEASE_NOTES_v7.1.0.md)

### Checklist Triển khai Firebase Console (Firebase Deployment Checklist)
Trước khi phát hành APK:
- [ ] `firebase deploy --only firestore:rules,firestore:indexes` thành công.
- [ ] Rules trên Console khớp `firestore.rules` (kiểm tra bằng `firebase firestore:rules:get`).
- [ ] Composite indexes đã dựng xong (Firebase Console → Firestore → Indexes → tất cả **Enabled**).
- [ ] App Check providers đã bật cho Firestore và AI Logic (Debug cho dev, `RecaptchaAppCheckProviderFactory` / tùy chọn Play Integrity cho release).
- [ ] Debug token đã đăng ký cho máy dev (Firebase Console → App Check → Manage debug tokens).
- [ ] OAuth consent screen cho Google Sign-In đã phát hành.
- [ ] Đã đăng ký SHA-1 và SHA-256 cho cả debug và release keystore.
- [ ] `app/google-services.json` khớp dự án Firebase hiện hành.

---

## 4. Troubleshooting (Các Lỗi Thường Gặp khi Build & Chạy)

1. **`SDK location not found`**:
   - Nguyên nhân: Biến môi trường `ANDROID_HOME`/`ANDROID_SDK_ROOT` chưa đặt và chưa có `local.properties`.
   - Khắc phục: Mở project bằng Android Studio (tự sinh `local.properties`) hoặc export `ANDROID_SDK_ROOT=/path/to/Android/Sdk`.
2. **`Keystore file 'my-upload-key.jks' not found` hoặc `wrong alias`**:
   - Nguyên nhân: Chưa export `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` hoặc đặt sai `-alias upload`.
   - Khắc phục: Tạo lại keystore với đúng `-alias upload` khớp với `app/build.gradle.kts`.
3. **`Unsupported class file major version` / JDK version mismatch**:
   - Nguyên nhân: Dùng JDK 8 hoặc JDK quá mới không tương thích Gradle/AGP.
   - Khắc phục: Chọn **JDK 17** hoặc **JDK 21** trong *Android Studio → Settings → Build Tools → Gradle → Gradle JDK*.
4. **`Execution failed for task ':app:processDebugGoogleServices'`**:
   - Nguyên nhân: Package name trong `app/google-services.json` không khớp `applicationId` (`com.aistudio.xsoftcmms.q7v2nm`).
   - Khắc phục: Thêm Android App đúng `applicationId` trên Firebase Console và tải lại `google-services.json`.
5. **`INSTALL_FAILED_UPDATE_INCOMPATIBLE` khi cài APK mới**:
   - Nguyên nhân: Máy đã cài APK ký bằng keystore khác.
   - Khắc phục: Gỡ bản cũ trên thiết bị (`adb uninstall com.aistudio.xsoftcmms.q7v2nm`, hoặc `.debug` nếu bật `applicationIdSuffix = ".debug"`) rồi cài lại.
6. **`ApiException: 10 (DEVELOPER_ERROR)` khi Google Sign-In**:
   - Nguyên nhân: Thiếu SHA-1 / SHA-256 trên Firebase Console.
   - Khắc phục: Xem **mục 1.1 (Bước 3)**, đăng ký cả SHA-1 và SHA-256 rồi tải lại `google-services.json`.
7. **`PERMISSION_DENIED` khi gọi AI Vision**:
   - Nguyên nhân: App Check debug token chưa đăng ký (dev) hoặc cấu hình provider release chưa hợp lệ.
   - Khắc phục: Xem **mục 1.1 (Bước 7)** để kiểm tra App Check token và provider.
8. **`firebase: command not found`**:
   - Khắc phục: Chạy `npm install -g firebase-tools`.
9. **`Cannot find module 'firebase-admin'` (hoặc `@firebase/rules-unit-testing`)**:
   - Khắc phục: Chạy `npm install` tại thư mục gốc dự án (dùng `package.json`).

---

## Chiến lược tách dự án Firebase (Khuyến nghị cho production)

**Trạng thái hiện tại (v7.1.0)**: Debug và release dùng chung `applicationId = com.aistudio.xsoftcmms.q7v2nm` và cùng dự án Firebase (xem [ADR-0005](../docs/adr/0005-shared-firebase-project-risk.md)). Đây là **rủi ro bảo mật** khi chạy production:
- Bất kỳ dev nào có `~/.android/debug.keystore` đều có thể xác thực vào Firestore prod (nếu SHA-1 debug đã đăng ký).
- Dữ liệu test bản debug có thể làm bẩn dữ liệu prod.

**Khuyến nghị tách môi trường**:
1. Tạo 2 dự án Firebase: `xsoft-cmms-prod` và `xsoft-cmms-dev`.
2. Thêm `applicationIdSuffix = ".dev"` vào `buildTypes.debug`.
3. Đăng ký `com.aistudio.xsoftcmms.q7v2nm.dev` trong `xsoft-cmms-dev`.
4. Tải 2 file đặt tại `app/src/debug/google-services.json` và `app/src/release/google-services.json`.
5. Tách `firestore.rules` theo dự án (dev linh hoạt; prod nghiêm ngặt).
6. Tách App Check debug token theo từng dự án.
7. Bật `googleServices.disableVersionCheck = true` nếu cần.

**Nếu giữ chung dự án (mặc định v7.1.0)**:
- Giữ `firestore.rules` chặt (đã test qua `firestore.test.js`).
- Chỉ đăng ký SHA-1 debug cho tester nội bộ.
- Theo dõi log Firestore và bật enforce App Check sau QA.

---

## Ma trận Kiểm thử QA Release (Release QA Test Matrix)

### Thiết bị (tối thiểu)
| Thiết bị | Android | API | Mục đích |
|---|---|---|---|
| Pixel 6 | Android 14 | 34 | Tham chiếu, hỗ trợ ARCore |
| Samsung Galaxy A14 | Android 13 | 33 | Tầm trung, ARCore tùy chọn |
| Xiaomi Redmi 9A | Android 10 | 29 | Cấu hình thấp, không ARCore |
| Emulator | Android 8.0 | 26 | Ngưỡng `minSdk` |

### Kịch bản mạng
| Kịch bản | Thao tác | Tiêu chí đạt |
|---|---|---|
| Online | Mạng mặc định | Sign-In OK, AI Vision `CLOUD_PRIMARY`, Sync online |
| Offline | Chế độ máy bay | Hàng đợi `pendingCount > 0`, badge hiển thị |
| Chập chờn | Bật/tắt chế độ máy bay 3× | Hàng đợi tự drain, không ghi trùng |
| Chậm | Throttle → 3G | Không ANR; request timeout an toàn |

### Kịch bản quyền
| Quyền | Kịch bản | Tiêu chí đạt |
|---|---|---|
| Camera | Từ chối | AR Repair fallback CameraX 2D; AI Vision báo cần quyền camera |
| Camera | Cấp quyền | AR overlay + AI Vision hoạt động |
| Mạng | Chế độ máy bay | Giao diện offline; hàng đợi giữ nguyên |

### Kịch bản Build Type
| Build | ApplicationId | Kỳ vọng |
|---|---|---|
| Debug | `com.aistudio.xsoftcmms.q7v2nm` | Firebase prod; `BuildConfig.IS_DEBUG == true` |
| Release | `com.aistudio.xsoftcmms.q7v2nm` | Firebase prod; `BuildConfig.IS_DEBUG == false`; `isMinifyEnabled = false` |

### Nghiệm thu (Sign-Off)
- [ ] Tất cả dòng ma trận đều pass.
- [ ] Không có crash Crashlytics trong 24h soak test.
- [ ] Không có ANR mới trên Play Vitals.

---

## Biểu mẫu An toàn Dữ liệu Google Play (Data Safety Form)

### Dữ liệu thu thập
| Loại dữ liệu | Thu thập | Chia sẻ | Mục đích | Tùy chọn |
|---|---|---|---|---|
| Email | Có | Không | Tài khoản (Google Sign-In) | Không |
| Tên | Có | Không | Tài khoản | Không |
| User ID (Firebase UID) | Có | Không | Tài khoản | Không |
| Hoạt động app (WorkOrder, Thiết bị) | Có | Không | Chức năng ứng dụng | Không |
| Nhật ký crash (Crashlytics) | Có | Không | Chẩn đoán lỗi | Không |
| Phân tích (Firebase Analytics) | Có | Không | Phân tích | Có |
| Camera (AI Vision, AR Repair) | Có (xử lý on-device hoặc Firebase AI) | Không | Chức năng ứng dụng | Có |
| Tệp (hàng đợi đồng bộ) | Có | Không | Chức năng ứng dụng | Không |

### Bảo mật dữ liệu
- Mã hóa khi truyền (TLS 1.2+).
- Mã hóa khi lưu trữ (mặc định Firebase Firestore).
- Người dùng có thể xóa tài khoản trực tiếp qua **Báo cáo → Tài khoản & Cài đặt → Xóa tài khoản & dữ liệu** (`AccountDeletionScreen`) hoặc email `<support@domain>`.
- URL Chính sách quyền riêng tư: `https://<your-domain>/privacy` (công khai trước khi gửi Play Store).

### Hạng mục bắt buộc (kiểm tra trước khi submit)
- [x] Màn hình **Xóa tài khoản** trong ứng dụng (`AccountDeletionScreen` + `AuthViewModel.deleteAccount()`).
- [ ] Xuất bản URL Chính sách quyền riêng tư công khai.
- [ ] Công bố thời gian lưu trữ dữ liệu.

---

## Checklist Bảo mật OWASP MASVS (L1 — baseline)

### MASVS-STORAGE
- [x] Không có secrets trong SharedPreferences/log/mã nguồn.
- [x] `.env` đã loại trừ trong `.gitignore`.
- [ ] Đánh giá mã hóa `xsoft_sync_ops.json` nếu lưu dữ liệu nhạy cảm.
- [x] App Check token do Firebase SDK quản lý.

### MASVS-CRYPTO
- [x] TLS 1.2+ bắt buộc bởi Firebase SDK.
- [x] Không tự viết crypto.
- [x] Không hardcode key.

### MASVS-AUTH
- [x] Google Sign-In dùng Credential Manager (không dùng `GoogleSignIn` cũ).
- [x] Token Firebase Auth ngắn hạn có tự làm mới.
- [x] Xác thực App Check trước khi gọi AI Logic.
- [x] Đăng xuất xóa trạng thái xác thực và UI cục bộ.

### MASVS-NETWORK
- [x] Có `network_security_config.xml` (kèm ví dụ TLS pinning tùy chọn).
- [x] `cleartextTrafficPermitted="false"`.
- [ ] Kiểm tra certificate transparency khi audit doanh nghiệp.

### MASVS-PLATFORM
- [x] `allowBackup="false"` kèm quy tắc loại trừ tệp nhạy cảm.
- [x] `FileProvider` (`file_paths.xml`) giới hạn phạm vi chia sẻ.
- [ ] Xác minh App Links nếu bật (`assetlinks.json`).
- [x] Không dùng `WebView` thiếu kiểm soát.

### MASVS-CODE
- [ ] Bật `isMinifyEnabled = true` sau QA (hiện đang `false` — xem lộ trình ở trên).
- [x] `debuggable false` ở bản release.
- [ ] Xác nhận R8 loại bỏ log debug.
- [x] Không có `WebView.setJavaScriptEnabled(true)`.

### MASVS-RESILIENCE
- [ ] Phát hiện root (hoãn — xem [ADR-0007](../docs/adr/0007-resilience-root-tamper.md)).
- [ ] Chống giả mạo anti-tamper (hoãn — xem [ADR-0007](../docs/adr/0007-resilience-root-tamper.md)).
- [ ] Chuyển từ Recaptcha App Check sang Play Integrity API (hoãn — xem [ADR-0006](../docs/adr/0006-play-integrity-migration.md)).

### MASVS-PRIVACY
- [x] Xin quyền camera đúng thời điểm sử dụng.
- [x] Analytics dạng opt-in (`AnalyticsConsentScreen` + `AnalyticsConsentStore`).
- [x] Có tính năng xóa tài khoản trong app (`AccountDeletionScreen`).

### TLS Pinning (Tùy chọn)
Endpoint Firebase được bảo vệ bởi CA do Google quản lý. **Không khuyến nghị** bật TLS pinning trừ khi có quy trình xoay chứng chỉ trước ngày hết hạn. Có thể bỏ comment khối `domain-config` trong `app/src/main/res/xml/network_security_config.xml` nếu chính sách yêu cầu.

---

## Kiểm toán Giấy phép Phụ thuộc (Dependency License Audit)

### Phụ thuộc Gradle (main & test)
| Phụ thuộc | Giấy phép | Tương thích phần mềm độc quyền |
|---|---|---|
| Kotlin stdlib | Apache-2.0 | ✅ |
| Jetpack Compose | Apache-2.0 | ✅ |
| Firebase (BOM 35.1.0) | Apache-2.0 | ✅ |
| Credential Manager | Apache-2.0 | ✅ |
| CameraX | Apache-2.0 | ✅ |
| ARCore | Apache-2.0 (SDK) / Google ARCore Terms | ⚠️ Kiểm tra TOS |
| Google Play Services | Google Terms | ⚠️ Kiểm tra TOS |
| Kotlinx Coroutines | Apache-2.0 | ✅ |
| DataStore Preferences | Apache-2.0 | ✅ |
| Robolectric (test) | MIT | ✅ |
| JUnit 4 (test) | EPL-1.0 | ✅ |
| MockK (test) | Apache-2.0 | ✅ |
| Turbine (test) | Apache-2.0 | ✅ |

### Phụ thuộc npm (test)
| Phụ thuộc | Giấy phép | Tương thích |
|---|---|---|
| `firebase-admin` | Apache-2.0 | ✅ |
| `@firebase/rules-unit-testing` | Apache-2.0 | ✅ |

### Cách kiểm tra
```bash
# Cây phụ thuộc Gradle
./gradlew :app:dependencies > app-deps.txt
# Plugin tùy chọn: com.github.jk1.dependency-license-report
# npm
npx license-checker --summary
```
Giấy phép bị cấm: GPL / AGPL / LGPL, SSPL, giấy phép thương mại chưa rà soát. Khuyến nghị: Apache-2.0, MIT, BSD-2/3, ISC.

---

## Khả năng tiếp cận (Accessibility / a11y)

### Đã triển khai
- Độ tương phản màu Material 3 ≥ 4.5:1 (bảng màu Obsidian/Gold/Crimson).
- `contentDescription` mô tả trên các nút biểu tượng (`MainShell`, `ArRepairScreen`, `EquipmentScreen`, `ReportsScreen`).
- Vùng chạm ≥ 48dp cho các nút tương tác chính.
- Tự giãn cỡ chữ bằng `sp` và bố cục bằng `dp`.

### Chưa triển khai (Hạn chế đã biết)
- Điều hướng bàn phím đầy đủ trên mọi biểu mẫu.
- Thông báo đọc màn hình cho luồng deep-link.
- Cờ chế độ tương phản cao tùy chỉnh.

### Kiểm thử
- Bật TalkBack: **Cài đặt → Hỗ trợ tiếp cận → TalkBack**.
- Kiểm tra **Cài đặt → Màn hình → Cỡ chữ → Lớn nhất**.
- `adb shell settings put secure enabled_accessibility_services com.google.android.marvin.talkback/com.google.android.marvin.talkback.TalkBackService`.

---

## Hiệu năng (Performance)

### Baseline Profile
- `app/src/main/baseline-prof.txt` là tệp mẫu khởi đầu.
- Sinh bộ quy tắc thật trên thiết bị bằng module Macrobenchmark `:baselineprofile` và thay vào `app/src/main/baseline-prof.txt`.

### Chỉ số khởi động (baseline v7.1.0)
| Chỉ số | Giá trị | Mục tiêu |
|---|---|---|
| Cold start (Pixel 6, API 34) | _đo trên thiết bị_ | < 1.5s |
| Warm start | _đo trên thiết bị_ | < 500ms |
| Frame drop khi cuộn | _đo trên thiết bị_ | < 5% |

### Cách đo
Quy trình đầy đủ: [`docs/performance/STARTUP_BENCHMARK.md`](../docs/performance/STARTUP_BENCHMARK.md)
- Cold start: `adb shell am start -W -n com.aistudio.xsoftcmms.q7v2nm/com.example.MainActivity` (lấy trung vị 3 lần).
- Frame drop: `adb shell dumpsys gfxinfo com.aistudio.xsoftcmms.q7v2nm framestats`.

---

## Chính sách Phân tích & Telemetry

### Thành phần bật
- Firebase Analytics (opt-in lần mở đầu qua `AnalyticsConsentScreen`).
- Firebase Crashlytics (crash + ngoại lệ không nghiêm trọng).
- Firebase Performance Monitoring (tùy chọn; chưa tích hợp mặc định).

### Tuân thủ GDPR / CCPA
- Hộp thoại lần mở đầu: `"Bật phân tích ẩn danh để giúp cải thiện Xsoft CMMS"` → **Bật** / **Bỏ qua**.
- Mặc định tắt cho tới khi người dùng đồng ý; lưu bằng Jetpack DataStore (`xsoft_privacy_prefs` → `user_consent_analytics`).
- Đổi lựa chọn bất cứ lúc nào tại **Báo cáo → Tài khoản & Cài đặt → Phân tích ẩn danh**.

### Dữ liệu thu thập
- Lượt xem màn hình, thời lượng phiên, báo cáo lỗi, model thiết bị, phiên bản OS.
- **Không thu thập PII**: không email, không UID, không vị trí.

---

## Quy trình Kiểm thử Sao lưu / Khôi phục (Backup/Restore Testing)

### Kiểm tra loại trừ sao lưu
```bash
# Android 11- (API 29-30)
adb backup -f backup.ab -apk com.aistudio.xsoftcmms.q7v2nm
# Giải nén backup.ab (android-backup-extractor) và xác nhận KHÔNG có xsoft_sync_ops.json.
```

### Android 12+ (API 31+)
- **Cài đặt → Google → Sao lưu → Sao lưu ngay**.
- Xác nhận `xsoft_sync_ops.json` và `firebase_app_check.xml` đã được loại trừ.

### Kiểm thử khôi phục
1. Gỡ và cài lại ứng dụng.
2. Khôi phục từ bản sao lưu Google Drive (nếu có).
3. Xác nhận `pendingCount = 0` và cần đăng nhập lại.

### Các lỗi có thể gặp
- `xsoft_sync_ops.json` bị khôi phục → kiểm tra `android:allowBackup="false"` và `data_extraction_rules.xml`.
- `firebase_app_check.xml` bị khôi phục → App Check tự xác thực lại ở request đầu tiên.

---

## Deep Links (Tùy chọn)
Để bật App Links đã xác minh (`https://xsoftcmms.example.com/...`), đặt [`docs/assetlinks.json.example`](../docs/assetlinks.json.example) tại `https://<your-domain>/.well-known/assetlinks.json` với vân tay SHA-256 release, thêm intent filter `autoVerify="true"` vào `AndroidManifest.xml`, và kiểm tra bằng:
```bash
adb shell pm get-app-links com.aistudio.xsoftcmms.q7v2nm
```

---

## 5. Checklist Nghiệm thu Ứng dụng Android trên Thiết bị Thật

### Build & Test
- [ ] Android Studio Ladybug+ → Gradle Sync không lỗi.
- [ ] `.env` (từ `.env.example`) và `app/google-services.json` hợp lệ.
- [ ] `./gradlew --version` trả về Gradle `9.3.1` + JDK 17/21.
- [ ] `./gradlew :app:testDebugUnitTest` — 111 test pass (25 suite).
- [ ] `./gradlew :app:jacocoTestReport` → báo cáo HTML/XML tồn tại (`44.4%` tổng thể / `58.3%` tầng dữ liệu — xem mục 5.1).
- [ ] `./gradlew :app:assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`.
- [ ] `./gradlew :app:assembleRelease` với `VERSION_CODE`/`KEYSTORE_PATH`/`STORE_PASSWORD`/`KEY_PASSWORD` → APK ký đúng alias `upload`.
- [ ] `npm run test:rules` → 6 test Firestore rules pass (port 8085).
- [ ] `firebase deploy --only firestore:rules,firestore:indexes` thành công.

### 5.1. Cải thiện Coverage (baseline 10.3% → 44.4% tổng thể / 58.3% tầng dữ liệu)
- [ ] Xem `app/build/reports/jacoco/jacocoTestReport/html/index.html`.
- [ ] Đã hoàn thành: `data/auth` (`88.1%` line / `75.0%` branch), `util` (`98.0%` line / `75.0%` branch), `data/privacy` (`100%`), `data/ai` (`54.3%` line / `45.1%` branch), và Compose UI test cho 7 màn hình (`57.1%` line trong `ui/screens`).
- [ ] Ưu tiên tiếp theo: thu hẹp `0.7%` line gap còn lại ở `data/ai` (`54.3%` → `55%+`) và bổ sung unit test cho các ViewModel/màn hình phụ.
- [ ] Không commit khi coverage giảm.

### Tính năng trên thiết bị (Android 8.0+ / API 26+)
- [ ] Google Sign-In qua Credential Manager → vào `MainShell`, Firestore có `users/{uid}.lastLoginAt`.
- [ ] Dashboard hiển thị các hệ thống kỹ thuật + KPI realtime.
- [ ] Operations Logbook: tạo phiếu `BM.QT.KT.04.03`, đánh giá ngưỡng anomaly, chữ ký `SignaturePadCanvas`.
- [ ] Equipment Register: CRUD đầy đủ; nút mở AR Repair.
- [ ] Maintenance: tạo PM/CM/Inspection; `COMPLETED` khóa terminal state; cập nhật asset tự động.
- [ ] AI Vision:
  - [ ] Online → `VisionResult.source = CLOUD_PRIMARY` (model `gemini-4-hydrogen`, `ThinkingLevel.LOW`).
  - [ ] Giả lập primary fail → `source = CLOUD_FALLBACK` (model `gemini-3.5-flash-lite`, `ThinkingLevel.MINIMAL`).
  - [ ] Tắt mạng → `source = LOCAL` (offline classifier).
  - [ ] App Check token thiếu → UI báo `AppCheckException`.
- [ ] Reports / Inventory / Cross Audit / Workflow Approval: mở và export được `BM.QT.KT.04.03`.
- [ ] Hộp thoại đồng ý Analytics, công tắc bật/tắt và màn hình Xóa tài khoản hoạt động đúng.

### AR Repair Guidance
- [ ] Thiết bị ARCore → overlay AR với anchor `RepairStep`, đổi bước cập nhật.
- [ ] Thiết bị không ARCore / từ chối camera → fallback CameraX 2D preview.
- [ ] Hoàn tất bước có `checklistItemId` → WorkOrder checklist cập nhật trên Firestore.

### Offline Sync
- [ ] Mất mạng → hàng đợi ghi vào `xsoft_sync_ops.json`, `SyncStatusBadge` tăng `pendingCount`.
- [ ] Có mạng → tự drain, `pendingCount` về `0`.
- [ ] Kill app giữa drain → mở lại vẫn giữ `pendingCount` đúng và drain tiếp.
- [ ] Conflict: server `updatedAt` mới hơn → skip theo `SyncConflictResolver`.
- [ ] Backoff: `MAX_SYNC_ATTEMPTS = 5`, delay tăng theo attempts.

### Tài liệu & Vận hành
- [ ] README EN và VI khớp nhau 100% (tính năng, `minSdk=26`, `versionName=7.1.0`, cây thư mục, bộ test, Firebase Console Setup, Troubleshooting, Section 5).
- [ ] 7 file ADR tồn tại trong `docs/adr/`, 6 ảnh UI preview trong `docs/screenshots/` và `docs/assetlinks.json.example`.
- [ ] `FirestoreRulesValidator` chỉ nằm trong `app/src/debug/` (không có trong release APK).
- [ ] Localization: đổi ngôn ngữ trong **Settings → Apps → Xsoft CMMS → Language** hoạt động (Android 13+).
- [ ] Backup rules: `adb backup -f backup.ab -apk com.aistudio.xsoftcmms.q7v2nm` không chứa `xsoft_sync_ops.json`.
