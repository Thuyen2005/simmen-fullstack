# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại
- **Đã xong 2/3 chặng Ca Sáng**:
  - `F1-1 [P0]` (`befee6d`): Gộp sạch `frontend/` vào monorepo, cấu hình `next.config.ts` proxy + images, tạo `scripts/dev-preview.ps1` & `scripts/e2e-servers.ps1`.
  - `F1-2 [P0]`: Thêm `vn.simmen.api.v1.common` (`ApiResponse`, `PageResponse`, `V1ApiExceptionHandler` RFC 7807 `ProblemDetail`), CORS, cập nhật `SecurityConfig` + `RateLimitFilter`, và `V1AuthController` (`/api/v1/auth/csrf`, `/me`, `/login`, `/register`, `/logout`, `/forgot-password`, `/reset-password`).
- **Kiểm chứng `F1-2`**: `cd backend; .\mvnw.cmd test` **122/122 PASS** (kèm `V1AuthApiTest`); E2E proxy `:8081/:3001` kiểm chứng CSRF → Guest `/me` → Login JSON → Logout PASS và đã tắt sạch.

## 2. Lưu ý kỹ thuật quan trọng
- Flyway migrations đã dùng `V1` → `V11` → mọi migration mới bắt buộc đánh số từ `V12__...`.
- Trước khi viết code Frontend/UI: **bắt buộc** đọc `DESIGN.md` và tra cứu `frontend/node_modules/next/dist/docs/`.
- Tách làn cổng: Preview `:8080/:3000`; AI E2E `:8081/:3001`.

## 3. Chặng tiếp theo (Round 1)
1. **`F1-3 [P0]`**: Backend Catalog & Product REST API v1 (`/api/v1/home`, `/api/v1/categories`, `/api/v1/products/**`) + integration tests.
2. **`F1-4 [P0]`**: SIMMEN Luxury Design System v3, Motion Primitives & Global Shell (`Next.js 16`).
3. **`F1-5 [P1]`**: Backend Hardening (dọn file upload mồ côi khi rollback, Flyway `V12` indexes, `LoyaltyService` SecureRandom).
