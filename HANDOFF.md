# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Đang Chạy Ca Tối (Round 9: `F9-1`..`F9-2` Done)
- **`F9-1 [P0]` (Done)**: Chuyển 100% frontend (`cart`, `vouchers/validate`, `products/suggest`, `products/{id}/quick-view`, `payments/{orderId}/status`) & `e2e-smoke.mjs` sang `/api/v1/**` (`149/149` backend PASS).
- **`F9-2 [P1]` (Done)**: Hỗ trợ `blob:` trong `format.ts`, chuẩn hóa toàn bộ 14 thẻ `<img>` sản phẩm/admin/tài khoản sang `SimmenImage` (chỉ giữ `<img>` cho CAPTCHA & VietQR).
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F9-2`)
- **Frontend**: `Vitest 25/25 (8 files) + next typegen + lint + tsc + build` — **0 error (39 routes)**.
- **E2E (`:8081/:3001`)**: Browser Desktop `1440×900` Light (`/track-order`, `/account/orders/1`, `/account/notifications`, `/admin`, `/admin/products?edit=5`, `/admin/categories`, `/admin/reviews`, `/admin/orders`) & Mobile `390×844` Dark — **0 console/hydration/4xx-5xx/broken-image/overflow lỗi**; đã tắt `:8081/:3001`.

## 3. 3 Việc Kế Tiếp (Round 9)
1. **`F9-3 [P1]`**: Thêm `pendingStockAlertCount` trên `/admin` Dashboard & gửi in-app notification khi restock.
2. **`F9-4 [P1]`**: Bổ sung `manifest.ts`, `opengraph-image.tsx`, paginated `sitemap.ts` & root `README.md`.
3. **Deep-Audit & Round 10**: Rà soát 7 trụ cột sau khi xong Round 9 để lên Round 10 (trong giới hạn 8 chặng Ca Tối).
