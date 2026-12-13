# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Round 13 (`F13-1` Done, Autopilot)
- **Round 12 (`F12-1`..`F12-4`)**: Hoàn tất (`571201c`..`b4d98e2`).
- **`F13-1 [P0]` (Done)**: Sửa `SheetContent` width cascade (`sheet.tsx`), thêm `pr-12` ở `SheetHeader` (`admin-product-drawer`, `admin-orders-view`) và `flex-wrap group-data-horizontal/tabs:h-auto` ở `TabsList` (`admin-product-drawer`).
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F13-1`)
- **Frontend**: `Vitest 28/28 (8 files) + next typegen + lint + tsc + build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: MiniCart (`448px`), Admin Product & Order Drawers (`672px` Desktop Light & `390px` Mobile Dark `TabsList` `326×62px`, 0 overflow) — **0 lỗi**; đã tắt `:8081/:3001`.

## 3. Việc Kế Tiếp (Round 13)
1. **`F13-2 [P0]`**: Instant tab-return/expiry polling, ẩn polling spinner khi hết hạn & fit `390px` ở `payment-view.tsx`.
2. **`F13-3 [P1]`**: Tự prefill contact cho thành viên & link `/account/orders` ở `track-order-view.tsx`.
3. **`F13-4 [P1]`**: Tổng kiểm tra hồi quy Round 13 & reset DB sạch.
