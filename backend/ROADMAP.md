# SIMMEN_SPRING — Continuous Autonomous Upgrade Roadmap

> Vòng lặp nâng cấp liên tục (Round 1). Mỗi hạng mục chỉ được đánh dấu `[x]` sau khi: Code + Test mới/bổ sung + `.\mvnw.cmd test` PASS 100% + Browser E2E verify trên `--server.port=8081` + Reset DB + Commit sạch + Cập nhật `HANDOFF.md`.

---

## 1. Kiến trúc & Clean Code
- [x] **R1.1 `[P1]` Hợp nhất logic tồn kho & đồng bộ biến thể vào `InventoryService`**:
  - Tách `InventoryService` dùng chung cho `OrderService` (`snapshotRestoreItems`, `restoreStockAndVoucher`), `PaymentGatewayService` (`cancelExpiredUnpaidOrders`), và `ProductService` (`syncProductSummaryFromVariants`).
- [x] **R1.2 `[P1]` Chuẩn hóa `GlobalExceptionHandler` & khôi phục Model khi Validation lỗi**:
  - Gom `MethodArgumentTypeMismatchException`, `NoResourceFoundException`, `MaxUploadSizeExceededException` (giữ context URL khi upload ảnh gallery) vào `GlobalExceptionHandler`.
  - Bổ sung helper nạp đủ model attributes cho `AuthController` (`orderCounts`, `loyaltyHistory`, `redeemCost`) và `AdminProductController` (`variants`, `galleryImages`) khi `BindingResult` có lỗi; sửa nhầm log `"Registered new customer"` trong `UserService.updateProfile`.
- [x] **R1.3 `[P2]` Chuẩn hóa ranh giới DTO & thay thế binding tham số thô**:
  - Tạo `CurrentUserView`, `AdminUserView`, `VoucherForm` (`@Valid`) thay cho bind 9 `@RequestParam` thô trong `AdminVoucherController` và không đẩy password hash ra view.

---

## 2. DB / Flyway / Query
- [x] **R2.1 `[P1]` Tạo Flyway `V6__performance_indexes.sql` bổ sung SQL Server Indexes còn thiếu**:
  - Thêm `IX_Products_ActiveCreated`, `IX_Products_Stock`, `IX_ProductReviews_ProductCreated`, `IX_OrderDetails_OrderId`, `IX_OrderDetails_ProductId`, `IX_OrderDetails_VariantId`, `IX_Vouchers_ActiveExpires`.
- [x] **R2.2 `[P1]` Diệt toàn bộ N+1 query trong Category, Order, Cart & Notification**:
  - Dùng truy vấn `GROUP BY` cho `CategoryService.getProductCountsByCategory` (tận dụng `@Cacheable("categories")`); thêm `details.variant` vào `@EntityGraph` khi hủy đơn; tách truy vấn header-only cho trang chi tiết đơn hàng đã dùng `View_OrderDetails`; batch-load sản phẩm/biến thể trong `CartService.syncCartWithDatabase` & `OrderService.placeOrder`; dùng `getReferenceById` trong `NotificationService`.
- [x] **R2.3 `[P2]` Loại bỏ join collection thừa ở Order List & CSV Export**:
  - Gỡ `details`/`details.product` khỏi `OrderRepository` `@EntityGraph` ở danh sách đơn & `AdminOrderController.exportCsv`, dùng tổng số lượng `sumQuantitiesByOrderIds`.

---

## 3. Bảo mật & Validation
- [x] **R3.1 `[P0]` Vá `RateLimitFilter` (chống giả mạo `X-Forwarded-For`, giới hạn RAM & mở rộng endpoint)**:
  - Chỉ tin cậy `X-Forwarded-For` khi từ trusted proxy/cấu hình tường minh; giới hạn kích thước map (FIFO/LRU eviction) tránh OOM dưới tấn công >10k IP trong 60s; bổ sung rate limit cho `POST /checkout`, `POST /payment/*/sandbox-confirm`, `POST /profile/loyalty/redeem`.
- [x] **R3.2 `[P0]` Chống Host-Header Injection & khóa cứng Sandbox trên Production**:
  - Dùng `simmen.app.base-url` (đã kiểm chuẩn) thay cho `request.getServerName()` trong `PasswordResetController`, `PaymentController`, và `SitemapController`; đặt `simmen.payment.sandbox-confirm-enabled=false` trong `application-prod.properties`.
- [x] **R3.3 `[P1]` Siết Validation DTO, bảo vệ Admin cuối cùng & hủy session khi khóa tài khoản**:
  - Chuẩn hóa mật khẩu `min=6` (`RegisterRequest`, `PasswordChangeRequest`), thêm validate SĐT `^0\d{8,10}$`, chặn `PERCENT > 100` trong `VoucherService`, tạo `@Valid VariantForm` trong `AdminProductController`, chặn khóa/hạ quyền Admin hoạt động cuối cùng, và expire active `HttpSession` qua `SessionRegistry` khi khóa user.
- [x] **R3.4 `[P1]` Áp dụng Content-Security-Policy (CSP) & HSTS tầng ứng dụng**:
  - Chuyển script inline / inline `onclick` sang file JS ngoài dùng `data-*` attributes, bật `Content-Security-Policy` + HSTS trong `SecurityConfig`.

---

## 4. Tính năng & Hiệu năng
- [x] **R4.1 `[P0]` Chống Double-Submit / Idempotency Token cho Checkout (`CheckoutController`)**:
  - Sinh và tiêu thụ nguyên tử `checkoutToken` trong `HttpSession` + khóa nút submit phía client trong `simmen-ui.js` để chống tạo đơn trùng và trừ kho 2 lần.
- [x] **R4.2 `[P1]` Chuẩn hóa `@Async` Email Dispatcher & Cảnh báo Giỏ hàng thay đổi**:
  - Cấu hình `ThreadPoolTaskExecutor` + `AsyncUncaughtExceptionHandler`; bắn email sau commit qua `@TransactionalEventListener(AFTER_COMMIT)`; trả thông báo rõ cho người dùng khi `CartService.syncCartWithDatabase` tự điều chỉnh/xóa sản phẩm hết hàng hoặc ngừng bán.
- [x] **R4.3 `[P2]` Hoàn thiện SEO/OpenGraph Absolute URLs & Caching nâng cao**:
  - Xuất URL tuyệt đối cho `og:image`, `canonical`, `og:url`, JSON-LD dựa trên `simmen.app.base-url`; bổ sung cache có TTL & eviction cho danh mục / voucher công khai; thêm `width`/`height` tường minh cho `<img>`.

---

