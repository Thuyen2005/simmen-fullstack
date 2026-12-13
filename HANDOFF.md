# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Round 12 Đã Hoàn Tất (`F12-1`..`F12-4`)
- **Round 11 (`F11-1`..`F11-4`)**: Hoàn tất (`9437a7b`..`95e578f`).
- **Round 12 (`F12-1`..`F12-4`)**: Toàn bộ 4 chặng đã `[x]` và kiểm chứng đủ 4 cổng:
  - **`F12-1 [P0]` (`571201c`)**: Global `401 SESSION_EXPIRED`/`ACCOUNT_LOCKED` recovery trong `api-client.ts`, `storefront-provider.tsx` & `/login?error=` alert banner.
  - **`F12-2 [P0]` (`538e660`)**: Tự động validate/áp mã `?voucher=CODE` trên `/checkout` (an toàn StrictMode) + sửa `flex-wrap`/`min-w-0` hết tràn ngang mobile `390px`.
  - **`F12-3 [P1]` (`515243c`)**: Lọc `?q=` cho Admin CSV export (`OrderService`/`V1AdminOrderController`/`admin-orders-view`), đưa `GET /api/v1/orders/track` vào bucket `AUTH` rate limit, tách `<select>` Danh mục full-width ở Product Drawer.
  - **`F12-4 [P1]` (Done)**: Mở rộng `e2e-smoke.mjs`, tổng kiểm tra hồi quy & reset DB sạch.
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kết quả Kiểm chứng Cuối (`F12-4`)
- **Backend**: `cd backend; .\mvnw.cmd test` — **153/153 PASS (`BUILD SUCCESS`)**.
- **Frontend**: `Vitest 28/28 (8 files) + next typegen + lint + tsc --noEmit + next build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: `npm run test:e2e` **7/7 suite PASS** + Browser Desktop Light & Mobile Dark (`/`, `/vouchers`, `/login?error=expired`, `/admin/products?edit=5`) **0 lỗi**; đã tắt `:8081/:3001`.
- **DB Clean**: Đã chạy `SIMMEN_DB.sql` + `SimmenDbConnectionTest` **2/2 PASS**.

## 3. Việc Kế Tiếp
1. Planner thực hiện Deep-Audit 7 trụ cột để sinh **Round 13** (chế độ Autopilot).
2. Ứng viên Round 13 đã ghi nhận: sửa horizontal scroll ở `TabsList` trong `admin-product-drawer.tsx` trên viewport `390px`.
3. Chạy `git push origin main` khi có GitHub credential.
