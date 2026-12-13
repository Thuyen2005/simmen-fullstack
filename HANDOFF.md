# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Round 11 (`F11-1`..`F11-2` Done)
- **Round 9 & Round 10**: Đã hoàn tất (`51ad110`..`12a7929`).
- **`F11-1 [P0]` (`9437a7b`)**: `SessionInformationExpiredStrategy` trả `401 application/problem+json` (`SESSION_EXPIRED` / `ACCOUNT_LOCKED`) cho `/api/**`.
- **`F11-2 [P0]` (Done)**: Thêm `POST /api/v1/cart/clear`, `clearCart()` Optimistic UI + Confirm `<Dialog>` `"Xóa tất cả"` trên `/cart`.
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F11-2`)
- **Backend**: `cd backend && .\mvnw.cmd test` — **151/151 PASS (`BUILD SUCCESS`)**.
- **Frontend**: `Vitest 26/26 (8 files) + next typegen + lint + tsc + build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: Browser Desktop `1440×900` Light & Mobile `390×844` Dark (`/products` -> `/cart` Hủy & Xác nhận `"Xóa tất cả"` -> `POST /api/v1/cart/clear` `200` -> EmptyState) — **0 console/hydration/4xx-5xx/broken-image/overflow lỗi**; đã tắt `:8081/:3001`.

## 3. Việc Kế Tiếp (Round 11)
1. **`F11-3 [P1]`**: Chuẩn hóa 3 `<select>` Admin còn lại, thêm WCAG skip link `#main-content` & `loading.tsx` cho `/products/[id]` & `/vouchers`.
2. **`F11-4 [P1]`**: Mở rộng `e2e-smoke.mjs` phủ `cart/clear` & tổng kiểm tra hồi quy Round 11.
3. **Git Push**: Các commit local sạch chờ người dùng chạy `git push origin main`.
