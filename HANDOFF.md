# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Ca Tối Đang Chạy (1/8 chặng hoàn tất)
1. **`F4-3 [P1]`**: Trung tâm thông báo (`/account/notifications`), `NotificationBell` trên Header đồng bộ `unreadCount` theo thời gian thực, tab Đánh giá của tôi (`GET /api/v1/account/reviews`) và `VerifiedReviewDialog` đánh giá ngay trên đơn hoàn tất.

## 2. Kiểm chứng cuối cùng
- **Backend**: `.\mvnw.cmd test` **136/136 PASS** (`0` failures, `0` errors).
- **Frontend**: `npx next typegen && npm run lint && npx tsc --noEmit && npm run build` **0 error, 0 warning**.
- **E2E**: Đã kiểm chứng trên `:8081/:3001` Desktop `1440×900` & Mobile `390×844` Light/Dark (**0 console error, 0 overflow, 0 broken image, 0 dead link**), đã tắt sạch `:8081/:3001`.

## 3. Việc kế tiếp
1. **`F5-1 [P0]`**: Backend Admin REST API v1 (`/api/v1/admin/**`) & Flyway `V14__review_moderation.sql`.
2. **`F5-2 [P0]`**: Admin Studio Shell & Dashboard KPI / Recharts (`/admin`).
3. **`F5-3 [P0]`**: Admin Sản phẩm, Biến thể & Danh mục (`/admin/products`, `/admin/categories`).
