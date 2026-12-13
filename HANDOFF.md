# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Round 13 (`F13-1`..`F13-2` Done, Autopilot)
- **Round 12 (`F12-1`..`F12-4`)**: Hoàn tất (`571201c`..`b4d98e2`).
- **`F13-1 [P0]` (`059c240`)**: Sửa `SheetContent` width cascade & mobile admin drawer `TabsList` wrap (`326×62px`).
- **`F13-2 [P0]` (Done)**: Thêm `visibilitychange` instant poll, tự refresh khi countdown `00:00`, ẩn spinner polling khi hủy/hết hạn & `min-w-0`/`break-all` trên `payment-view.tsx`.
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F13-2`)
- **Frontend**: `Vitest 28/28 (8 files) + next typegen + lint + tsc + build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: VietQR `/checkout` -> `/payment/7` -> Sandbox PAID receipt Desktop Light & Mobile `390×844` Dark — **0 overflow, 0 lỗi**; đã tắt `:8081/:3001` & reset DB sạch.

## 3. Việc Kế Tiếp (Round 13)
1. **`F13-3 [P1]`**: Tự prefill contact cho thành viên & link `/account/orders` ở `track-order-view.tsx`.
2. **`F13-4 [P1]`**: Tổng kiểm tra hồi quy Round 13 & reset DB sạch.
