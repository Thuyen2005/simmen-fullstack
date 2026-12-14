# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Round 17 (`F17-1` Done, Autopilot)
- **Round 16 (`F16-1`..`F16-4`)**: Hoàn tất (`c0a7274`, `6f0afc8`, `923ba4a`, `6e129c5`).
- **`F17-1 [P0]` (Done)**: Nối `onEditProduct` cho `AdminStockAlertsPanel` mở drawer tại chỗ + `detailRetryTick` & nút `"Thử lại"` trên `AdminProductDrawer`.
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F17-1`)
- **Frontend**: `Vitest 28/28 (8 files) + next typegen + lint + tsc + build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: Browser `/admin/products` Desktop Light & Mobile `390×844` Dark (`AdminStockAlertsPanel` + `AdminProductDrawer` #24) — **0 lỗi**; đã tắt `:8081/:3001`.

## 3. Việc Kế Tiếp (Round 17)
1. **`F17-2 [P0]`**: Thêm `loadError` + `"Thử lại"` trên `NotificationBell` & `overflow-y-auto` menu di động `navbar.tsx`.
2. **`F17-3 [P1]`**: Tổng kiểm tra hồi quy Round 17 & reset DB sạch.
