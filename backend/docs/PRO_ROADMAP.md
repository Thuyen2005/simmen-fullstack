# Lộ Trình Nâng Cấp SIMMEN Pro v2.0 (P1 → P4)

> Kế hoạch kỹ thuật chi tiết từng pha để triển khai tuần tự, có tiêu chí nghiệm thu rõ ràng (`.\mvnw.cmd test` + Live Browser E2E + Git Commit).

---

## Phase P1 — Design System v2.0, Global Shell Pro, AJAX API & Trang Lỗi
- **Mục tiêu**: Lột xác toàn bộ lớp nền giao diện và phản hồi tương tác tức thì (không tải lại trang khi tìm kiếm gợi ý / thao tác giỏ hàng).
- **Thành phần cần xây dựng**:
  1. **SEO & Favicon**: `src/main/resources/static/assets/img/favicon.svg` + meta `_csrf`, `_csrf_header`, `description` trong `fragments/layout.html` và `admin/fragments/admin-layout.html`.
  2. **Design System v2.0 CSS**: nâng cấp `simmen.css` với bảng màu `--sm-*`, typography `Playfair Display` + `Be Vietnam Pro`, topbar 1 dòng trên mobile, dropdown Live Search, Toast, Mini Cart Drawer, Mobile Bottom Nav Bar.
  3. **Storefront REST API (`StorefrontApiController.java`)**:
     - `GET /api/products/suggest?q=`
     - `GET /api/products/{id}/quick-view`
     - `GET /api/cart`, `POST /api/cart/add`, `POST /api/cart/update`, `POST /api/cart/remove` (bắt buộc CSRF hợp lệ cho `POST`).
  4. **Client UI Engine (`simmen-ui.js`)**:
     - `SimmenUI.toast(...)`, `SimmenUI.confirm(...)` thay thế `window.confirm()`, Live Search debounce 220ms (`textContent` chống XSS), Mini Cart Drawer + Freeship bar `500.000đ`, Quick View Modal, AJAX `[data-ajax-cart-form]`.
  5. **Branded Error Pages**: `templates/error/403.html`, `404.html`, `500.html`.
- **Kiểm chứng bắt buộc**: `StorefrontApiTest.java` + `.\mvnw.cmd test` PASS + Browser E2E (Live Search, AJAX Add to Cart -> Mini Cart Drawer, Custom Confirm Modal, trang 404).

---

## Phase P2 — Nâng Cấp Toàn Diện Storefront (Editorial Home, Bento, Filter Pro, Size Guide)
- **Mục tiêu**: Nâng chuẩn thẩm mỹ Storefront ngang tầm các thương hiệu thời trang nam lớn.
- **Thành phần cần xây dựng**:
  1. **Editorial Home (`home.html`)**: 3-slide Hero Lookbook Carousel, Visual Category Bento 6 ô dùng ảnh thật, Product Card v2 đồng đều chiều cao, Lookbook Split Section & Brand Standards strip.
  2. **Catalog Filter Pro (`ProductRepository`, `ProductService`, `ProductController`, `products.html`)**: lọc thêm `minPrice`, `maxPrice`, `size` (`M/L/XL/XXL`) tham số hóa bằng JPA + Active Filter Chips.
  3. **Product Detail Pro (`product-detail.html`)**: Cursor zoom ảnh, **Size Guide Modal** (bảng size nam Việt `M–XXL`), Tabs Mô tả / Chất liệu / Giao hàng, AJAX thêm giỏ hàng + Sticky Bottom Buy Bar.
- **Kiểm chứng bắt buộc**: Mở rộng `CatalogModuleTest.java` cho `minPrice`/`maxPrice`/`size` + `.\mvnw.cmd test` PASS + Browser E2E Desktop & Mobile (Carousel, Bento, Quick View, Price/Size Filter, Size Guide Modal, Sticky Bar).

---

## Phase P3 — Tính Năng E-Commerce Thực Chiến (DB v2: Voucher, Wishlist, Review, Ship 500k, Timeline)
- **Mục tiêu**: Khắc phục bất đồng nhất phí ship 500k và hoàn thiện chu trình mua sắm thực tế.
- **Thành phần cần xây dựng**:
  1. **Database Schema v2 (`SIMMEN_DB.sql`)**:
     - Thêm `shippingFee`, `discountAmount`, `voucherCode` vào `dbo.Orders`.
     - Thêm 3 bảng mới: `dbo.Vouchers` (`SIMMEN50K`, `VIP10`, `CHAOBAN`), `dbo.Wishlists`, `dbo.ProductReviews` (+8 đánh giá mẫu).
  2. **Backend Services & Endpoints**:
     - `VoucherService` + `GET /api/vouchers/validate?code=&subtotal=`: kiểm tra điều kiện, hạn dùng, trừ lượt `usedCount` nguyên tử trong `@Transactional`.
     - `WishlistService` + `WishlistController` (`/wishlist`) + `POST /api/wishlist/toggle/{productId}`.
     - `ReviewService` + `POST /product-detail/{id}/reviews`.
     - **Dynamic Shipping Fee (`OrderService`)**: `< 500.000đ` → `30.000đ`; `>= 500.000đ` → `0đ`; tổng cuối = `subtotal - discountAmount + shippingFee`.
  3. **UI Upgrades**: Freeship bar đồng bộ ở Drawer/Cart/Checkout; Checkout Stepper 3 bước + ô nhập Voucher live; Order Status Timeline ở `order-detail.html`; trang `/wishlist` & nút tim trên Product Card; tab Đánh giá sao ở `product-detail.html`.
- **Kiểm chứng bắt buộc**: `EnterpriseFeaturesTest.java` + `.\mvnw.cmd test` PASS + Browser E2E (Wishlist, Review, Voucher `SIMMEN50K` + phí ship + Order Timeline) + Reset DB.

---

## Phase P4 — Admin Pro Analytics, Voucher CRUD, CSV Export & Đóng Gói Production
- **Mục tiêu**: Nâng khu vực quản trị và cấu hình hạ tầng lên chuẩn triển khai thực tế (Docker + Healthcheck + Prod profile).
- **Thành phần cần xây dựng**:
  1. **Admin UI Design System v2.0**: đồng bộ toàn bộ 7 trang Admin + thêm `admin/vouchers.html`, thay `window.confirm()` bằng `#smConfirmModal`.
  2. **Dashboard Doughnut Chart**: thống kê phân bố 4 trạng thái đơn hàng bên cạnh biểu đồ doanh thu ngày.
  3. **CSV Export an toàn**: `GET /admin/orders/export-csv` kèm UTF-8 BOM (`\uFEFF`) cho Excel và chống CSV Formula Injection (`=`, `+`, `-`, `@`).
  4. **Admin Voucher CRUD (`AdminVoucherController`)**: `/admin/vouchers` tạo/sửa/bật-tắt mã giảm giá.
  5. **Production Packaging**: `spring-boot-starter-actuator` (`/actuator/health`), Gzip & cache static, `application-prod.properties`, `robots.txt`, `Dockerfile` (multi-stage JDK 21), `docker-compose.yml`, `README.md`.
- **Kiểm chứng bắt buộc**: Tests cho Admin Voucher + CSV + Actuator Health + `.\mvnw.cmd test` 100% PASS + Final Browser E2E Regression (Desktop & Mobile) + Reset DB + Git Pre-Commit Hook PASS.
