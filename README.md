# MERGE_REPORT — Xsoft CMMS v7.0.0

## Kết luận
Backend và web **đã chạy thật** trên PostgreSQL 16, Redis, PgBouncer, Mosquitto trong môi trường thử. Đây là bản ứng viên
để triển khai thử (staging), **chưa phải bản đã nghiệm thu thương mại**: xem hai mục dưới.

## Cần quyết định trước khi dùng thật
1. **Kỹ sư trưởng không duyệt được yêu cầu của Tổ kỹ thuật cấp dưới.** Vai trò `KY_SU_TRUONG` có phạm vi `ONLY`, nên
   không thấy yêu cầu tạo ở `TO_KT_A1`. Test RLS số 7 thất bại vì vậy (7/8 đạt). Theo đọc mã, v6.0.0 cũng như vậy
   (chưa chạy v6 để đối chứng). Đổi sang `SUBTREE` sẽ mở rộng quyền xem dữ liệu, nên cần chủ hệ thống quyết định.
2. **Android không kết nối API.** App Bản A không có mã gọi backend; chưa ghép phần Android Bản B (đăng nhập, IoT,
   an toàn, Room migration) và **chưa biên dịch** được (không tải được Android SDK). Mã `app/` giữ nguyên.

## Đã kiểm chứng
| Kiểm tra | Kết quả |
|---|---|
| prisma validate, tsc backend + frontend, nest build | PASS |
| Jest backend | 121/121 (17 suite) |
| API end-to-end trên DB mới (`tests/phase11/e2e-api.mjs`) | 60/60, cả khi đi qua PgBouncer |
| Trình duyệt: passkey (authenticator ảo), 2FA, các trang (`ui-smoke.mjs`) | 25/25 |
| Playwright E2E + security, sau Nginx của dự án | 15/15 |
| Rò ngữ cảnh RLS qua PgBouncer (pool 5) | PASS |
| RLS smoke phase 1.5 | **7/8** (mục 1 ở trên) |
| Mosquitto thật: publish → lưu số đo; từ chối ẩn danh | PASS |
| `docker compose config` (gốc, monitoring, prod), `nginx -t`, `bash -n` | PASS |
| next build, edge-gateway `node --check`, ml-service khởi động `/health` | PASS |

Giới hạn của môi trường thử: không tải được engine gốc của Prisma, nên các bài chạy thật dùng engine WASM + driver `pg`.
Hành vi với engine gốc và tham số `pgbouncer=true` cần chạy lại trên máy thật.

## Chưa kiểm chứng — chạy trên máy thật
```bash
bash scripts/generate-env.sh
docker compose --env-file .env.docker up -d --build   # chưa build được image nào ở đây
bash scripts/verify-all.sh                            # gồm k6, backup/restore, leak test
./gradlew :app:testDebugUnitTest         # Android
```
Ngoài ra: ARCore/camera trên thiết bị, Modbus/OPC-UA với thiết bị thật, Gemini/OpenAI với khóa thật, xuất PDF trong
container, MinIO Object Lock, Jaeger, HTTPS. `edge-gateway` chưa có `package-lock.json`.

## Deviations (khác đề bài)
- Viết lại module Bản B thay vì chép (schema không tương thích, có lỗi bảo mật: `docs/PHASE11_REMEDIATION_REPORT.md`).
- `withTenantContext(principal, cb)` thay cho `(departmentId, role, cb)`.
- Không có model `MqttSensor` (dùng `IotSensor`); `DashboardLayout` có bảng, chưa có API; thêm `Procedure`, `PasskeyCredential`.
- "Phiếu công việc" dùng chung bảng sự cố. Passkey được tính là xác thực nhiều yếu tố.
- CSRF chỉ kiểm khi dùng cookie; che dữ liệu chỉ ở module AI; báo cáo theo danh mục cố định.
- Không dùng `@nestjs/microservices`; không có AuthContext riêng (giữ cách lưu phiên của v6); không rewrite `/mqtt-ws` trong Next (làm ở Nginx).
- `database/` không chép SQL; video-to-procedure nhận văn bản, chưa đọc file video.
- 15 dịch vụ (đề bài ghi 14); 17 test suite (đề bài ghi 16). Không tăng version Android và `pyproject.toml` (không tồn tại).
- k6 thêm tải `POST /api/iot/ingest`, không phải MQTT (k6 chuẩn không có MQTT).
- Không chuyển các trang `checklists`, `pr`, `users` của Bản B.

