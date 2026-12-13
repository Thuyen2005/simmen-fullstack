# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Đang Chạy Ca Tối (Round 9: `F9-1`..`F9-3` Done)
- **`F9-1 [P0]` (Done)**: Chuyển 100% frontend (`cart`, `vouchers/validate`, `products/suggest`, `products/{id}/quick-view`, `payments/{orderId}/status`) & `e2e-smoke.mjs` sang `/api/v1/**`.
- **`F9-2 [P1]` (Done)**: Hỗ trợ `blob:` trong `format.ts`, chuẩn hóa 14 thẻ `<img>` sản phẩm/admin/tài khoản sang `SimmenImage`.
- **`F9-3 [P1]` (Done)**: Thêm `pendingStockAlertCount` trên `/admin` liên kết `/admin/products#stock-alerts` & gửi thông báo in-app (`Notification.TYPE_PROMO`) khi Admin bấm "Báo có hàng & hoàn tất".
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F9-3`)
- **Backend**: `cd backend && .\mvnw.cmd test` — **150/150 PASS (`BUILD SUCCESS`)**.
- **Frontend**: `Vitest 25/25 (8 files) + next typegen + lint + tsc + build` — **0 error (39 routes)**.
- **E2E (`:8081/:3001`)**: Desktop `1440×900` Light (`0 -> 1 -> 0` KPI + restock notify + chuông thông báo `/account/notifications`) & Mobile `390×844` Dark — **0 console/hydration/4xx-5xx/broken-image/overflow lỗi**; đã tắt `:8081/:3001` & reset DB sạch (`SIMMEN_DB.sql`).

## 3. Việc Kế Tiếp
1. **`F9-4 [P1]`**: Bổ sung `manifest.ts`, `opengraph-image.tsx`, paginated `sitemap.ts` & root `README.md`.
2. **Deep-Audit & Round 10**: Rà soát 7 trụ cột sau khi xong Round 9 để lên Round 10 (trong giới hạn 8 chặng Ca Tối).
3. **Git Push**: Các commit local sạch chờ người dùng chạy `git push origin main` (do tài khoản sandbox `agy2` không lưu GitHub token).
