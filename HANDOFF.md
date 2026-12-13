# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Báo Cáo Ca Tối — Đã Hoàn Tất Round 9 (`F9-1`..`F9-4`) & Round 10 (`F10-1`..`F10-3`)
Hoàn tất **7/8 chặng** trong Ca Tối (sạch build, đã tắt `:8081/:3001`, đã reset DB sạch `SIMMEN_DB.sql`, `docs/NEEDS_HUMAN.md = CLEAR`):
- `F9-1 [P0]` (`51ad110`): Chuyển 100% frontend (`cart`, `vouchers/validate`, `products/suggest`, `products/{id}/quick-view`, `payments/{orderId}/status`) & `e2e-smoke.mjs` sang `/api/v1/**`.
- `F9-2 [P1]` (`6965606`): Hỗ trợ `blob:` trong `format.ts`, chuẩn hóa 14 thẻ `<img>` ở Account/Checkout/Track/Admin sang `SimmenImage` (chỉ giữ `<img>` cho CAPTCHA & VietQR).
- `F9-3 [P1]` (`fdd6135`): Thêm `pendingStockAlertCount` trên `/admin` liên kết `/admin/products#stock-alerts` & gửi thông báo in-app (`Notification.TYPE_PROMO`) khi restock.
- `F9-4 [P1]` (`5c5b3e1`): Thêm `manifest.ts`, `opengraph-image.tsx` (1200×630 Quiet Luxury), paginated `sitemap.ts` (`pageSize=48`), và root `README.md`.
- `F10-1 [P0]` (`b01331d`): Mở khóa bấm chọn size hết hàng trên PDP & Quick View để đăng ký Stock Alert theo size; sửa responsive bộ lọc `/admin/products` trên `390px`, căn giữa dọc `<select>` (`py-2 leading-normal`), và thêm `pb-20` cho `AdminProductDrawer`.
- `F10-2 [P1]` (`32e632d`): Thêm `icon.tsx` (`32×32`) + `apple-icon.tsx` (`180×180`), cập nhật `manifest.ts`, dọn 5 SVG starter thừa trong `frontend/public/`, và bỏ placeholder `sameAs` trong `buildOrganizationJsonLd()`.
- `F10-3 [P1]` (commit mới nhất): Mở rộng `e2e-smoke.mjs` phủ SEO assets & luồng member restock notification; tổng kiểm tra toàn hệ thống.

## 2. Kết Quả Kiểm Chứng Cuối (`F10-3`)
- **Backend**: `cd backend && .\mvnw.cmd test` — **150/150 PASS (`BUILD SUCCESS`)** (`SimmenDbConnectionTest` PASS sau reset DB).
- **Frontend**: `Vitest 26/26 (8 files) + next typegen + lint + tsc + build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: `npm run test:e2e` **7/7 suite PASS**; Browser Desktop `1440×900` Light & Mobile `390×844` Dark (`/`, `/products`) — **0 console/hydration/4xx-5xx/broken-image/dead-link/overflow lỗi**.

## 3. Việc Cần Làm Khi Mở Sáng & Các Route Xem Preview (`:3000`)
- **Push Git**: Chạy `git push origin main` từ máy/terminal có tài khoản GitHub (tài khoản sandbox `agy2` không lưu GitHub token; 7 commit local đang chờ push).
- **Route xem nhanh trên `:3000`**: `/` (OG/Icons/Lookbook), `/products` & `/products/5` (Quick View, chọn size hết hàng báo Stock Alert), `/admin` & `/admin/products#stock-alerts` (Pending Stock Alert KPI), `/account/notifications` (chuông báo restock), `/manifest.webmanifest`, `/sitemap.xml`.
