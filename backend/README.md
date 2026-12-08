# SIMMEN Menswear — Spring Boot 4 Enterprise E-Commerce

Website thương mại điện tử thời trang nam **SIMMEN** được xây dựng theo kiến trúc **Spring Boot 4.2 + Java 21 + Spring Security + Spring Data JPA + Thymeleaf + Bootstrap 5.3 + Microsoft SQL Server**.

## Tính năng nổi bật (Pro v2.0)
- **Storefront Editorial & Luxury UX**:
  - Bảng màu Obsidian (`#0f1115`) + Champagne Gold (`#b8924a`) + Warm Ivory (`#faf9f6`) với `Playfair Display` & `Be Vietnam Pro`.
  - Hero Lookbook Carousel 3 slide, Visual Category Bento 6 danh mục, Product Card v2 đồng bộ chiều cao.
  - **Live Search Autocomplete** (`/api/products/suggest`), **Quick View Modal**, **Slide-over Mini Cart Drawer** + thanh tiến độ **Freeship 500.000đ**, Toast Notification, Custom Confirm Modal & Mobile Bottom Nav Bar.
  - Bộ lọc nâng cao (`/products`): Danh mục, Từ khóa, **Khoảng giá**, **Size (`M/L/XL/XXL`)**, Active Filter Chips, Sắp xếp & Phân trang.
  - Trang chi tiết (`/product-detail/{id}`): Zoom theo chuột, **Bảng quy đổi Size (Size Guide Modal)**, Tabs thông tin & **Đánh giá sản phẩm**, Sticky Buy Bar.
- **Enterprise Checkout, Wishlist & Bảo mật**:
  - **Voucher Engine** (`SIMMEN50K`, `VIP10`, `CHAOBAN`) trừ lượt dùng nguyên tử trong `@Transactional`.
  - **Phí ship động**: Miễn phí đơn từ `500.000đ`, đồng giá `30.000đ` cho đơn dưới `500.000đ`.
  - **Wishlist** cá nhân (`/wishlist`), **Checkout Stepper**, **Order Status Timeline**, hủy đơn ở trạng thái `0` tự hoàn kho `Products.stock`.
  - Bảo mật: Spring Security BCrypt (+ tương thích MD5 seed), Captcha sau >= 3 lần sai mật khẩu, CSRF `403`, chống SQLi/XSS/IDOR, kiểm tra magic bytes + giới hạn 5MB khi upload ảnh, trang lỗi thương hiệu `403/404/500`.
- **Admin Portal (`/admin/**`) & Production**:
  - Dashboard với 2 biểu đồ Chart.js 4 (Doanh thu theo ngày từ `View_DailyRevenue` & Phân bố 4 trạng thái đơn), Top 5 bán chạy, Cảnh báo tồn kho `<= 10`.
  - Quản lý Danh mục, Sản phẩm (+ upload ảnh an toàn), Đơn hàng (**Xuất CSV Excel** có UTF-8 BOM & chống CSV formula injection), **Mã giảm giá** (`/admin/vouchers`), Tài khoản (chống tự khóa chính mình).
  - Production-ready: Spring Boot Actuator (`/actuator/health`), Gzip compression, `application-prod.properties`, `Dockerfile` (multi-stage JRE 21) & `docker-compose.yml`.

## Tài khoản mẫu (Mật khẩu: `123`)
- **Admin**: `admin`
- **Khách hàng**: `thuyen`, `minhquan`, `hoangnam`
- **Tài khoản bị khóa**: `khachkhoa`

## Chạy cục bộ (Windows PowerShell)
1. Nạp CSDL SQL Server từ `..\CSDL_SIMMEN\SIMMEN_DB.sql`.
2. Tạo file `.env.properties` từ `.env.properties.example` và điền thông tin kết nối DB cục bộ.
3. Chạy kiểm thử toàn bộ:
   ```powershell
   .\mvnw.cmd test
   ```
4. Khởi chạy web tại `http://localhost:8080`:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