## 5. Test Coverage
- [x] **R5.1 `[P1]` Bổ sung Test bảo vệ Admin Role, Cart Stale Sync, Double Checkout & XFF Rate Limit**:
  - Test trong `AdminModuleTest`, `CartModuleTest`, `OrderModuleTest`, `ProductionInfraTest` (bao gồm spoofing `X-Forwarded-For` và tràn `MAX_BUCKET_ENTRIES`).
- [x] **R5.2 `[P2]` Bổ sung Test Error Pages (403/404/500), Payment Return/Sandbox IDOR, Review Bounds & Async Mail**:
  - Mở rộng `PaymentGatewayTest`, `EnterpriseFeaturesTest`, `PasswordResetAndEmailTest`, và thêm test gallery CRUD + upload oversize; sửa lỗi redirect khi `vnpay-return` trả về mã không phải `00`.

---

## 6. UI/UX
- [x] **R6.1 `[P0]` Sửa CSS thiếu (`btn-primary-simmen`, `sm-kicker`), Confirm Delete ở Admin & Dark Mode Contrast**:
  - Định nghĩa `.btn-primary-simmen`, `.sm-kicker` trong `simmen.css`; chuyển `data-confirm` lên `<form>` ở `admin/product-form.html`; bổ sung dark-mode style cho `.btn-light`, `.badge-status-*`, `text-warning`, và `admin-layout.html`.
- [x] **R6.2 `[P1]` Chuẩn hóa Accessibility (Keyboard Size Picker, ARIA), Mobile Bottom-Nav & Stacked Tables**:
  - Đổi `display: none` trên `.size-option input[type="radio"]` sang `.visually-hidden` + `:focus-visible`; hoàn thiện ARIA cho tabs, wishlist, live search; gắn `sm-storefront-body` cho `cart.html`, `profile.html`, `login.html`, `register.html`; thêm bảng responsive mobile + stepper số lượng AJAX ở `cart.html`.

---

# Round 2 — Continuous Autonomous Upgrade Backlog

## 1. Kiến trúc & Clean Code
- [x] **R2-1.1 `[P0]` Sửa lỗi 500 khi sửa SKU trùng, xử lý variant cùng size nhiều màu & dọn tệp ảnh mồ côi**:
  - Thêm `existsBySkuIgnoreCaseAndVariantIdNot` trong `ProductVariantRepository` và kiểm tra cho cả create & update trong `ProductService.saveVariantFromAdmin`.
  - Dọn file ảnh cũ/xóa qua `fileStorageService.deleteIfManaged` khi không còn `Product`/`ProductImage` nào tham chiếu.
  - Chuẩn hóa key giỏ hàng theo `variantId` nhất quán, cập nhật đủ `sku`/`colorName` khi sync, và ưu tiên biến thể active cùng `size` còn hàng khi `variantId == null` trong `OrderService.placeOrder`.
- [x] **R2-1.2 `[P2]` Xóa Dead Code Repository, gom logic Freeship/CartPayload & chuẩn hóa `principal` guard**:
  - Xóa 4 query method chưa dùng khỏi `ProductRepository` & `ProductVariantRepository`.
  - Gom logic freeship (`shippingFee`, `remainingForFreeship`, `freeshipPercent`) vào service và trả `shippingFee` trong `StorefrontApiController.CartPayload` để `simmen-ui.js` không hardcode `30000`; chuẩn hóa null-guard `principal` ở `CheckoutController`, `OrderHistoryController`, `WishlistController`.
- [x] **R2-1.3 `[P2]` Chuẩn hóa form validation feedback & `admin-dashboard.js` Dark Mode Chart**:
  - Cập nhật `admin-dashboard.js` đọc `data-theme` / CSS tokens cho màu trục/lưới/tooltip Chart.js.
  - Truyền `RedirectAttributes.addFlashAttribute("variantErrorMessage", ...)` / `"galleryErrorMessage"` khi lỗi validation hoặc trùng SKU trong `AdminProductController` và hiển thị rõ trong `admin/product-form.html`.

---

## 2. DB / Flyway / Query
- [x] **R2-2.1 `[P1]` Bổ sung `V7__additional_indexes.sql`, diệt lặp sync tồn kho & gom query `StatsService` / `GlobalModelAttributes`**:
  - Tạo `V7__additional_indexes.sql` (`IF NOT EXISTS`) bổ sung `IX_Orders_StatusDateId`, `IX_ProductVariants_ProductActive`, `IX_ProductImages_ProductPrimarySort`, `IX_Users_RoleActive`.
  - Gom 4 query `countByStatus` trong `StatsService` thành 1 `GROUP BY`; bỏ qua query wishlist/notification trong `GlobalModelAttributes` với `/admin/**`; gom `syncProductStockFromVariants` theo `Set<Integer>` ở cuối `OrderService.placeOrder`.

---

## 3. Bảo mật & Validation
- [x] **R2-3.1 `[P0]` Chặn Integer Overflow ở Giỏ hàng, Rate-limit `/profile/password`, giới hạn query/`altText` & CSP cho S3 CDN**:
  - Dùng `(long)` / chặn `quantity > 1000` (chống `Integer.MAX_VALUE` wrap-around thành số âm) trong `CartService.addItem` & `StorefrontApiController.addToCart`.
  - Bổ sung `/profile/password`, `/profile/info`, `/orders/*/cancel` vào bucket `AUTH` trong `RateLimitFilter.classifyBucket`.
  - Giới hạn độ dài `q` (≤ 100) ở `StorefrontApiController.suggestProducts`, `keyword` (≤ 100) ở `ProductController.listProducts`, và `altText` (≤ 150) ở `AdminProductController.addGalleryImage` / `ProductService.addGalleryImage`.
  - Nạp động origin từ `simmen.storage.s3.public-base-url` vào CSP `img-src` trong `SecurityConfig`.

---

## 4. Tính năng & Hiệu năng
- [x] **R2-4.1 `[P1]` Phân trang cho `/orders`, `/notifications`, `/wishlist` và Reviews sản phẩm**:
  - Thêm `Pageable` (`page`, size 10–12) cho `/orders`, `/notifications`, `/wishlist` và reviews trên `/product-detail/{id}` kèm query tổng hợp `AVG(rating)` / `COUNT(*)` trong `ProductReviewRepository`.
- [x] **R2-4.2 `[P1]` Cache dữ liệu nóng (`newestProducts`, `bestSellingProducts`, `relatedProducts`, `productCounts`) + S3 Config Guard**:
  - Mở rộng `CacheConfig` thêm TTL cache `homeCatalog` / `categoryCounts` với `@Cacheable` + `@CacheEvict` ở các mutation `ProductService` / `OrderService`.
  - Validate cấu hình S3 khi khởi tạo bean `S3CompatibleStorageService` và log warning khi `DELETE` S3 trả về status bất thường.
