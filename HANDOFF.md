# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Ca Tối Đang Chạy (2/8 chặng hoàn tất)
1. **`F4-3 [P1]` (`3f80b20`)**: Trung tâm thông báo (`/account/notifications`), `NotificationBell` Header, tab Đánh giá của tôi & `VerifiedReviewDialog`.
2. **`F5-1 [P0]`**: Flyway `V14__review_moderation.sql`, `StatsService` range `7d|30d|12m`, 7 Admin REST API v1 controllers (`/api/v1/admin/**`) bảo vệ chặt `ROLE_ADMIN`, `export.csv` UTF-8 BOM + chống CSV formula injection, review moderation.

## 2. Kiểm chứng cuối cùng
- **Backend**: `.\mvnw.cmd test` **140/140 PASS** (`0` failures, `0` errors) gồm `V1AdminApiTest`.
- **E2E**: `:8081/:3001` đã tắt sạch sau `F4-3`.

## 3. Việc kế tiếp
1. **`F5-2 [P0]`**: Admin Studio Shell (`/admin/layout.tsx`) & Dashboard KPI / Recharts (`/admin`).
2. **`F5-3 [P0]`**: Admin Sản phẩm, Biến thể & Danh mục (`/admin/products`, `/admin/categories`).
3. **`F5-4 [P1]`**: Admin Đơn hàng, Khách hàng, Voucher & Đánh giá.
