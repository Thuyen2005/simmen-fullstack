# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Round 18 Đã Hoàn Tất (Autopilot Checkpoint)
- **Round 15 (`F15-1`..`F15-3`)**: Quick View scroll/retry, PDP mobile tabs wrap & breadcrumb JSON-LD (`0e96932`, `4115fae`, `82082e7`).
- **Round 16 (`F16-1`..`F16-4`)**: Checkout live voucher re-validation + Enter guard, global `DialogContent` mobile scrollability & `AdminOrdersView` `activeDetail` (`c0a7274`, `6f0afc8`, `923ba4a`, `6e129c5`).
- **Round 17 (`F17-1`..`F17-3`)**: Stock Alerts in-place `AdminProductDrawer` + retry, `NotificationBell` error/retry & Mobile Nav Drawer scroll (`454fc9a`, `6b9e3ad`, `540b04f`).
- **Round 18 (`F18-1`..`F18-3`)**: `/payment` session-expiry redirect, Showroom skeleton token, FAQ Accordion auto-expand & depleted voucher `0%` bar (`5ae738e`, `33aaece`, `F18-3`).
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng toàn diện (`F18-3`)
- **Backend**: `.\mvnw.cmd test` — **153/153 PASS**; `SimmenDbConnectionTest` sau reset `SIMMEN_DB.sql` — **2/2 PASS**.
- **Frontend**: `Vitest 28/28 (8 files) + next typegen + lint + tsc + build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: `npm run test:e2e` **7/7 suite PASS**; Browser Desktop `1440×900` Light & Mobile `390×844` Dark (`/`, `/showrooms`, `/faq`, `/vouchers`) — **0 lỗi**; đã tắt sạch `:8081/:3001`.

## 3. Việc Kế Tiếp (Ưu tiên)
1. Tùy chọn đánh bóng nhẹ (`vnpay-return-view.tsx` thêm nút thử lại/fallback & `voucher-strip.tsx` fallback copy cho HTTP local).
2. Cấu hình credential Git (`git push origin main`) khi sẵn sàng đồng bộ remote.
3. Kiểm tra Lighthouse & biến môi trường production (`backend/.env.properties`, SMTP, VNPay/VietQR thật) trước khi go-live.
