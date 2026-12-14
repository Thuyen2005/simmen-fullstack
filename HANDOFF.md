# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Round 17 (`F17-1`..`F17-2` Done, Autopilot)
- **Round 16 (`F16-1`..`F16-4`)**: Hoàn tất (`c0a7274`, `6f0afc8`, `923ba4a`, `6e129c5`).
- **`F17-1 [P0]` (`454fc9a`)**: Nối `onEditProduct` cho `AdminStockAlertsPanel` + `"Thử lại"` trên `AdminProductDrawer`.
- **`F17-2 [P0]` (Done)**: Thêm `loadError` + `"Thử lại"` trên `notification-bell.tsx` & `overflow-y-auto` menu di động `navbar.tsx`.
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F17-2`)
- **Frontend**: `Vitest 28/28 (8 files) + next typegen + lint + tsc + build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: Browser Desktop Light (`NotificationBell` `384×205`) & Mobile `390×844` Dark (`351×205` + `NavDrawer 288×844` `overflow-y-auto`) — **0 lỗi**; đã tắt `:8081/:3001`.

## 3. Việc Kế Tiếp (Round 17)
1. **`F17-3 [P1]`**: Tổng kiểm tra hồi quy Round 17 (`mvnw test`, Frontend Gate, `npm run test:e2e`, Browser spot check, reset DB sạch).
