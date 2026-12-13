# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Hoàn Tất Round 9 (`F9-1`..`F9-4`)
- **Round 9 (`F9-1`..`F9-4`)**: Đã hoàn tất toàn bộ 4/4 chặng trong Ca Tối (`51ad110`, `6965606`, `fdd6135`, và commit `F9-4`):
  - `F9-1 [P0]`: Chuyển 100% frontend & `e2e-smoke.mjs` sang `/api/v1/**` (`V1CartController`, `/products/suggest`, `/products/{id}/quick-view`, `/vouchers/validate`, `/payments/{orderId}/status`).
  - `F9-2 [P1]`: Hỗ trợ `blob:` trong `format.ts`, chuẩn hóa 14 thẻ `<img>` ở Account/Checkout/Track/Admin sang `SimmenImage` (chỉ giữ `<img>` cho CAPTCHA & VietQR).
  - `F9-3 [P1]`: Thêm `pendingStockAlertCount` trên `/admin` liên kết `/admin/products#stock-alerts` & gửi thông báo in-app (`Notification.TYPE_PROMO`) khi restock.
  - `F9-4 [P1]`: Thêm `manifest.ts`, `opengraph-image.tsx` (1200×630 Quiet Luxury), paginated `sitemap.ts` (`pageSize=48`), và `README.md` ở root.
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F9-4`)
- **Backend**: `cd backend && .\mvnw.cmd test` — **150/150 PASS (`BUILD SUCCESS`)**.
- **Frontend**: `Vitest 25/25 (8 files) + next typegen + lint + tsc + build` — **0 error (41 routes)**.
- **E2E (`:8081/:3001`)**: `/manifest.webmanifest` (`200`), `/opengraph-image` (`200` PNG `41.5 KB`), `/sitemap.xml` (`200` đủ 24 sản phẩm), Browser Desktop `1440×900` Light & Mobile `390×844` Dark — **0 console/hydration/4xx-5xx/broken-image/overflow lỗi**; đã tắt `:8081/:3001`.

## 3. Lưu ý & Việc Kế Tiếp
- **Deep-Audit & Round 10**: Chuẩn bị rà soát 7 trụ cột để sinh Round 10 (còn tối đa 4 chặng trong giới hạn 8 chặng Ca Tối).
- **Git Push**: Các commit local sạch trên `main` cần người dùng chạy `git push origin main` (tài khoản sandbox `agy2` không lưu GitHub token).
