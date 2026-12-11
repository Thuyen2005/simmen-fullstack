# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Ca Sáng Đang Chạy (1/3 chặng hoàn tất)
1. **`F5-3 [P0]`**: Admin Sản phẩm, Biến thể, Thư viện ảnh (`AdminProductsView`, `AdminProductDrawer`) & Danh mục (`AdminCategoriesView`) với upload drag-drop, validation ảnh, color picker biến thể, bộ lọc/phân trang, loading/empty/error states.

## 2. Kiểm chứng cuối cùng
- **Backend**: giữ nguyên `140/140 PASS` (không sửa backend ở chặng này).
- **Frontend**: `npx next typegen && npm run lint && npx tsc --noEmit && npm run build` **0 error, 0 warning** (35 routes).
- **E2E**: Đã kiểm chứng `/admin/categories` & `/admin/products` trên `:8081/:3001` (Desktop `1440×900` Light/Dark & Mobile `390×844`: CRUD danh mục, tạo sản phẩm + upload ảnh, thêm biến thể, **0 console error, 0 overflow, 0 ảnh vỡ**), đã tắt sạch `:8081/:3001` & reset DB `SIMMEN_DB.sql`.

## 3. Việc kế tiếp
1. **`F5-4 [P1]`**: Admin Đơn hàng, Khách hàng, Voucher & Đánh giá (`/admin/orders`, `/admin/users`, `/admin/vouchers`, `/admin/reviews`).
2. **`F6-1 [P0]`**: SEO động, JSON-LD & Bộ trang lỗi thương hiệu.
3. **`F6-2 [P1]`**: Frontend Test Suite, Dead-Link Sweep & Accessibility Audit.
