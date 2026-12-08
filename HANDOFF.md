# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Ca Tối Đang Chạy (3/8 chặng hoàn tất)
1. **`F4-3 [P1]` (`3f80b20`)**: Trung tâm thông báo (`/account/notifications`), `NotificationBell` Header, tab Đánh giá của tôi & `VerifiedReviewDialog`.
2. **`F5-1 [P0]` (`3be2610`)**: Flyway `V14__review_moderation.sql`, 7 Admin REST API v1 controllers (`/api/v1/admin/**`) + `V1AdminApiTest`.
3. **`F5-2 [P0]`**: `StorefrontChrome`, `AdminShell` (Role Guard 403, sidebar thu gọn/mobile sheet) & Dashboard `/admin` (`7d|30d|12m`, KPI `NumberTicker`, Recharts v3 Area & Donut, Low-stock Alerts, Urgent Orders, CSV export).

## 2. Kiểm chứng cuối cùng
- **Backend**: `.\mvnw.cmd test` **140/140 PASS** (`0` failures, `0` errors).
- **Frontend**: `npx next typegen && npm run lint && npx tsc --noEmit && npm run build` **0 error, 0 warning** (35 routes).
- **E2E**: Đã kiểm chứng `/admin` trên `:8081/:3001` (`thuyen` 403 guard + `admin` Dashboard Desktop `1440×900` & Mobile `390×844` Light/Dark, **0 console error, 0 overflow**), đã tắt sạch `:8081/:3001`.

## 3. Việc kế tiếp
1. **`F5-3 [P0]`**: Admin Sản phẩm, Biến thể & Danh mục (`/admin/products`, `/admin/categories`).
2. **`F5-4 [P1]`**: Admin Đơn hàng, Khách hàng, Voucher & Đánh giá (`/admin/orders`, `/admin/users`, `/admin/vouchers`, `/admin/reviews`).
3. **`F6-1 [P0]`**: SEO động, JSON-LD & Bộ trang lỗi thương hiệu.
