# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Round 16 (`F16-1`..`F16-3` Done, Autopilot)
- **Round 15 (`F15-1`..`F15-3`)**: Hoàn tất (`0e96932`, `4115fae`, `82082e7`).
- **`F16-1 [P0]` (`c0a7274`)**: Live voucher re-validation & chặn Enter submit nhầm đơn (`checkout-view.tsx`).
- **`F16-2 [P0]` (`6f0afc8`)**: `max-h-[90dvh] overflow-y-auto` & `"Đóng hộp thoại"` trên `ui/dialog.tsx` + `ui/command.tsx`.
- **`F16-3 [P1]` (Done)**: `activeDetail` so khớp `selectedOrderId` + `detailRetryTick` & nút `"Thử lại"` ở `admin-orders-view.tsx`.
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F16-3`)
- **Frontend**: `Vitest 28/28 (8 files) + next typegen + lint + tsc + build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: Browser `/admin/orders` Desktop Light (`#5 -> #4` 0 stale flash) & Mobile `390×844` Dark (`375px` cuộn mượt) — **0 lỗi**; đã tắt `:8081/:3001`.

## 3. Việc Kế Tiếp (Round 16)
1. **`F16-4 [P1]`**: Tổng kiểm tra hồi quy Round 16 (`mvnw test`, Frontend Gate, `npm run test:e2e`, Browser spot check, reset DB sạch).