## Rủi ro còn lại
- Một số bảng có từ v6 chưa bật `FORCE ROW LEVEL SECURITY`; mọi bảng mới đã bật.
- Token truy cập lưu `localStorage` (giữ như v6).
- Thư mục `public/assets/aistudio/` chứa ghi chép trò chuyện cũ: đã loại khỏi gói phát hành, nên xóa khỏi repo.
- `HUONG_DAN_CHAY_TREN_PC.md` trong Project mô tả một mã nguồn khác (Lovable/Supabase), không áp dụng cho gói này.

## Danh sách file thay đổi so với v6.0.0
| File | Loại | Lý do | Kiểm chứng |
|---|---|---|---|
| `.github/workflows/ci.yml` | sửa | CI/CD | CHƯA chạy CI |
| `.github/workflows/deploy-staging.yml` | sửa | CI/CD | CHƯA chạy CI |
| `.github/workflows/e2e.yml` | sửa | CI/CD | CHƯA chạy CI |
| `.gitignore` | sửa | Tài liệu, cấu hình repo | — |
| `CHANGELOG.md` | sửa | Tài liệu, cấu hình repo | — |
| `MERGE_PLAN.md` | mới | Tài liệu, cấu hình repo | — |
| `MERGE_REPORT.md` | mới | Tài liệu, cấu hình repo | — |
| `README.md` | sửa | Tài liệu, cấu hình repo | — |
| `SETUP.md` | sửa | Tài liệu, cấu hình repo | — |
| `backend/.dockerignore` | sửa | Đóng gói container | CHƯA build image |
| `backend/Dockerfile` | mới | Đóng gói container | CHƯA build image |
| `backend/docker-entrypoint-migrate.sh` | mới | Đóng gói container | CHƯA build image |
| `backend/docs/openapi.yaml` | sửa | Tài liệu, cấu hình repo | — |
| `backend/package-lock.json` | sửa | Nạp module, phụ thuộc, build | tsc, build PASS |
| `backend/package.json` | sửa | Nạp module, phụ thuộc, build | tsc, build PASS |
| `backend/prisma/migrations/20261222000001_phase11_iot_safety_ai/migration.sql` | mới | Model, RLS, seed v7 | API e2e PASS |
| `backend/prisma/migrations/20261224000001_fix_departments_rls_recursion/migration.sql` | mới | Sửa đệ quy RLS | Playwright rls PASS |
| `backend/prisma/schema.prisma` | sửa | Model, RLS, seed v7 | API e2e PASS |
| `backend/prisma/seed.ts` | sửa | Model, RLS, seed v7 | API e2e PASS |
| `backend/src/app.module.ts` | sửa | Nạp module, phụ thuộc, build | tsc, build PASS |
| `backend/src/common/pg-rls/pg-rls.module.ts` | mới | Sửa/bọc giao dịch RLS | Jest, e2e, leak PASS |
| `backend/src/common/pg-rls/pg-rls.service.ts` | mới | Sửa/bọc giao dịch RLS | Jest, e2e, leak PASS |
| `backend/src/common/security/rls.extension.ts` | sửa | Sửa/bọc giao dịch RLS | Jest, e2e, leak PASS |
| `backend/src/main.ts` | sửa | Nạp module, phụ thuộc, build | tsc, build PASS |
| `backend/src/modules/ai/ai.controller.ts` | mới | Tính năng Phase 8–11 | Jest, e2e PASS |
| `backend/src/modules/ai/ai.dto.ts` | mới | Tính năng Phase 8–11 | Jest, e2e PASS |
| `backend/src/modules/ai/ai.module.ts` | mới | Tính năng Phase 8–11 | Jest, e2e PASS |
| `backend/src/modules/ai/ai.service.spec.ts` | mới | Kiểm thử | Xem bảng trên |
| `backend/src/modules/ai/ai.service.ts` | mới | Tính năng Phase 8–11 | Jest, e2e PASS |
| `backend/src/modules/ai/data-masking.interceptor.spec.ts` | mới | Kiểm thử | Xem bảng trên |
| `backend/src/modules/ai/data-masking.interceptor.ts` | mới | Tính năng Phase 8–11 | Jest, e2e PASS |
| `backend/src/modules/ai/llm.client.ts` | mới | Tính năng Phase 8–11 | Jest, e2e PASS |
| `backend/src/modules/auth/auth.controller.ts` | sửa | Passkey, cookie/CSRF | e2e, UI PASS |
| `backend/src/modules/auth/auth.dto.ts` | sửa | Passkey, cookie/CSRF | e2e, UI PASS |
| `backend/src/modules/auth/auth.module.ts` | sửa | Passkey, cookie/CSRF | e2e, UI PASS |
| `backend/src/modules/auth/auth.service.ts` | sửa | Passkey, cookie/CSRF | e2e, UI PASS |
| `backend/src/modules/auth/passkey.controller.ts` | mới | Passkey, cookie/CSRF | e2e, UI PASS |
| `backend/src/modules/auth/passkey.service.ts` | mới | Passkey, cookie/CSRF | e2e, UI PASS |
| `backend/src/modules/auth/refresh-cookie.spec.ts` | mới | Kiểm thử | Xem bảng trên |
| `backend/src/modules/auth/refresh-cookie.ts` | mới | Passkey, cookie/CSRF | e2e, UI PASS |
| `backend/src/modules/digital-twin/digital-twin.controller.ts` | mới | Tính năng Phase 8–11 | Jest, e2e PASS |
| `backend/src/modules/digital-twin/digital-twin.module.ts` | mới | Tính năng Phase 8–11 | Jest, e2e PASS |
| `backend/src/modules/digital-twin/digital-twin.service.spec.ts` | mới | Kiểm thử | Xem bảng trên |
| `backend/src/modules/digital-twin/digital-twin.service.ts` | mới | Tính năng Phase 8–11 | Jest, e2e PASS |
| `backend/src/modules/iot/ingest-auth.guard.ts` | mới | IoT, MQTT, thông báo | e2e, MQTT PASS |
| `backend/src/modules/iot/iot-ingest.controller.ts` | mới | IoT, MQTT, thông báo | e2e, MQTT PASS |
| `backend/src/modules/iot/iot-mqtt.service.spec.ts` | mới | Kiểm thử | Xem bảng trên |
| `backend/src/modules/iot/iot-token.service.ts` | mới | IoT, MQTT, thông báo | e2e, MQTT PASS |
| `backend/src/modules/iot/iot.controller.ts` | sửa | IoT, MQTT, thông báo | e2e, MQTT PASS |
| `backend/src/modules/iot/iot.module.ts` | sửa | IoT, MQTT, thông báo | e2e, MQTT PASS |
| `backend/src/modules/iot/iot.service.ts` | sửa | IoT, MQTT, thông báo | e2e, MQTT PASS |
| `backend/src/modules/iot/mqtt-ingest.service.ts` | mới | IoT, MQTT, thông báo | e2e, MQTT PASS |
| `backend/src/modules/notifications/notifications.controller.ts` | mới | IoT, MQTT, thông báo | e2e, MQTT PASS |
| `backend/src/modules/notifications/notifications.gateway.ts` | mới | IoT, MQTT, thông báo | e2e, MQTT PASS |
| `backend/src/modules/notifications/notifications.module.ts` | mới | IoT, MQTT, thông báo | e2e, MQTT PASS |
| `backend/src/modules/reports/reports.controller.ts` | mới | Tính năng Phase 8–11 | Jest, e2e PASS |
| `backend/src/modules/reports/reports.module.ts` | mới | Tính năng Phase 8–11 | Jest, e2e PASS |
| `backend/src/modules/reports/reports.service.spec.ts` | mới | Kiểm thử | Xem bảng trên |
| `backend/src/modules/reports/reports.service.ts` | mới | Tính năng Phase 8–11 | Jest, e2e PASS |
| `backend/src/modules/safety/safety.controller.ts` | mới | Tính năng Phase 8–11 | Jest, e2e PASS |
| `backend/src/modules/safety/safety.dto.ts` | mới | Tính năng Phase 8–11 | Jest, e2e PASS |
| `backend/src/modules/safety/safety.module.ts` | mới | Tính năng Phase 8–11 | Jest, e2e PASS |
| `backend/src/modules/safety/safety.service.spec.ts` | mới | Kiểm thử | Xem bảng trên |
| `backend/src/modules/safety/safety.service.ts` | mới | Tính năng Phase 8–11 | Jest, e2e PASS |
| `backend/src/modules/system-logs/system-logs.service.ts` | sửa | Ghi WORM | Jest; MinIO chưa thử |
| `backend/src/modules/system-logs/worm-archive.ts` | mới | Ghi WORM | Jest; MinIO chưa thử |
| `backend/src/modules/workflow/workflow.service.ts` | sửa | Chặn bộ lọc trạng thái sai | Playwright PASS |
| `backend/src/prisma/prisma.service.ts` | sửa | Sửa/bọc giao dịch RLS | Jest, e2e, leak PASS |
| `backend/src/swagger.setup.ts` | sửa | Nạp module, phụ thuộc, build | tsc, build PASS |
| `backend/src/tracing.ts` | mới | Nạp module, phụ thuộc, build | tsc, build PASS |
| `backend/tsconfig.build.json` | mới | Nạp module, phụ thuộc, build | tsc, build PASS |
| `database/README.md` | mới | Script, kiểm thử DB | bash -n / leak PASS |
| `database/test_pgbouncer_leak.mjs` | mới | Script, kiểm thử DB | bash -n / leak PASS |
| `docker-compose.monitoring.yml` | sửa | Hạ tầng | config PASS; chưa up |
| `docker-compose.prod.yml` | sửa | Hạ tầng | config PASS; chưa up |
| `docker-compose.yml` | sửa | Hạ tầng | config PASS; chưa up |
| `docker.env.example` | sửa | Hạ tầng | config PASS; chưa up |
| `docs/AUDIT_REPORT.md` | sửa | Tài liệu, cấu hình repo | — |
| `docs/PHASE11_REMEDIATION_REPORT.md` | mới | Tài liệu, cấu hình repo | — |
| `docs/ROADMAP_MODERN.md` | mới | Tài liệu, cấu hình repo | — |
| `docs/UPGRADE_GUIDE.md` | sửa | Tài liệu, cấu hình repo | — |
| `edge-gateway/.dockerignore` | mới | Đóng gói container | CHƯA build image |
| `edge-gateway/Dockerfile` | mới | Đóng gói container | CHƯA build image |
| `edge-gateway/index.js` | sửa | Lấy cấu hình bằng token | node --check; chưa thử thiết bị |
| `edge-gateway/package.json` | sửa | Lấy cấu hình bằng token | node --check; chưa thử thiết bị |
| `frontend/.dockerignore` | sửa | Đóng gói container | CHƯA build image |
| `frontend/Dockerfile` | mới | Đóng gói container | CHƯA build image |
| `frontend/package-lock.json` | sửa | Màn hình v7 và sửa lỗi web | build, UI, Playwright PASS |
| `frontend/package.json` | sửa | Màn hình v7 và sửa lỗi web | build, UI, Playwright PASS |
| `frontend/postcss.config.js` | mới | Màn hình v7 và sửa lỗi web | build, UI, Playwright PASS |
| `frontend/src/app/(auth)/2fa/setup/page.tsx` | sửa | Màn hình v7 và sửa lỗi web | build, UI, Playwright PASS |
| `frontend/src/app/(auth)/2fa/verify/page.tsx` | sửa | Màn hình v7 và sửa lỗi web | build, UI, Playwright PASS |
| `frontend/src/app/(dashboard)/assets/[id]/page.tsx` | mới | Màn hình v7 và sửa lỗi web | build, UI, Playwright PASS |
| `frontend/src/app/(dashboard)/iot/page.tsx` | mới | Màn hình v7 và sửa lỗi web | build, UI, Playwright PASS |
| `frontend/src/app/(dashboard)/layout.tsx` | sửa | Màn hình v7 và sửa lỗi web | build, UI, Playwright PASS |
| `frontend/src/app/(dashboard)/procedures/page.tsx` | mới | Màn hình v7 và sửa lỗi web | build, UI, Playwright PASS |
| `frontend/src/app/(dashboard)/reports/page.tsx` | mới | Màn hình v7 và sửa lỗi web | build, UI, Playwright PASS |
| `frontend/src/app/(dashboard)/safety/page.tsx` | mới | Màn hình v7 và sửa lỗi web | build, UI, Playwright PASS |
| `frontend/src/app/(dashboard)/settings/security/page.tsx` | mới | Màn hình v7 và sửa lỗi web | build, UI, Playwright PASS |
| `frontend/src/app/(dashboard)/work-orders/[id]/page.tsx` | mới | Màn hình v7 và sửa lỗi web | build, UI, Playwright PASS |
| `frontend/src/app/(dashboard)/work-orders/page.tsx` | mới | Màn hình v7 và sửa lỗi web | build, UI, Playwright PASS |
| `frontend/src/app/layout.tsx` | sửa | Màn hình v7 và sửa lỗi web | build, UI, Playwright PASS |
| `frontend/src/app/login/page.tsx` | sửa | Màn hình v7 và sửa lỗi web | build, UI, Playwright PASS |
| `frontend/src/components/ui.tsx` | mới | Màn hình v7 và sửa lỗi web | build, UI, Playwright PASS |
| `frontend/src/hooks/useOnlineStatus.ts` | sửa | Màn hình v7 và sửa lỗi web | build, UI, Playwright PASS |
| `frontend/src/lib/api.ts` | mới | Màn hình v7 và sửa lỗi web | build, UI, Playwright PASS |
| `frontend/tailwind.config.js` | mới | Màn hình v7 và sửa lỗi web | build, UI, Playwright PASS |
| `infra/grafana/provisioning/datasources/datasources.yml` | sửa | Hạ tầng | config PASS; chưa up |
| `infra/mosquitto/entrypoint.sh` | mới | Đóng gói container | CHƯA build image |
| `infra/mosquitto/mosquitto.conf` | mới | Hạ tầng | config PASS; chưa up |
| `infra/nginx/default.conf` | sửa | Hạ tầng | config PASS; chưa up |
| `infra/pgbouncer/Dockerfile` | mới | Đóng gói container | CHƯA build image |
| `infra/pgbouncer/entrypoint.sh` | mới | Đóng gói container | CHƯA build image |
| `infra/prometheus/prometheus.yml` | sửa | Hạ tầng | config PASS; chưa up |
| `ml-service/.dockerignore` | mới | Đóng gói container | CHƯA build image |
| `ml-service/Dockerfile` | mới | Đóng gói container | CHƯA build image |
| `scripts/export-project.sh` | sửa | Script, kiểm thử DB | bash -n / leak PASS |
| `scripts/generate-env.sh` | mới | Hạ tầng | config PASS; chưa up |
| `scripts/verify-all.sh` | sửa | Script, kiểm thử DB | bash -n / leak PASS |
| `tests/e2e/auth.spec.ts` | sửa | Kiểm thử | Xem bảng trên |
| `tests/e2e/form.spec.ts` | sửa | Kiểm thử | Xem bảng trên |
| `tests/e2e/inventory.spec.ts` | sửa | Kiểm thử | Xem bảng trên |
| `tests/e2e/offline.spec.ts` | sửa | Kiểm thử | Xem bảng trên |
| `tests/e2e/rls.spec.ts` | sửa | Kiểm thử | Xem bảng trên |
| `tests/e2e/safety-reports.spec.ts` | mới | Kiểm thử | Xem bảng trên |
| `tests/e2e/smart-factory.spec.ts` | sửa | Kiểm thử | Xem bảng trên |
| `tests/e2e/workflow.spec.ts` | sửa | Kiểm thử | Xem bảng trên |
| `tests/load/api-load.js` | sửa | Kiểm thử | Xem bảng trên |
| `tests/load/pdf-export.js` | sửa | Kiểm thử | Xem bảng trên |
| `tests/phase11/e2e-api.mjs` | mới | Kiểm thử | Xem bảng trên |
| `tests/phase11/ui-smoke.mjs` | mới | Kiểm thử | Xem bảng trên |
| `tests/phase1_5/jest.config.js` | mới | Kiểm thử | Xem bảng trên |
| `tests/security/rls-bypass.spec.ts` | sửa | Kiểm thử | Xem bảng trên |
