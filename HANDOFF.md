# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Round 15 Hoàn tất, Bắt đầu Round 16 (Autopilot)
- **Round 15 (`F15-1`..`F15-3`)**: Hoàn tất trọn vẹn (`0e96932`, `4115fae`, và tổng kiểm tra hồi quy).
- **Round 16 (Mục tiêu tiếp theo)**:
  1. `F16-1 [P0]`: Re-validate voucher khi `subtotal` thay đổi & chặn Enter submit nhầm tại `/checkout`.
  2. `F16-2 [P0]`: `max-h-[90dvh] overflow-y-auto` dùng chung cho `DialogContent` & nút đóng tiếng Việt.
  3. `F16-3 [P1]`: Chống nháy đơn cũ (`activeDetail`) & nút `"Thử lại"` trên drawer `/admin/orders`.
  4. `F16-4 [P1]`: Tổng kiểm tra hồi quy Round 16 + reset DB sạch.
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F15-3`)
- **Backend**: `.\mvnw.cmd test` — **153/153 PASS**; `SimmenDbConnectionTest` sau reset `SIMMEN_DB.sql` — **2/2 PASS**.
- **Frontend**: `Vitest 28/28 (8 files) + next typegen + lint + tsc + build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: `npm run test:e2e` **7/7 suite PASS**; Browser spot check `/`, `/products`, `/products/5` Desktop Light & Mobile `390×844` Dark — **0 lỗi**; đã tắt sạch `:8081/:3001` (`STOPPED`).

## 3. Việc Kế Tiếp (Round 16)
1. **`F16-1 [P0]`**: Cập nhật `checkout-view.tsx` & kiểm chứng toàn bộ 4 cổng.
