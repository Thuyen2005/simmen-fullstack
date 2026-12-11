# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Đang chạy Ca Tối Round 8 (6/8 chặng)
- **Round 7 (`F7-1`..`F7-4`)**: Hoàn tất (`36554ff`).
- **`F8-1 [P0]` (`9b3a37f`)**: Next 16 `"use cache"` trên `/vouchers` & `/products/[id]` + `wishlist-view.tsx` `useMounted()`.
- **`F8-2 [P1]` (`[x]` vừa xong)**: `V1AdminStockAlertController` (`GET /api/v1/admin/stock-alerts`, `POST /products/{id}/notify`), `EmailService.sendStockAlertNotification()`, `AdminStockAlertsPanel` trên `/admin/products`.

## 2. Kiểm chứng cuối cùng (`F8-2`)
- **Backend**: `.\mvnw.cmd test` — **146/146 PASS (`BUILD SUCCESS`)**.
- **Frontend**: `Vitest 23/23 PASS` + `next typegen && lint && tsc --noEmit && build` (**0 error**).
- **E2E `:8081/:3001`**: Desktop Light & Mobile `390×844` Dark (`/admin/products` nhận & kích hoạt báo có hàng SP #5 -> chuyển `NOTIFIED`) đạt **0 console/overflow lỗi**; đã tắt `:8081/:3001` & reset DB (`SIMMEN_DB.sql`).

## 3. Việc kế tiếp
- Tiếp tục **`F8-3 [P1]`** (Error Retry States, Voucher Lock & Cache Tag Tests) -> **`F8-4 [P1]`** (Automated E2E Expansion & Full-Site Audit Sweep, hoàn tất mốc 8/8 chặng Ca Tối).
