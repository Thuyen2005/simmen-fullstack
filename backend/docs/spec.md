# Đặc tả dự án SIMMEN Spring Boot (6 Chặng)

## Hạ tầng hiện có (Chặng 0)
- CSDL SQL Server `SIMMEN`: 5 bảng (`Categories`, `Products`, `Users`, `Orders`, `OrderDetails`) + 2 Views (`View_OrderDetails`, `View_DailyRevenue`).
- `.env.properties` chứa thông số kết nối DB (được `.gitignore` bảo vệ).
- Bộ ảnh sản phẩm tại `src/main/resources/static/images_simmen/sp01.jpg`..`sp24.jpg` + `default.jpg`.

## Lộ trình 6 chặng triển khai tuần tự
1. **Chặng 1 — Catalog & Sản phẩm**:
   - Entity & Repository cho `Category`, `Product`; `CategoryService`, `ProductService`.
   - `HomeController` (`/`, `/home`): hiển thị 6 danh mục, 8 sản phẩm mới, 4 sản phẩm nổi bật.
   - `ProductController` (`/products`): lọc `cid`, tìm `keyword`, sắp xếp `sort` (`newest`, `price_asc`, `price_desc`), phân trang `page` (`size = 8`).
   - `ProductDetailController` (`/product-detail/{id}`): chọn Size (`M/L/XL/XXL`), số lượng, 4 sản phẩm liên quan.
2. **Chặng 2 — Tài khoản, Spring Security BCrypt & Captcha**:
   - Entity `User`, `UserRepository`, `CustomUserDetailsService` (`role`: `0 -> ROLE_USER`, `1 -> ROLE_ADMIN`; chặn tài khoản `active = false`).
   - Đăng nhập `/login` (bắt buộc Captcha khi sai >= 3 lần), Đăng ký `/register` (BCrypt), Hồ sơ `/profile` (cập nhật thông tin & đổi mật khẩu).
3. **Chặng 3 — Giỏ hàng Session theo Size**:
   - `CartItem`, `CartService` lưu trong `HttpSession` (hoặc `@SessionScope`).
   - Phân biệt dòng theo `(productId + size)`, cập nhật số lượng (chặn vượt `stock`), xóa dòng / xóa nhiều / xóa hết.
4. **Chặng 4 — Đặt hàng COD (`@Transactional`) & Lịch sử đơn**:
   - `Order`, `OrderDetail`, `OrderRepository`, `OrderService`: tự lấy giá & tồn kho từ DB, trừ kho có kiểm tra `stock >= qty`, rollback nếu thiếu kho.
   - `CheckoutController` (`/checkout`) & `OrderHistoryController` (`/orders`, `/orders/{id}` chống IDOR, khách tự hủy đơn ở trạng thái `0` hoàn kho).
5. **Chặng 5 — Khu vực Quản trị (`/admin/**`)**:
   - `StatsService` đọc `View_DailyRevenue`, Top 5 bán chạy, cảnh báo tồn kho `<= 10`.
   - `AdminDashboardController` (`/admin/dashboard` + Chart.js).
   - `AdminCategoryController`, `AdminProductController` (Upload ảnh an toàn `MultipartFile`, whitelist `.jpg/.jpeg/.png/.webp`, max 5MB), `AdminOrderController`, `AdminUserController` (chặn Admin tự khóa chính mình).
6. **Chặng 6 — Red-Team Security Audit & Full Browser E2E Verification**:
   - Kiểm thử bảo mật toàn diện (SQLi, XSS, CSRF, IDOR, Upload Webshell, Stock Race Condition) & kiểm thử toàn bộ luồng trên trình duyệt thật.
