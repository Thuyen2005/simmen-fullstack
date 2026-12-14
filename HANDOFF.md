# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Round 16 (`F16-1`..`F16-2` Done, Autopilot)
- **Round 15 (`F15-1`..`F15-3`)**: Hoàn tất (`0e96932`, `4115fae`, `82082e7`).
- **`F16-1 [P0]` (`c0a7274`)**: Live voucher re-validation khi đổi `subtotal` & chặn Enter submit nhầm đơn (`checkout-view.tsx`).
- **`F16-2 [P0]` (Done)**: `max-h-[90dvh] overflow-y-auto` & `sr-only` `"Đóng hộp thoại"` trên `ui/dialog.tsx`, `max-h-[85dvh]` trên `ui/command.tsx`.
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F16-2`)
- **Frontend**: `Vitest 28/28 (8 files) + next typegen + lint + tsc + build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: Browser Desktop Light & Mobile `390×844` Dark trên `/admin/vouchers`, `/account/addresses`, `⌘K` CommandDialog — **0 overflow, 0 lỗi**; đã tắt `:8081/:3001`.

## 3. Việc Kế Tiếp (Round 16)
1. **`F16-3 [P1]`**: `activeDetail` & nút `"Thử lại"` trên `/admin/orders`.
2. **`F16-4 [P1]`**: Tổng kiểm tra hồi quy Round 16 & reset DB sạch.
