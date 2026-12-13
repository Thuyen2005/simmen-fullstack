# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Hoàn tất Ca Tối Round 11 (`F11-1`..`F11-4`)
- **Round 9 & Round 10**: Đã hoàn tất (`51ad110`..`12a7929`).
- **Round 11 (`F11-1`..`F11-4`)**: Toàn bộ 4 chặng đã `[x]` và kiểm chứng đủ 4 cổng:
  - **`F11-1 [P0]` (`9437a7b`)**: `SessionInformationExpiredStrategy` trả `401 application/problem+json` (`SESSION_EXPIRED` / `ACCOUNT_LOCKED`) cho `/api/**` + test `V1AuthApiTest`.
  - **`F11-2 [P0]` (`b28889f`)**: Thêm `POST /api/v1/cart/clear` + `SecurityConfig` `permitAll()` (bắt buộc CSRF) + test `V1StorefrontMigrationApiTest`; `clearCart()` Optimistic UI & Confirm `<Dialog>` `"Xóa tất cả"` trên `/cart`.
  - **`F11-3 [P1]` (`66160e6`)**: Căn giữa 3 `<select>` Admin (`admin-product-drawer`, `admin-reviews-view`, `admin-vouchers-view`), thêm WCAG skip link (`#main-content`) ở `storefront-chrome.tsx` + `admin-shell.tsx`, thêm `loading.tsx` cho `/products/[id]` & `/vouchers`.
  - **`F11-4 [P1]` (Done)**: Mở rộng `e2e-smoke.mjs` phủ `POST /api/v1/cart/clear`, chạy tổng kiểm tra hồi quy & khôi phục DB sạch.
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kết quả Kiểm chứng Cuối Ca (`F11-4`)
- **Backend**: `cd backend; .\mvnw.cmd test` — **151/151 PASS (`BUILD SUCCESS`)**.
- **Frontend**: `Vitest 26/26 (8 files) + next typegen + eslint + tsc --noEmit + next build` — **0 error (43 routes)**.
- **E2E (`http://localhost:3001` -> `:8081`)**:
  - `npm run test:e2e` (`e2e-smoke.mjs`) — **7/7 suite PASS** (gồm `cart/clear`).
  - Browser Desktop `1440×900` Light & Mobile `390×844` Dark (`/`, `/cart`, `/vouchers`, `/products/5`, `/admin/reviews`, `/admin/vouchers`, `/admin/products?edit=5`) — **0 console/hydration/4xx-5xx/broken-image/overflow lỗi**.
- **Cleanup**: Đã tắt sạch `:8081` & `:3001` (`STOPPED`); DB reset qua `SIMMEN_DB.sql` + `SimmenDbConnectionTest` **2/2 PASS**.

## 3. Route kiểm tra Preview (`http://localhost:3000`) & Việc Kế Tiếp
- **Route cần mở xem**: `/`, `/products/5`, `/cart`, `/vouchers`, `/admin/reviews`, `/admin/vouchers`, `/admin/products?edit=5`.
- **3 việc kế tiếp**:
  1. Chạy `git push origin main` (do môi trường CLI không lưu credential GitHub HTTPS).
  2. Khởi chạy Deep-Audit 7 trụ cột cho Round 12 khi bắt đầu ca mới.
  3. Kiểm tra thêm trang `/admin/products?edit=5` trên viewport desktop nếu muốn mở rộng cột danh mục trong drawer.
