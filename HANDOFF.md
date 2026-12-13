# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Round 13 (`F13-1`..`F13-3` Done, Autopilot)
- **Round 12 (`F12-1`..`F12-4`)**: Hoàn tất (`571201c`..`b4d98e2`).
- **`F13-1 [P0]` (`059c240`)**: Sửa `SheetContent` width cascade & mobile admin drawer `TabsList` wrap (`326×62px`).
- **`F13-2 [P0]` (`4cfdf91`)**: Instant tab-return/expiry polling, ẩn polling spinner khi hết hạn & fit `390px` ở `payment-view.tsx`.
- **`F13-3 [P1]` (Done)**: Tự prefill contact cho thành viên (giữ trống với khách) & link `/account/orders` ở `track-order-view.tsx`.
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F13-3`)
- **Frontend**: `Vitest 28/28 (8 files) + next typegen + lint + tsc + build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: Browser `/track-order?orderId=1` guest (contact trống) vs `thuyen` (prefill `0349901691` + kết quả đơn `#1`) Desktop Light & Mobile `390×844` Dark — **0 overflow, 0 lỗi**; đã tắt `:8081/:3001`.

## 3. Việc Kế Tiếp (Round 13)
1. **`F13-4 [P1]`**: Tổng kiểm tra hồi quy Round 13 (`mvnw test`, Frontend Gate, `npm run test:e2e`, Browser spot check, reset DB).
