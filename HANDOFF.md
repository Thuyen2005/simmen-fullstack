# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Round 11 (`F11-1`..`F11-3` Done)
- **Round 9 & Round 10**: Đã hoàn tất (`51ad110`..`12a7929`).
- **`F11-1 [P0]` (`9437a7b`)**: `SessionInformationExpiredStrategy` trả `401 application/problem+json` (`SESSION_EXPIRED` / `ACCOUNT_LOCKED`) cho `/api/**`.
- **`F11-2 [P0]` (`b28889f`)**: Thêm `POST /api/v1/cart/clear`, `clearCart()` Optimistic UI + Confirm `<Dialog>` `"Xóa tất cả"` trên `/cart`.
- **`F11-3 [P1]` (Done)**: Chuẩn hóa `<select>` Admin (`admin-product-drawer`, `admin-reviews-view`, `admin-vouchers-view`), thêm WCAG skip link (`#main-content`) & `loading.tsx` cho `/products/[id]`, `/vouchers`.
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F11-3`)
- **Frontend**: `Vitest 26/26 (8 files) + next typegen + lint + tsc + build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: Browser Desktop `1440×900` Light (`Tab` skip link, `/vouchers`, `/products/5`, `/admin/reviews`, `/admin/vouchers`, `/admin/products?edit=5`) & Mobile `390×844` Dark (`/admin/reviews`, `/`) — **0 console/hydration/4xx-5xx/broken-image/overflow lỗi**; đã tắt `:8081/:3001`.

## 3. Việc Kế Tiếp (Round 11)
1. **`F11-4 [P1]`**: Mở rộng `e2e-smoke.mjs` phủ `POST /api/v1/cart/clear` & tổng kiểm tra hồi quy Round 11 + reset DB `SIMMEN_DB.sql`.
2. **Git Push**: Các commit local sạch chờ người dùng chạy `git push origin main`.
