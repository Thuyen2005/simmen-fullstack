# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Round 12 (`F12-1`..`F12-3` Done, Autopilot)
- **Round 11 (`F11-1`..`F11-4`)**: Hoàn tất (`9437a7b`..`95e578f`).
- **`F12-1 [P0]` (`571201c`)**: Global `401 SESSION_EXPIRED`/`ACCOUNT_LOCKED` recovery & `/login?error=` banners.
- **`F12-2 [P0]` (`538e660`)**: Tự động validate/áp mã `?voucher=CODE` trên `/checkout` & sửa tràn ngang mobile `390px`.
- **`F12-3 [P1]` (Done)**: Hỗ trợ `?q=` cho CSV export Admin Orders, đưa `GET /api/v1/orders/track` vào bucket `AUTH` rate limit, tách `<select>` Danh mục full-width ở Product Drawer.
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F12-3`)
- **Backend**: `cd backend; .\mvnw.cmd test` — **153/153 PASS (`BUILD SUCCESS`)**.
- **Frontend**: `Vitest 28/28 (8 files) + next typegen + lint + tsc + build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: Browser Desktop Light & Mobile Dark (`/admin/orders?q=thuyen`, `/admin/products?edit=5` `<select>` `218×39px`) — **0 lỗi**; đã tắt `:8081/:3001`.

## 3. Việc Kế Tiếp (Round 12)
1. **`F12-4 [P1]`**: Mở rộng `e2e-smoke.mjs` & tổng kiểm tra hồi quy Round 12 + reset DB `SIMMEN_DB.sql`.
2. **Round 13 Audit**: Tinh chỉnh mobile drawer tablist wrap ở `admin-product-drawer.tsx`.
