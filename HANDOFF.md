# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Round 16 Hoàn tất, Bắt đầu Round 17 (Autopilot)
- **Round 16 (`F16-1`..`F16-4`)**: Hoàn tất (`c0a7274`, `6f0afc8`, `923ba4a`, và tổng kiểm tra hồi quy).
- **Round 17 (Mục tiêu tiếp theo)**:
  1. `F17-1 [P0]`: Nối `onEditProduct` cho `AdminStockAlertsPanel` + thêm `"Thử lại"` ở `AdminProductDrawer`.
  2. `F17-2 [P0]`: Thêm `loadError` + `"Thử lại"` trên `NotificationBell` & `overflow-y-auto` menu di động `navbar.tsx`.
  3. `F17-3 [P1]`: Tổng kiểm tra hồi quy Round 17 + reset DB sạch.
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F16-4`)
- **Backend**: `.\mvnw.cmd test` — **153/153 PASS**; `SimmenDbConnectionTest` sau reset `SIMMEN_DB.sql` — **2/2 PASS**.
- **Frontend**: `Vitest 28/28 (8 files) + next typegen + lint + tsc + build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: `npm run test:e2e` **7/7 suite PASS**; Browser spot check `/`, `/checkout`, `/admin/orders`, `/admin/vouchers`, `/cart` Desktop Light & Mobile `390×844` Dark — **0 lỗi**; đã tắt sạch `:8081/:3001`.

## 3. Việc Kế Tiếp (Round 17)
1. **`F17-1 [P0]`**: Cập nhật `admin-stock-alerts-panel.tsx`, `admin-products-view.tsx`, `admin-product-drawer.tsx` & kiểm chứng 4 cổng.
