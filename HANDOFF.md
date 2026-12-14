# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Round 16 (`F16-1` Done, Autopilot)
- **Round 15 (`F15-1`..`F15-3`)**: Hoàn tất (`0e96932`, `4115fae`, `82082e7`).
- **`F16-1 [P0]` (Done)**: Re-validate voucher khi `subtotal` đổi, xóa `voucherError` khi gỡ mã, và chặn phím `Enter` ở `checkout-voucher-input` bằng `form="checkout-voucher-standalone"` + `onKeyDown` + `activeElement` guard (`checkout-view.tsx`).
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F16-1`)
- **Frontend**: `Vitest 28/28 (8 files) + next typegen + lint + tsc + build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: Browser `/checkout` Desktop Light (`Enter` áp `VIP10` với `0` POST `/orders`, Mini Cart `2 -> 3` cập nhật `-91.800₫ -> -137.700₫`) & Mobile `390×844` Dark — **0 lỗi**; đã tắt `:8081/:3001` & reset `SIMMEN_DB.sql`.

## 3. Việc Kế Tiếp (Round 16)
1. **`F16-2 [P0]`**: `max-h-[90dvh] overflow-y-auto` trên `ui/dialog.tsx` & `ui/command.tsx`.
2. **`F16-3 [P1]`**: `activeDetail` & nút `"Thử lại"` trên `/admin/orders`.
3. **`F16-4 [P1]`**: Tổng kiểm tra hồi quy Round 16 & reset DB sạch.
