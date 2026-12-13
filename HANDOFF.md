# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Round 11 (`F11-1` Done)
- **Round 9 & Round 10**: Đã hoàn tất (`51ad110`..`12a7929`).
- **`F11-1 [P0]` (Done)**: `SessionInformationExpiredStrategy` trong `SecurityConfig.java` trả `401 application/problem+json` (`SESSION_EXPIRED` / `ACCOUNT_LOCKED`) cho mọi request `/api/**`, không redirect HTML 302.
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F11-1`)
- **Backend**: `cd backend && .\mvnw.cmd test` — **151/151 PASS (`BUILD SUCCESS`)**.

## 3. Việc Kế Tiếp (Round 11)
1. **`F11-2 [P0]`**: Thêm `POST /api/v1/cart/clear`, `clearCart()` + Confirm `<Dialog>` xóa toàn bộ giỏ hàng trên `/cart`.
2. **`F11-3 [P1]`**: Chuẩn hóa 3 `<select>` Admin còn lại, thêm WCAG skip link `#main-content` & `loading.tsx` cho `/products/[id]` & `/vouchers`.
3. **`F11-4 [P1]`**: Mở rộng `e2e-smoke.mjs` phủ `cart/clear` & tổng kiểm tra hồi quy Round 11.