- [x] **R2-4.3 `[P2]` Chuẩn hóa `robots.txt` tuyệt đối, cập nhật `sitemap.xml` & Header `Cache-Control` cho API/Sitemap**:
  - Serve `robots.txt` động qua controller dùng `AppBaseUrlResolver` xuất `Sitemap: <baseUrl>/sitemap.xml` và chặn `/notifications`, `/payment/`.
  - Thêm `/vouchers` vào `sitemap.xml` và gắn `Cache-Control` cho `sitemap.xml` + GET catalog APIs.

---

## 5. Test Coverage
- [x] **R2-5.1 `[P2]` Phủ Test cho `WishlistController`, `NotificationController`, `StorefrontApiController` & `CartController`**:
  - Bổ sung test `POST /wishlist/remove`, `GET /notifications?tab=unread`, happy-path `POST /notifications/{id}/read`, `GET /api/cart`, `POST /api/cart/add`/`update` biên tồn kho, `POST /cart/remove`, `POST /cart/remove-selected`, và `minPrice > maxPrice`.
- [x] **R2-5.2 `[P2]` Phủ Test Edge Cases cho `LocalDiskStorageService`, `AdminProductController` & `StatsService`**:
  - Bổ sung test `LocalDiskStorageService` (`..`/`/`/`\` và `deleteIfManaged` ngoài `uploads/`), `AdminProductController` toggle ID không tồn tại / sửa SKU trùng / `altText` quá dài, `StatsService` cập nhật doanh thu/top sản phẩm, và alias `/admin`.

---

## 6. UI/UX
- [x] **R2-6.1 `[P0]` Đồng bộ hệ thống Button CSS & Lucide SVG Icon chuẩn trên toàn bộ Storefront & Admin (`.agents/skills/ui-button-system/SKILL.md`)**:
  - Chuẩn hóa 6 nhóm nút (`.btn-primary`/`.btn-primary-simmen`, `.btn-secondary`, `.btn-ghost`, `.btn-danger`, `.btn-icon`, `.btn-back`) bằng `:root` (Light) và `:root[data-theme="dark"]` (Dark), xóa CSS trùng lặp/đè Bootstrap và bỏ mọi ký tự mũi tên thô (`&laquo;`, `&raquo;`, `->`, `<-`, `→`, `←`) thay bằng icon SVG Lucide inline (0 vi phạm CSP).
- [x] **R2-6.2 `[P1]` Sửa token `--sm-text-muted` trong `simmen.css`, responsive mobile cho `orders.html` & sửa UX đếm ngược / nút `payment.html`**:
  - Sửa `var(--sm-text-muted)` -> `var(--sm-muted)` trong `simmen.css`; áp dụng `.sm-cart-stacked` + `data-label` cho `orders.html` mobile và chuẩn hóa nút `.btn-primary.btn-primary-simmen`.
  - Đồng bộ nút copy (`btn-secondary btn-xs` + SVG) & thay `btn-dark` trong `payment.html`; cập nhật `simmen-ui.js` hiển thị trạng thái hết hạn và khóa nút thanh toán khi countdown về `00:00`.
- [x] **R2-6.3 `[P1]` Bổ sung `colorHex` & `priceOverride` trong `admin/product-form.html`, dọn class nút cũ & tối ưu Admin Mobile**:
  - Thêm input `colorHex` và `priceOverride` vào form biến thể ở `admin/product-form.html`.
  - Thay các class nút cũ (`btn-dark`, `btn-outline-secondary`, `btn-outline-dark`, `btn-simmen`, `bg-dark`) còn sót ở `products.html` & `product-detail.html` theo `ui-button-system`.
  - Bổ sung `id="main-content" tabindex="-1"`, padding mobile `p-3 p-md-4` cho Admin templates, pagination Prev/Next SVG ở `admin/products.html` và bỏ inline style search bar ở `admin/orders.html`.

---

# Round 3 — Continuous Autonomous Upgrade Backlog

## 1. Kiến trúc & Clean Code
- [x] **R3-1.1 `[P1]` Chuẩn hóa `resolveAssetUrl` / `resolveImageSrc` cho S3 CDN & tách helper Parse/Pagination dùng chung**:
  - Sửa ghép cứng `"/" + image` trong `ProductDetailController` (`lcpImage`) và `simmen-ui.js` (`renderCartDrawer`, `initLiveSearch`, `initQuickViewModal`) để không tạo `/https://...` hoặc `//uploads/...`.
  - Tách helper dùng chung (`parsePositiveInt`, `clampPage` / `Page<T>` retry-page) khỏi `CartController`, `ProductController`, `ProductService`, `OrderService`, `ReviewService`, `WishlistService`, `NotificationService`.
- [x] **R3-1.2 `[P2]` Dọn dead code Repository/Service, nối sửa biến thể & siết ranh giới nghiệp vụ Admin/Cart**:
  - Dọn method chưa dùng ở `OrderRepository`/`OrderService`, `NotificationRepository`/`NotificationService`, `WishlistRepository`/`WishlistService`, `ProductReviewRepository`/`ReviewService`; nối hoặc dọn `ProductService.updateVariantStock` (nối UI sửa tồn kho/giá biến thể trong `admin/product-form.html`).
  - Thêm null-guard `principal` & phân biệt `not_found` trong `AdminUserController`; cảnh báo thanh toán online chưa `PAID` ở `OrderService.updateOrderStatusByAdmin`; giữ cảnh báo tồn kho khi `buyNow=1` bị `CAPPED_TO_STOCK` ở `CartController`.

## 2. DB / Flyway / Query
- [x] **R3-2.1 `[P1]` Diệt query thừa ở `GlobalModelAttributes`, `OrderService`, `StatsService` & `CartService`**:
  - Đưa `fullName` vào `SimmenUserDetails` (và làm mới `Authentication` khi `updateProfile`) để `GlobalModelAttributes` không bắn `SELECT` `Users` trên mọi request.
  - Gộp `OrderService.getCustomerOrderStatusCounts` từ 4 `COUNT(*)` thành 1 `GROUP BY`; bỏ `countByStockLessThanEqual` thừa ở `StatsService`; load biến thể 1 lần thay vì 3 query ở `CartService.addItem`.
- [x] **R3-2.2 `[P1]` Tạo Flyway `V8__round3_indexes_and_constraints.sql`**:
  - Bổ sung `IX_Products_ActiveCategoryPrice` `(active, categoryId, price)` & `IX_Products_ActivePrice` `(active, price)` phục vụ lọc/sắp xếp catalog.
  - Bổ sung `CHECK` constraint mức DB cho `dbo.Vouchers` (`usedCount <= usageLimit`, `discountType <> 'PERCENT' OR discountValue <= 100`).
- [x] **R3-2.3 `[P2]` Chuẩn hóa `ProductVariant.getEffectivePrice()` an toàn với `open-in-view=false`**:
  - Tránh trả `0L` âm thầm khi `product` chưa được fetch (`Hibernate.isInitialized(product)`), cung cấp overload truyền `Product` fallback hoặc fail-fast.

## 3. Bảo mật & Validation
- [x] **R3-3.1 `[P0]` Chặn giới hạn mật khẩu Reset <= 64, hủy Session khi đổi mật khẩu & sửa `VoucherForm.code` max 30 ký tự**:
  - Giới hạn `newPassword` (`6..64` ký tự) & `email` (`<= 100`) ở `PasswordResetController`/`PasswordResetService` (tránh lỗi `BCrypt` > 72 bytes).
  - Hủy mọi `HttpSession` đang hoạt động qua `SessionRegistry` khi `PasswordResetService.resetPassword` thành công.
  - Sửa `VoucherForm.code` từ `@Size(max = 50)` -> `@Size(max = 30)` + validate ở `VoucherService.saveVoucher` khớp `VARCHAR(30)` trong DB tránh lỗi 500 truncation.
- [x] **R3-3.2 `[P1]` Siết Bean Validation DTO, giới hạn tham số URL/API, mở rộng `RateLimitFilter` & SRI/Cookie**:
  - Validate `CheckoutRequest.paymentMethod` (`COD|VIETQR|VNPAY`), trim SĐT trước validate ở `CheckoutRequest`/`ProfileUpdateRequest`/`RegisterRequest`; thêm `@Max`/`@Size` hợp lý cho `ProductForm`, `VoucherForm`; clamp `keyword` (<=100) ở `AdminOrderController`/`AdminProductController`; chống tràn số & length ở `GET /api/vouchers/validate`; chuyển `submitReview` sang `@Valid ReviewForm`.
  - Mở rộng `RateLimitFilter` cho `POST /cart/**`, `POST /wishlist/remove`, `POST /notifications/**`, `GET /captcha/image`; bổ sung SRI cho CDN CSS/JS và `server.servlet.session.cookie.secure=true` ở `application-prod.properties`.

## 4. Tính năng & Hiệu năng
- [x] **R3-4.1 `[P0]` Bổ sung nút Yêu thích (Wishlist Heart Toggle) trên `/product-detail/{id}` & cập nhật Lucide SVG trong `simmen-ui.js`**:
  - Truyền `inWishlist` từ `ProductDetailController`, thêm nút Yêu thích chuẩn `ui-button-system` + `aria-pressed` trên `product-detail.html`.
  - Nâng cấp `simmen-ui.js` (`initWishlistToggle`) cập nhật đồng bộ SVG fill/class `.is-active`/label text cho cả card và trang chi tiết.
- [x] **R3-4.2 `[P1]` Phân trang Admin Lists (`/admin/users`, `/admin/categories`, `/admin/vouchers`), giới hạn CSV & Quick View đa màu / Sticky Price**:
  - Thêm tìm kiếm + `Pageable` cho `/admin/users`, `/admin/categories`, `/admin/vouchers` và giới hạn dòng export CSV.
  - Cho phép chọn biến thể màu trong Quick View Modal (`simmen-ui.js`, không đóng modal khi `OUT_OF_STOCK`) và cập nhật giá trên `#smStickyBuyBar` khi đổi biến thể ở `product-detail.html`.
- [x] **R3-4.3 `[P2]` Tab lọc trạng thái ngay trên `/orders` & bổ sung `@CacheEvict` ở `InventoryService`**:
  - Thêm thanh tab lọc trạng thái (`Tất cả`, `Chờ xác nhận`, `Đang giao`, `Hoàn thành`, `Đã hủy`) vào `orders.html`.
  - Gắn `@CacheEvict(value = CacheConfig.CACHE_HOME_CATALOG, allEntries = true)` trên các mutation của `InventoryService`.

## 5. Test Coverage
- [x] **R3-5.1 `[P1]` Phủ test Race Condition (Checkout/Voucher), `PasswordReset` (max len + session expiry), `VoucherForm` & `PaymentGateway` IPN/Status**:
  - Test đa luồng checkout tồn cuối / voucher `usageLimit=1`, `POST /reset-password` (>64 ký tự + hủy session + user khóa), `VoucherForm` max 30 + validate overflow, `GET /api/payments/{orderId}/status`, `vnpay-ipn` sai `vnp_Amount` & giao dịch hết hạn, `sandbox-confirm-enabled=false`.
- [x] **R3-5.2 `[P2]` Phủ test nhánh phụ Admin Category/Order/User, `ProductDetail` & `calculateShippingSummary`**:
  - Test `AdminCategoryController` validation error/`editId`, `AdminOrderController` chuyển trạng thái sai/not_found/CSV formula escape, `AdminUserController` userId không tồn tại, `ProductDetailController` ID sai kiểu & review guards, `OrderService.calculateShippingSummary` biên `0`/`499_999`/`500_000`.

## 6. UI/UX
- [x] **R3-6.1 `[P1]` Vá Dark Mode `.sm-timeline-dot`, xóa `bg-dark`/`text-dark`, thêm `sm-storefront-body`, Mobile flex-wrap, `th:errors` & `data-confirm`**:
  - Sửa `.sm-timeline-dot` Dark Mode trong `simmen.css`; thay `bg-dark`/`text-dark` sang `.sm-badge-dark`/token SIMMEN (`notifications.html`, `products.html`, badges).
  - Thêm `class="sm-storefront-body"` cho `forgot-password.html` & `reset-password.html`; thêm `flex-wrap gap-2` cho header `profile.html` & admin forms; hiển thị `th:errors` cho `phone`/`address` (`profile.html`) và bind `voucherForm` (`admin/vouchers.html`); thêm `data-confirm` cho xóa hết giỏ, đổi quyền user, khóa/mở voucher.
- [x] **R3-6.2 `[P2]` Đồng bộ Lucide SVG cho các nút còn `<i class="bi">`, hiển thị `paymentStatusLabel` Admin, `width`/`height` chống CLS & A11y**:
  - Thay `<i class="bi">` trong nút bấm sang inline Lucide SVG (`orders.html`, `order-detail.html`, `wishlist.html`, `vouchers.html`, `notifications.html`, `payment.html`, `cart.html`, error/auth pages, admin tables).
  - Hiển thị `order.paymentStatusLabel` ở `admin/orders.html` & `admin/order-detail.html`; bổ sung `width`/`height` cho `<img>` ở `wishlist.html` & Admin; đổi `aria-label="Close"` -> `"Đóng"`; sửa wording `"Đặt hàng COD"` ở `checkout.html` & `orders.html`.

---

# Round 4 — Continuous Autonomous Upgrade Backlog

> Vòng lặp nâng cấp liên tục (Round 4, kiểm toán toàn diện sau Round 3). Thứ tự ưu tiên `P0 -> P1 -> P2`. Mỗi mục chỉ đánh dấu `[x]` sau khi: Code + Test mới/bổ sung + `.\mvnw.cmd test` PASS 100% + Browser E2E `--server.port=8081` (Desktop & Mobile, Light & Dark) + Reset DB + Cập nhật `HANDOFF.md` + Commit sạch.

## 1. Kiến trúc & Clean Code
- [x] **R4-1.1 `[P1]` Cô lập transaction từng đơn trong `PaymentGatewayService.cancelExpiredUnpaidOrders()` & tách render email khỏi DB transaction**:
  - Xử lý từng giao dịch hết hạn trong `REQUIRES_NEW` / `TransactionTemplate` để một đơn lỗi không rollback toàn batch; gộp helper hoàn kho + voucher.
  - Đẩy Thymeleaf email rendering sang after-commit listener hoặc bắt lỗi an toàn để không rollback checkout / đổi trạng thái / reset mật khẩu.
- [x] **R4-1.2 `[P2]` Sửa lệch `CartItem.itemKey`, bỏ double DB sync ở `StorefrontApiController`, sửa `ProductDetailController` `resolve(request)`, gom `PaginationUtils.clampKeyword` & xóa dead code**:
  - Đồng bộ `item.setItemKey(...)` khi gộp biến thể / fallback trong `CartService`; bỏ `syncCartWithDatabase` dư thừa ở AJAX `addToCart`/`updateCartItem`.
  - Truyền `HttpServletRequest` vào `appBaseUrlResolver.resolve(request)` ở `ProductDetailController`; dùng `PaginationUtils.clampKeyword`; xóa các hàm thừa (`getAllUsersForAdmin`, `findAllByOrderByUserIdAsc`, `getAllVouchers`, `findAllByOrderByVoucherIdDesc`, `findByOrder_OrderIdOrderByDetailIdAsc`, `CurrentUserView.from`).

## 2. DB / Flyway / Query
- [x] **R4-2.1 `[P0]` Chặn HTTP 500 `DataIntegrityViolationException` ở Voucher `usageLimit < usedCount`, trùng Variant `(productId, size, colorName)` & lệch `Products.stock`**:
  - `VoucherService.saveVoucher` kiểm tra `usageLimit >= entity.getUsedCount()` trước khi lưu để trả lỗi UI sạch thay vì văng constraint `CK_Vouchers_UsedWithinLimit`.
  - `ProductService.saveVariantFromAdmin` kiểm tra trùng `(productId, size, colorName)` (loại trừ `variantId` hiện tại) trước `saveAndFlush`; `saveProductFromAdmin` giữ `InventoryService.syncProductSummaryFromVariants` khi sản phẩm đã có variant.
- [x] **R4-2.2 `[P1]` Tạo Flyway `V9` indexes (Wishlist, Admin Orders), dọn `PasswordResetTokens` hết hạn, sửa non-SARGable search & đồng bộ thứ tự lock tồn kho**:
  - `V9` thêm `IX_Wishlists_UserCreated` và `IX_Orders_OrderDateId`; thêm scheduled purge token reset hết hạn/đã dùng.
  - Sửa `ProductRepository.searchActiveFiltered*` short-circuit `:pattern IS NULL OR ...` & `:sizePattern IS NULL OR ...`; khóa `Products` (`findAllByProductIdInForUpdate`) trước khi sửa `ProductVariants` ở luồng hủy/hết hạn giống `placeOrder`.
- [x] **R4-2.3 `[P2]` Mở rộng `View_OrderDetails` thêm `colorName`/`sku` & bổ sung DB `CHECK`/ràng buộc schema-entity**:
  - Cập nhật `View_OrderDetails` (`LEFT JOIN dbo.ProductVariants`) & `OrderViewItem` để hiển thị màu/SKU biến thể ở chi tiết đơn khách & admin.
  - Thêm `CHECK` constraints cho `Orders.paymentMethod`, `Orders.paymentStatus`, `PaymentTransactions.provider/status` và khớp `User.password` `length = 100`.

## 3. Bảo mật & Validation
- [x] **R4-3.1 `[P0]` Bảo vệ giới hạn 72 byte UTF-8 của BCrypt ở Login/Register/Profile/Reset & thu hồi session cũ khi `changePassword`**:
  - Chặn mật khẩu >72 UTF-8 byte gọn gàng (validation thân thiện trên đăng ký/đổi mật khẩu/reset; fail an toàn ở `/login` không văng `IllegalArgumentException`).
  - `UserService.changePassword` gọi `expireActiveSessions` thu hồi các phiên đang đăng nhập khác.
- [x] **R4-3.2 `[P1]` Chống bypass `LoginCaptchaFilter` bằng xoay cookie & cải thiện UX `CsrfException`**:
  - Đếm số lần đăng nhập sai theo `(normalizedUsername, clientIp)` có TTL song song với `HttpSession` để xóa cookie không reset CAPTCHA.
  - Redirect `CsrfException` non-API về `/login?error=session_expired` thân thiện thay vì trang 403, giữ JSON `403` cho `/api/**`.
- [x] **R4-3.3 `[P1]` Bổ sung `@Max` cho `VariantForm` & `updateVariantStock` DTO, chống tràn số `OrderService` & chuẩn hóa `PaginationUtils.parsePage`**:
  - Giới hạn `priceOverride <= 1_000_000_000L`, dùng DTO `@Valid` ở `updateVariantStock`, dùng `Math.multiplyExact`/`Math.addExact` khi tính tiền đơn.
  - Chuyển toàn bộ controller phân trang sang `String page` + `PaginationUtils.parsePage` & bổ sung mapping ở `GlobalExceptionHandler`.

## 4. Tính năng & Hiệu năng
- [x] **R4-4.1 `[P0]` Sửa URL ảnh S3/CDN bị lỗi (`th:src="@{'/' + ...}"`) trên toàn bộ template Thymeleaf SSR**:
  - Tạo shared Thymeleaf helper bean delegating `WebAssetUtils.resolveAssetSrc` (`@assets.url(...)`) và thay toàn bộ `'/' +` ở Storefront & Admin templates.
- [x] **R4-4.2 `[P1]` Đồng bộ Cart Drawer với trang `/cart`, xử lý `403/429` trong `simmen-ui.js` & trả `syncNotices` qua Cart API**:
  - Khi thao tác `#smCartDrawer` trên `/cart`, đồng bộ bảng `/cart` và summary; guard `!r.ok` ở `addToCartAjax` & `initWishlistToggle`; trả `syncNotices` trong `CartPayload`.
- [x] **R4-4.3 `[P1]` Hoàn thiện UX: khóa VNPAY & QR khi hết hạn, hiển thị `loyaltyHistory`, hiện `colorName` giỏ/checkout, voucher động checkout, Dark Mode `@media print` & canonical `/products?cid=`**:
  - Ẩn/khóa link VNPAY & QR khi giao dịch `EXPIRED`/`PAID`; render `loyaltyHistory` kèm nút copy mã ở `profile.html`.
  - Hiện `colorName` trong `cart.html` & `checkout.html`; load public vouchers động ở `checkout.html`; sửa `@media print` ép nền trắng chữ đen kể cả ở Dark Mode; giữ `cid` canonical và hỗ trợ size cấu hình.

## 5. Test Coverage
- [x] **R4-5.1 `[P1]` Bổ sung test concurrency/lỗi Loyalty, soft-deactivate Variant, xóa ảnh gallery primary & guard variant khi đặt hàng**:
  - Test `POST /profile/loyalty/redeem` thiếu điểm & race condition 500 điểm; test xóa biến thể đã có đơn (soft-deactivate), xóa gallery `isPrimary=true`, thay ảnh chính cleanup orphan, đặt hàng với variant bị vô hiệu.
- [x] **R4-5.2 `[P2]` Bổ sung test Review/IPN `RateLimitFilter`, API/Form `CsrfException`, `CacheConfig` TTL, `UserService` lỗi & `ApiExceptionHandler`**:
  - Test rate limit review & exemption IPN, `CacheConfig.putIfAbsent`/`get`/`sweep`, `/api/**` CSRF 403 JSON, `updateProfile` trùng email, `changePassword` sai mật khẩu, `CartController` lỗi qty/hết hàng & `ApiExceptionHandler`.

## 6. UI/UX
- [x] **R4-6.1 `[P1]` Sửa căn lề `.sm-filter-btn`, hoàn tất chuyển icon nút tương tác sang Lucide SVG & sửa xung đột Quick View -> Cart Drawer**:
  - Sửa `.btn.text-start { justify-content: flex-start; }`; chuyển các icon tương tác còn lại (`#smThemeToggleBtn`, chuông thông báo, mobile bottom nav, back-to-top, `.sm-wishlist-btn`, `.sm-theme-pill-btn`, toast JS) sang Lucide SVG.
  - Chờ `hidden.bs.modal` trên Quick View trước khi mở Cart Drawer; dọn selector `.btn-simmen`/`.btn-simmen-gold` thừa.
- [x] **R4-6.2 `[P1]` Bổ sung A11y (label form Admin, tab `aria-labelledby`, heading modal) & chống Mobile Overflow / CLS**:
  - Thêm `<label class="visually-hidden">` / `aria-label` cho các input Admin thiếu nhãn; bổ sung `aria-labelledby` cho tabpanels ở `product-detail.html`; sửa `<h5>` modal/offcanvas ở `admin-layout.html`.
  - Giới hạn độ rộng `.sm-search-dropdown` & `.sm-admin-search-group` trên viewport `320px`; thêm `width`/`height` cho `#smQvImage`; thu gọn phân trang dạng sliding window.

---

# Round 5 — Continuous Autonomous Upgrade Backlog

> Vòng lặp nâng cấp liên tục (Round 5, kiểm toán toàn diện sau Round 4). Thứ tự ưu tiên `P0 -> P1 -> P2`. Mỗi mục chỉ đánh dấu `[x]` sau khi: Code + Test mới/bổ sung + `.\mvnw.cmd test` PASS 100% + Browser E2E `--server.port=8081` (Desktop & Mobile, Light & Dark) + Reset DB + Cập nhật `HANDOFF.md` + Commit sạch.

## 1. Kiến trúc & Clean Code
- [x] **R5-1.1 `[P1]` Chuẩn hóa `PaginationUtils` cho `ProductDetailController` & filter controllers, đưa `/api/payments/**` & `/api/notifications/**` vào `ApiExceptionHandler`**:
  - Chuyển `ProductDetailController` (`reviewPage`) và các filter param kiểu số (`OrderHistoryController`, `AdminOrderController`, `AdminProductController`, `AdminCategoryController`, `AdminVoucherController`) sang `String` + `PaginationUtils.parsePage`/`parsePositiveInt`.
  - Đưa `/api/payments/**` (`PaymentController`) và `/api/notifications/**` (`NotificationController`) về phạm vi JSON của `ApiExceptionHandler` (hoặc controller API riêng) để trả JSON `400` thay vì redirect HTML khi tham số sai kiểu.
- [x] **R5-1.2 `[P2]` Đồng bộ `WebUtils.getSessionMutex(session)` ở `CartService`, sửa `TtlConcurrentCache.putIfAbsent`, chuẩn hóa wording checkout & dọn dead code**:
  - Khóa đồng bộ thao tác đọc/ghi `ShoppingCart` trong `CartService` qua `WebUtils.getSessionMutex(session)`; dùng cờ `inserted` trong `TtlConcurrentCache.putIfAbsent` thay cho so sánh tham chiếu `==`.
  - Chuẩn hóa tiêu đề `CheckoutController` (`"Thanh toán đơn hàng - SIMMEN"`) và nút `"Mua ngay"` ở `product-detail.html`; dọn dead methods (`countByStockLessThanEqual`, `findByVariantIdAndProduct_ProductIdAndActiveTrue`, `countDistinctActiveColors`, `restoreStockForOrder`, tái dùng `ClientIpResolver` bean).

## 2. DB / Flyway / Query
- [x] **R5-2.1 `[P1]` Gỡ `@EntityGraph` dư thừa ở `PaymentTransactionRepository` & giới hạn query `StatsService`**:
  - Thu gọn `@EntityGraph` của `findByTxnRef` xuống `{ "order", "order.user" }` và bỏ `@EntityGraph` thừa trên `findByStatusAndExpiresAtBefore` để tránh join 5 bảng Cartesian product.
  - Giới hạn truy vấn `View_DailyRevenue` (90 ngày gần nhất) và bảng cảnh báo `lowStockProducts` ở Dashboard (`Top 20`, chỉ tính sản phẩm `active = true`).
- [x] **R5-2.2 `[P2]` Bỏ truy vấn thừa ở `GlobalModelAttributes` cho `POST`/non-view routes, escape wildcard SQL `LIKE` & tránh ghi đè `stock` sai**:
  - Loại `/robots.txt` và mọi non-GET (`POST`) redirect khỏi `wishlistProductIds` / `unreadNotificationCount` trong `GlobalModelAttributes`.
  - Escape `%`, `_`, `[` trong keyword tìm kiếm (`PaginationUtils.escapeLikePattern`); không ép `product.stock = 0` từ biến thể nếu admin chỉnh sản phẩm không còn biến thể `active = true`.

## 3. Bảo mật & Validation
- [x] **R5-3.1 `[P0]` Chặn thanh toán giao dịch online đã quá hạn `expiresAt` trước lúc scheduler chạy & siết thứ tự cập nhật `PaymentGatewayService`**:
  - Kiểm tra `expiresAt > now` trong `PaymentGatewayService` (`handleVnpayIpn`, `confirmSandboxPayment`) và trong `PaymentTransactionRepository.markPaidIfPending` (`AND p.expiresAt > :now`).
  - Ràng buộc `o.status = 0 AND o.paymentStatus = 'PENDING'` khi chuyển `PAID` và hủy `Orders` trước khi mark `PaymentTransactions` `EXPIRED` trong `cancelSingleExpiredTransaction` để chống race condition lệch trạng thái.
- [x] **R5-3.2 `[P1]` Chống xóa sạch bảng `LoginAttemptTracker` khi đầy & kiểm tra `expiresAt` trong `VoucherRepository.incrementUsageIfAvailable`**:
  - Thay `attempts.clear()` trong `LoginAttemptTracker.evictIfNeeded` bằng dọn entry hết hạn rồi evict ~10% cũ nhất.
  - Bổ sung điều kiện `(v.expiresAt IS NULL OR v.expiresAt > :now)` trong câu `UPDATE` atomic trừ lượt voucher.

## 4. Tính năng & Hiệu năng
- [x] **R5-4.1 `[P1]` Sửa lỗi Admin kích hoạt lại biến thể đã ẩn khi lưu tồn kho & thêm `CacheControl` cho `/uploads/**`**:
  - Hiển thị trạng thái `Đang ẩn` và giữ nguyên giá trị `active` thật (checkbox tường minh) thay cho hidden `active=true` trên `admin/product-form.html`.
  - Thêm `CacheControl` công khai 7 ngày cho resource handler `/uploads/**` trong `WebMvcConfig`.
- [x] **R5-4.2 `[P2]` Tách `expiredUrl` đổi mật khẩu khỏi `?error=locked`, chuẩn hóa `totalPages` `AdminOrderController` & dọn URL object leak JS**:
  - Dùng `/login?error=session_expired` cho `SessionInformationExpiredStrategy` để phân biệt hết phiên do đổi mật khẩu với tài khoản bị khóa.
  - Chuẩn hóa `Math.max(1, ...)` cho `AdminOrderController`; revoke object URL cũ khi preview ảnh và đồng bộ tham số `toast()` trong `simmen-ui.js`.

## 5. Test Coverage
- [x] **R5-5.1 `[P1]` Bổ sung test quá hạn thanh toán trước scheduler, JSON error cho `/api/payments/**` & `/api/notifications/**`, tham số biên `reviewPage`/`status`**:
  - Test `confirmSandboxPayment` và `handleVnpayIpn` từ chối xác nhận khi `expiresAt < now` dù `status` đang `PENDING`.
  - Test `GET /api/payments/abc/status` (400 JSON), `POST /api/notifications/read-all` (401/200 JSON) và `?reviewPage=abc` / `?status=abc`.
- [x] **R5-5.2 `[P2]` Phủ test `TtlConcurrentCache.putIfAbsent` cùng tham chiếu, `LoginAttemptTracker` eviction, `PagerHelper.window`, giữ trạng thái variant & wildcard `LIKE`**:
  - Unit test `TtlConcurrentCache.putIfAbsent` cùng tham chiếu, `PagerHelper.window` các mốc `totalPages = 0,1,5,7,15`, `LoginAttemptTracker` giữ counter khi eviction, Admin sửa tồn kho giữ variant `active=false` và tìm kiếm escape `%`/`_`.

## 6. UI/UX
- [x] **R5-6.1 `[P1]` Thay thế toàn bộ `<i class="bi ...">` còn sót sang inline Lucide SVG & gỡ CDN `bootstrap-icons.min.css`**:
  - Chuyển sạch mọi `<i class="bi ...">` trong Storefront & Admin (`layout.html`, `admin-layout.html`, `home.html`, `products.html`, `product-detail.html`, `cart.html`, `checkout.html`, `orders.html`, `order-detail.html`, `payment.html`, `profile.html`, `vouchers.html`, `wishlist.html`, `notifications.html`, auth pages, `admin/dashboard.html`, `admin/product-form.html`).
  - Bổ sung `.sm-hub-tile svg` CSS và gỡ stylesheet CDN `bootstrap-icons.min.css`.
- [x] **R5-6.2 `[P1]` Sửa lỗi Dark Mode `@media print` (`.bg-light`/`.table-light`) & `<select.form-select>::picker-icon` Chromium**:
  - Reset `--sm-surface-subtle` & `--sm-ivory` và override `:root[data-theme="dark"] .bg-light, .table-light` trong `@media print`, ẩn `.sm-sticky-buy` khi in.
  - Bổ sung `select.form-select::picker-icon { display: none; }` trong `simmen.css` để xử lý mũi tên `▼` dư trên Chromium 135+.
- [x] **R5-6.3 `[P2]` Hoàn thiện A11y label/`<fieldset>`, `width`/`height` ảnh render JS & đồng bộ `.simmen-heading`**:
  - Đã gắn `for="profileUsername"`/`id="profileUsername"` cho `Tên đăng nhập` ở `profile.html`, chuyển nhóm phương thức thanh toán ở `checkout.html` sang `<fieldset>`/`<legend>`, bổ sung `width`/`height` (`64x80` trong `renderCartDrawer`, `44x54` trong `initLiveSearch`) ở `simmen-ui.js`, đồng bộ `.simmen-heading` trên toàn bộ `<h1>`/`<h2>` (`home.html`, `profile.html`, `admin/*`), và bổ sung assertion trong `ProductionHardeningTest`. *(Verified: 115/115 tests + Browser E2E 8081 PASS + DB reset)*


---

# Round 6 Backlog (Deep Audit Continuous Upgrade)

## 1. Kiến trúc & Clean Code
- [ ] **R6-1.1 `[P1]` Dọn file upload mồ côi khi rollback `@Transactional` trong `ProductService`**:
  - Đăng ký `TransactionSynchronizationManager.registerSynchronization` (`afterCompletion(STATUS_ROLLED_BACK)`) gọi `fileStorageService.deleteIfManaged(storedPath)` trong `saveProductFromAdmin` & `addGalleryImage`.
- [ ] **R6-1.2 `[P2]` Xóa dead code/imports (`SecurityConfig`, `Order`) & dùng `ClientIpResolver` trong `PaymentController`**:
  - Gỡ field thừa `rateLimitTrustForwardedFor`, `rateLimitTrustedProxies` + imports không dùng ở `SecurityConfig`, gỡ `Order.getTotalQuantity()`, và inject `ClientIpResolver` vào `PaymentController.paymentPage`.

## 2. DB / Flyway / Query
- [ ] **R6-2.1 `[P1]` Flyway `V11` bổ sung composite & covering index cho `Orders`, `Notifications`, `StatsService`**:
  - Thêm `IX_Orders_UserStatusDateId (userId, status, orderDate DESC, orderId DESC)`, `IX_Notifications_UserDateId (userId, createdAt DESC, notificationId DESC)`, và `IX_Orders_StatusOrderDate_Revenue (status, orderDate) INCLUDE (totalAmount)`.
- [ ] **R6-2.2 `[P2]` Mở rộng `Products.sizeList` lên `VARCHAR(255)` chống lỗi SQL truncation**:
  - Flyway migration `ALTER TABLE dbo.Products ALTER COLUMN sizeList VARCHAR(255) NULL` kèm `@Size(max = 255)` trên `ProductForm`.

## 3. Bảo mật & Validation
- [x] **R6-3.1 `[P0]` Fail-fast `@PostConstruct` trong `PaymentGatewayService` chặn default dev secret ở production**:
  - Khi `!sandboxConfirmEnabled`, ném `IllegalStateException` lúc khởi động nếu `vnpayHashSecret` rỗng hoặc còn là `SIMMEN_DEV_SANDBOX_SECRET_KEY_2026`, hoặc `vnpayTmnCode` còn là `SIMMEN_SANDBOX`; bỏ fallback dev default trong `application-prod.properties` và bổ sung test trong `ProductionInfraTest`. *(Verified: 116/116 tests PASS)*
- [x] **R6-3.2 `[P0]` Chặn bypass matrix/path-parameter (`;jsessionid=...`, `;x=1`) trong `LoginCaptchaFilter` & `RateLimitFilter`**:
  - Tạo `SecurityPathNormalizer` bóc matrix params `;...` trên từng segment, chuẩn hóa `contextPath` & slash lặp trong `LoginCaptchaFilter` và `RateLimitFilter`, kèm regression tests trong `SecurityRedTeamTest` & `ProductionInfraTest`. *(Verified: 118/118 tests PASS)*
- [ ] **R6-3.3 `[P1]` Siết `/api/vouchers/validate`, fallback sinh mã `LoyaltyService` & tối ưu `LoginAttemptTracker.evictIfNeeded`**:
  - Yêu cầu đăng nhập (hoặc `AUTH` rate-limit) cho `/api/vouchers/**` chống enumeration, đổi fallback `LoyaltyService` sang `SecureRandom`/`UUID` thay `currentTimeMillis()`, và throttle/lock nhẹ `LoginAttemptTracker.evictIfNeeded`.

## 4. Tính năng & Hiệu năng
- [x] **R6-4.1 `[P0]` Đồng bộ `paymentStatus`/`PaymentTransaction` khi hủy đơn online & chặn tự hủy đơn đã `PAID`**:
  - Tạo Flyway `V11__allow_cancelled_payment_status.sql` mở rộng `CK_Orders_PaymentStatus` & `CK_PaymentTx_Status` thêm `'CANCELLED'`; cập nhật `Order.isCancellable()`, `Order.getPaymentStatusLabel()`, `OrderRepository`, `PaymentTransactionRepository`, `PaymentGatewayService`, `OrderService` và `payment.html`.
  - Bổ sung regression test trong `PaymentGatewayTest` (khách/admin hủy đơn `PENDING` online đồng bộ `CANCELLED` và chặn `confirmSandboxPayment`; chặn khách tự hủy đơn đã `PAID`). *(Verified: 119/119 tests + Browser E2E 8081 PASS)*
- [ ] **R6-4.2 `[P1]` Đồng bộ `Products.stock = 0` khi toàn bộ biến thể bị tắt (`active = false`)**:
  - Luôn gọi `syncProductSummaryFromVariants(pid)` sau mọi thao tác lưu/toggle variant và save product có variant, tránh UI hiển thị "Còn hàng" nhưng Add-to-Cart/Checkout báo hết hàng.
- [ ] **R6-4.3 `[P1]` Lọc hết lượt trong `VoucherRepository.findActivePublicVouchers` & giữ cache chính xác theo thời gian**:
  - Thêm `(v.usageLimit IS NULL OR v.usedCount < v.usageLimit)` vào `findActivePublicVouchers`, evict `publicVouchers` khi tăng `usedCount` chạm ngưỡng, và lọc lại `expiresAt` ở tầng service ngoài cache.

## 5. Test Coverage
- [ ] **R6-5.1 `[P1]` Bổ sung regression tests cho matrix-URL bypass, `REQUIRES_NEW` fault isolation, hủy đơn `PAID`/`PENDING` & all-inactive variants**:
  - Thêm tests vào `SecurityRedTeamTest`, `PaymentGatewayTest`, `OrderModuleTest` / `VariantAndMigrationTest`.

## 6. UI/UX
- [x] **R6-6.0 `[P1]` Sửa 6 lỗi giao diện thực tế từ `D:\SIMMAN\Lỗi giao diện` & cập nhật Prompt Ca Sáng**:
  - Đặt `.badge { font-size: 0.75rem; line-height: 1.2; }` chống thu nhỏ `< 11px` trong bảng/khối `.small`; bổ sung `.admin-topbar .sm-gold-text` (`#FF6B35`), `.sm-admin-sidebar-label` (`#B8B0AA`), và nâng các badge `bg-*-subtle` sang `text-*-emphasis` đạt WCAG AA.
  - Thu gọn độ rộng cột `cart.html` (`145px`/`56px`) hết tràn ngang Desktop; thêm padding lọt lòng bảng Admin trong `.bg-white.rounded-4`; đặt `background-color: #010002` nền chắc cho `.simmen-hero` + sáng `.sm-hero-glass-stat .small`; ẩn `visibility: hidden` cho `.simmen-back-top`; thêm `th:title` cho `.sm-nav-username`; bổ sung quy trình rà `D:\SIMMAN\Lỗi giao diện` vào `docs/PROMPTS_DAY_NIGHT.md`. *(Verified: 116/116 tests + Browser E2E 8081 PASS)*
- [ ] **R6-6.1 `[P1]` Mobile overflow `orders.html`, voucher `.btn` `checkout.html`, tương phản số lượng Cart Drawer & A11y keyboard/heading**:
  - Thêm `flex-wrap justify-content-end` ở `orders.html`, chuẩn hóa chip voucher sang `.btn.btn-secondary.btn-sm`, bỏ `.disabled` trên readout số lượng `renderCartDrawer`, hỗ trợ `ArrowDown`/`ArrowUp`/`Enter` + `aria-activedescendant` cho Live Search, và đổi title drawer/modal sang `<h2>`.
- [ ] **R6-6.2 `[P2]` Sửa `step="1000"` sang `step="1"` trên `priceOverride` ở `admin/product-form.html`**:
  - Cho phép Admin nhập giá lẻ hợp lệ (VD `299900`) khớp với validation backend.
