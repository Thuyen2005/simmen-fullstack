# ROADMAP — SIMMEN Fullstack (`Spring Boot 4.2 + Next.js 16.5 + SQL Server`)

> Quy tắc: Làm tuần tự từng chặng `[ ]`. Chỉ đánh dấu `[x]` sau khi qua đủ các cổng kiểm chứng bắt buộc trong `AGENTS.md` (Backend `.\mvnw.cmd test`, Frontend `lint + tsc + build`, Browser E2E 2 lớp Kỹ thuật + Visual Craft theo `DESIGN.md` tại `:8081/:3001`, reset DB nếu cần, commit sạch).

---

## Round 1 — Monorepo Foundation, REST API v1 & Luxury Design System

- [x] **F1-1 [P0] — Chuẩn hóa Monorepo, Next.js Proxy & Dual-Lane Scripts** *(Done: dọn `frontend/.git`, cấu hình `next.config.ts` rewrites + images, tạo `scripts/dev-preview.ps1` & `scripts/e2e-servers.ps1`; `mvnw test` 119/119 PASS, `lint+tsc+build` 0 err, E2E `:8081/:3001` PASS)*
  - Dọn nested `frontend/.git`, gộp toàn bộ file frontend sạch vào root git monorepo, rà soát `.gitignore`.
  - Cấu hình `frontend/next.config.ts`: `rewrites()` proxy `/api/**`, `/images_simmen/**`, `/uploads/**`, `/captcha/**` sang `process.env.BACKEND_INTERNAL_URL || "http://localhost:8080"`, cấu hình `images.remotePatterns` (VietQR, Pexels, Unsplash, localhost).
  - Tạo `scripts/dev-preview.ps1` (khởi chạy/restart làn preview `:8080` + `:3000` cho người dùng xem) và `scripts/e2e-servers.ps1` (bật/dừng sạch làn E2E `:8081` + `:3001` cho AI).
  - *Nghiệm thu*: `git status` sạch nested gitlink; `frontend` lint/tsc/build pass; `backend .\mvnw.cmd test` 100% PASS.

- [x] **F1-2 [P0] — Backend REST API v1 Core, CORS, CSRF & Auth JSON** *(Done: `vn.simmen.api.v1.common` `ApiResponse`/`PageResponse`/`V1ApiExceptionHandler` ProblemDetail, CORS + `SecurityConfig` + `RateLimitFilter`, `V1AuthController` 7 endpoints; `mvnw test` 122/122 PASS + E2E proxy `:8081/:3001` PASS)*
  - Tạo chuẩn response dùng chung: `ApiResponse<T>`, `PageResponse<T>`, chuẩn hóa `ApiExceptionHandler` theo RFC 7807 `ProblemDetail` (mapping rõ 400/401/403/404/409/429/500).
  - Mở khóa & chuẩn hóa Auth REST API dưới `/api/v1/auth/**`: `GET /csrf`, `POST /login` (hỗ trợ JSON + tích hợp `LoginAttemptTracker` & captcha check), `POST /register`, `POST /logout`, `GET /me`, `POST /forgot-password`, `POST /reset-password`.
  - Cấu hình CORS có kiểm soát theo env (`ALLOWED_ORIGINS`, `allowCredentials=true`) cho Next.js dev/prod, không phá các route Thymeleaf & API cũ.
  - *Nghiệm thu*: Giữ nguyên 119 test cũ PASS + bổ sung integration test cho `/api/v1/auth/**` & `ProblemDetail`.

- [x] **F1-3 [P0] — Backend Catalog & Product REST API v1** *(Done: `V1CatalogController` `/api/v1/home`, `/categories`, `/products`, `/products/{id}`, 10 DTOs, query cover image & rating breakdown chống N+1; `mvnw test` 125/125 PASS + E2E `:8081/:3001` PASS)*
  - Tạo `CatalogApiController` (`/api/v1/home`, `/api/v1/categories`, `/api/v1/products`, `/api/v1/products/{id}`):
    - `/api/v1/home`: hero/featured/new-arrivals/bestsellers + categories kèm số lượng sản phẩm.
    - `/api/v1/products`: lọc theo `categoryId`, `q`, `minPrice`, `maxPrice`, `size`, `sort`, phân trang `page/size` trả về `PageResponse<ProductSummaryDto>`.
    - `/api/v1/products/{id}`: chi tiết sản phẩm + danh sách `variants` (SKU, size, colorName, colorHex, stock, effectivePrice), `galleryImages`, `reviews`, `ratingStats`, `relatedProducts`.
  - *Nghiệm thu*: `.\mvnw.cmd test` 100% PASS với integration test lọc/phân trang/404.

- [x] **F1-4 [P0] — SIMMEN Luxury Design System v3, Motion Primitives & Global Shell (`Next.js 16`)** *(Done: tokens `--sm-*` Light/Dark, `Playfair Display` + `Be Vietnam Pro`, Motion Primitives, `api-client`/`server-api`, `Navbar`, `⌘K` Command Search, `MobileBottomNav`, `Footer`, 12 route shells; `lint+tsc+build` 0 err, E2E `:8081/:3001` Desktop & Mobile Light/Dark 0 err)*
  - Đọc `frontend/node_modules/next/dist/docs/` và `DESIGN.md` trước khi triển khai `layout.tsx`, `ThemeProvider`, fonts.
  - Chuẩn hóa `frontend/src/app/globals.css` theo `DESIGN.md` cho **Light & Dark mode** (tokens `--sm-*`, `Playfair Display` + `Be Vietnam Pro`, `@media print` sạch cho hóa đơn).
  - Tạo bộ Motion Primitives tái sử dụng tại `frontend/src/components/motion/` (`Reveal`, `StaggerGrid`, `SheenButton`, `NumberTicker`, `PageTransition`) trên `motion` + `lenis` (tôn trọng `prefers-reduced-motion`).
  - Tạo `frontend/src/lib/api-client.ts` (typed fetch wrapper, tự đọc & đính kèm `X-XSRF-TOKEN`, parse `ApiResponse` / `ProblemDetail`), `BrandLoader` & `EmptyState` SVG tối giản, `Navbar` (glassmorphic + theme toggle + cart/wishlist badge), `CommandPaletteSearch` (`⌘K` dùng `cmdk` có lịch sử tìm gần đây + gợi ý ảnh sản phẩm), `MobileBottomNav`, `Footer` (0 link chết).
  - *Nghiệm thu*: `lint + tsc + build` PASS; E2E `:8081/:3001` Desktop & Mobile, Light & Dark 0 console/hydration error & đạt Visual Craft theo `DESIGN.md`.

- [x] **F1-5 [P1] — Backend Hardening (Cleanup, SQL Indexes, Security)** *(Done: `ProductService.scheduleRollbackImageCleanup`, `V12__performance_and_covering_indexes.sql` 4 indexes, `LoyaltyService` UUID fallback, `LoginAttemptTracker.evictIfNeeded` synchronized; `mvnw test` 129/129 PASS)*
  - Dọn file upload mồ côi qua `TransactionSynchronizationManager` khi rollback `@Transactional` trong `ProductService`.
  - Tạo Flyway migration `V12__performance_and_covering_indexes.sql` bổ sung composite & covering index cho `Orders`, `Notifications`, và truy vấn của `StatsService`.
  - Chuyển sinh mã thưởng trong `LoyaltyService` sang `SecureRandom`/`UUID` và tối ưu `LoginAttemptTracker.evictIfNeeded`.
  - *Nghiệm thu*: `.\mvnw.cmd test` 100% PASS (kèm unit test rollback cleanup & loyalty random).

---

## Round 2 — Editorial Storefront, High-Conversion Shopping & Brand Trust

- [x] **F2-1 [P0] — Trang chủ Editorial Luxury (`/`)** *(Done: `HeroCarousel` 3 slide, `EditorialMarquee`, `CategoryBento` 6 danh mục, `ProductCard` Quick Add Size + `ProductQuickViewDialog`, `VoucherStrip`, `BrandStorySection`, `HomeSkeleton`; `lint+tsc+build` 0 err, E2E 2 lớp `:8081/:3001` Desktop/Mobile Light/Dark 24/24 ảnh OK, 0 console err)*
  - Hero Lookbook Carousel 3 slide với split-line text reveal & subtle parallax (`motion`), CTA rõ ràng, ảnh thật từ `images_simmen`.
  - **Editorial Marquee** giới thiệu chất liệu & cam kết thương hiệu; **Visual Category Bento Grid** dùng ảnh thật từng dòng sản phẩm.
  - Các dải `Featured`, `New Arrivals`, `Bestsellers` dùng `ProductCard` cao cấp theo `DESIGN.md`: tỉ lệ `4/5`, hover zoom/đổi ảnh phụ, thanh **Quick Add Size** (chọn nhanh `M/L/XL/XXL` thêm giỏ ngay trên card) + **Quick View**, nút Wishlist tim có spring pop, tiêu đề `line-clamp-2`.
  - Brand Story & Trust Strip (Freeship 500k, Đổi trả 30 ngày, May đo chuẩn form Việt).
  - *Nghiệm thu*: Frontend build + E2E `:8081/:3001` Desktop/Mobile, Light/Dark đạt chuẩn `DESIGN.md`.

- [x] **F2-2 [P0] — Catalog & Bộ lọc Đa Chiều (`/products`)** *(Done: `catalog-query.ts`, `CatalogFilters` Desktop Sidebar + Mobile `Sheet`, `ActiveFilterChips`, `CatalogPagination`, `CatalogSkeleton`, `EmptyState`, `ProductQuickViewDialog`, fix `StaggerGrid immediate` & `Sheet`/`Dialog` `opacity: 1`; `lint+tsc+build` 0 err, E2E `:8081/:3001` Desktop/Mobile Light/Dark PASS)*
  - Bộ lọc đồng bộ URL (`category`, `q`, `minPrice`, `maxPrice`, `size`, `sort`, `page`).
  - Sidebar bộ lọc trên Desktop + `Sheet` Drawer bộ lọc trên Mobile, Active Filter Chips (`layoutId` transition mượt) xóa từng điều kiện 1 click, Skeleton loading, Empty State SVG editorial.
  - Tích hợp `QuickViewDialog` gọi `/api/products/{id}/quick-view` cho phép chọn size/màu và thêm ngay vào giỏ.
  - *Nghiệm thu*: Frontend build + E2E lọc/phân trang/Quick View Desktop & Mobile, Light & Dark.

- [x] **F2-3 [P0] — Trang Chi Tiết Sản Phẩm & Smart Size Recommender (`/products/[id]`)** *(Done: `GET /api/v1/products/{id}` lọc sao + Verified Buyer batched query, `POST /api/v1/products/{id}/reviews`, `/products/[id]` Gallery/Lightbox, Variant Selector, Smart Size Recommender, Tabs + Review form, Sticky Buy Bar; Backend `130/130 PASS`, Frontend `lint+tsc+build` 0 err/0 warn, E2E `:8081/:3001` Desktop/Mobile Light/Dark PASS)*
  - Gallery ảnh nhiều góc nhìn, zoom mượt theo chuột + Lightbox phóng to toàn màn hình.
  - Variant Selector trực quan (color swatches + size pills có `layoutId` + tồn kho live từng biến thể + cập nhật giá hiệu lực).
  - **Size Guide Modal + Smart Size Recommender**: nhập chiều cao (cm) & cân nặng (kg) → gợi ý size `M / L / XL / XXL` chuẩn vóc dáng nam Việt.
  - Tabs Mô tả / Chất liệu & Bảo quản / Đánh giá khách hàng (lọc theo số sao, huy hiệu *Đã mua hàng* Verified Buyer, form gửi review `POST /api/v1/products/{id}/reviews`).
  - Sticky Buy Bar khi cuộn xuống + dải Sản phẩm liên quan.
  - *Nghiệm thu*: Backend/Frontend pass + E2E chọn biến thể, thử Smart Size Recommender, thêm vào giỏ.

- [x] **F2-4 [P0] — Slide-over Mini Cart Drawer & Trang Giỏ Hàng (`/cart`)** *(Done: `NumberTicker` delta, `StorefrontProvider` Optimistic UI + rollback + `syncNotices`, `FreeshipProgressBar`, `MiniCartDrawer`, `CartPageView` + gợi ý đạt Freeship, route shell `/checkout`; Frontend `lint+tsc+build` 0 err/0 warn, E2E `:8081/:3001` Desktop/Mobile Light/Dark + giữ phiên cookie `JSESSIONID` PASS)*
  - Kết nối `/api/cart`, `/api/cart/add`, `/api/cart/update`, `/api/cart/remove` với `CartProvider` toàn cục.
  - Thanh tiến độ **Freeship 500.000đ** dùng `NumberTicker`, hiển thị `syncNotices` khi tồn kho thay đổi, Optimistic UI + rollback khi lỗi.
  - Trang `/cart` đầy đủ với tóm tắt đơn, ước tính phí ship, gợi ý mua thêm đạt Freeship và nút đi tiếp `/checkout`.
  - *Nghiệm thu*: E2E thêm/tăng/giảm/xóa giỏ hàng giữ đúng phiên cookie trên cả Desktop & Mobile.

- [x] **F2-5 [P1] — Kho Voucher (`/vouchers`) & Wishlist (`/wishlist`)** *(Done: `V1VoucherWishlistController` `/api/v1/vouchers`, `/api/v1/wishlist/**`, `V1VoucherWishlistApiTest`, trang `/vouchers` sao chép 1 click, `/wishlist` đồng bộ `StorefrontProvider`, fix `useMounted` hydration guard trên `Navbar`/`MobileBottomNav`; Backend `132/132 PASS`, Frontend `lint+tsc+build` 0 err/0 warn, E2E `:8081/:3001` Desktop/Mobile Light/Dark 0 console/hydration error PASS)*
  - Bổ sung REST endpoint `/api/v1/vouchers` (danh sách voucher đang hiệu lực) và `/api/v1/wishlist` (danh sách sản phẩm đã lưu + toggle).
  - Trang `/vouchers`: thẻ voucher editorial với hạn dùng, điều kiện đơn tối thiểu, nút sao chép mã 1 click.
  - Trang `/wishlist`: lưới sản phẩm đã thích, bỏ thích hoặc Quick Add nhanh vào giỏ hàng.
  - *Nghiệm thu*: Backend test + Frontend build + E2E `/vouchers` và `/wishlist`.

- [x] **F2-6 [P1] — Hệ Thống Showroom (`mapcn`) & Bộ Trang Tin Cậy Thương Hiệu** *(Done: cài `mapcn` + tinh chỉnh `ui/map.tsx` React 19 clean, `/showrooms` 4 chi nhánh tương tác Light/Dark, `/about`, `/policies`, `/faq` filter + `<Accordion>`; `lint+tsc+build` 0 err/0 warn, E2E `:8081/:3001` cả 4 trang Desktop/Mobile Light/Dark 0 console/dead-link PASS)*
  - Trang `/showrooms`: tích hợp **`mapcn` (MapLibre + `shadcn/ui`)** hiển thị bản đồ tương tác hệ thống boutique SIMMEN (đồng bộ Light/Dark style, click pin xem địa chỉ, giờ mở cửa, hotline, nút chỉ đường).
  - Bộ trang chuẩn thương mại điện tử thật (loại bỏ 100% dead link Header/Footer): `/about` (Câu chuyện thương hiệu & Quy trình may đo), `/policies` (Chính sách đổi trả 30 ngày, Vận chuyển, Bảo mật, Điều khoản), `/faq` (Accordion câu hỏi thường gặp).
  - *Nghiệm thu*: Frontend build + E2E mở `/showrooms`, `/about`, `/policies`, `/faq` trên Desktop & Mobile, Light & Dark, 0 dead link.

---

## Round 3 — Auth, Checkout 3 Bước & Thanh Toán VietQR / VNPay

- [x] **F3-1 [P0] — Backend Checkout, Orders, Payments & Account REST API v1** (`136/136` backend test PASS, migration `V13__user_addresses.sql`, `/api/v1/orders/**`, `/api/v1/payments/**`, `/api/v1/account/**`)
  - Tạo REST API v1 đầy đủ cho luồng mua hàng & tài khoản:
    - `POST /api/v1/orders` (bọc `@Transactional`, re-validate tồn kho realtime, tính lại giá/ship/voucher server-side, trừ kho & tạo payment transaction), `GET /api/v1/orders`, `GET /api/v1/orders/{id}` (kèm status timeline), `POST /api/v1/orders/{id}/cancel` (hoàn kho `@Transactional`), `POST /api/v1/orders/{id}/reorder`.
    - `GET /api/v1/orders/track` (tra cứu nhanh trạng thái đơn công khai bằng mã đơn + SĐT/email khớp).
    - `GET /api/v1/payments/{orderId}` (VietQR URL, VNPay URL, trạng thái, cấu hình sandbox), `POST /api/v1/payments/{orderId}/sandbox-confirm` (dev/sandbox).
    - `/api/v1/account/**` (profile, đổi mật khẩu, sổ địa chỉ CRUD, loyalty history & đổi điểm, notifications).
  - *Nghiệm thu*: `.\mvnw.cmd test` 100% PASS với integration test đặt hàng/hủy đơn/thanh toán/phân quyền/tra cứu.

- [x] **F3-2 [P0] — Auth UI Editorial (`/login`, `/register`, `/forgot-password`, `/reset-password`)** (`lint + tsc + build` PASS, E2E `:8081/:3001` login giữ giỏ hàng Guest -> User + logout + CAPTCHA flow)
  - Tạo `AuthProvider` toàn cục đồng bộ `/api/v1/auth/me`, tự merge mượt giỏ hàng Guest → phiên User sau khi đăng nhập, bảo vệ route cần đăng nhập với redirect thông minh `?next=...`.
  - Form đăng nhập/đăng ký chuẩn validation, tự hiện ô **CAPTCHA** (`/captcha/image`) khi server báo vượt ngưỡng đăng nhập sai, luồng quên/đặt lại mật khẩu rõ ràng.
  - *Nghiệm thu*: Frontend build + E2E đăng ký/đăng nhập/đăng xuất + giữ giỏ hàng sau login + reset DB sạch sau test.

- [x] **F3-3 [P0] — Checkout 3 Bước (`/checkout`)** (`lint + tsc + build` PASS, E2E COD + VietQR + voucher + saved address trên `:8081/:3001`, đã reset DB sạch)
  - Stepper 3 bước trực quan (`Giỏ hàng` → `Thông tin & Thanh toán` → `Hoàn tất`), chọn nhanh từ Sổ địa chỉ đã lưu.
  - Ô áp dụng **Voucher** gọi `/api/vouchers/validate` trực tiếp, tính động phí ship (`< 500.000đ`: `30.000đ`, `>= 500.000đ`: `0đ`), cảnh báo ngay nếu tồn kho vừa thay đổi.
  - Chọn phương thức thanh toán (`COD`, `VietQR`, `VNPay`), chống double-submit, điều hướng sang `/payment/[orderId]` hoặc `/account/orders/[id]`.
  - *Nghiệm thu*: E2E đặt đơn COD & VietQR trên `:8081/:3001`, xác nhận trừ kho & xóa giỏ hàng; reset DB sau test.

- [x] **F3-4 [P0] — Trang Thanh Toán, VNPay Return & In Biên Lai (`/payment/[orderId]`, `/payment/vnpay-return`)** (`lint + tsc + build` PASS, E2E QR động + polling + Sandbox Confirm + In biên lai + VNPay Return trên `:8081/:3001`, đã reset DB sạch)
  - Hiển thị mã **VietQR** động, nút sao chép số tài khoản/số tiền/nội dung CK 1 click, đồng hồ đếm ngược.
  - Auto-polling `/api/payments/{orderId}/status` thông minh (dừng khi đã thanh toán hoặc hủy), hỗ trợ nút Sandbox Confirm ở môi trường dev, xử lý trang kết quả trả về VNPay.
  - Nút **In biên lai / Hóa đơn (`window.print()` chuẩn `@media print`)** sau khi thanh toán/đặt hàng thành công.
  - *Nghiệm thu*: Frontend build + E2E flow VietQR + sandbox confirm → trạng thái đơn đổi sang Đã thanh toán; reset DB sau test.

---

## Round 4 — Customer Account Hub, Loyalty & Order Tracking

- [x] **F4-1 [P0] — Account Shell, Quản Lý Đơn Hàng, In Hóa Đơn & Tra Cứu Đơn (`/account/orders`, `/track-order`)** (`next typegen + lint + tsc + build` PASS 28 routes, E2E Reorder/Cancel/Timeline/Track-Order masking PII **0 console error**, đã reset DB sạch)
  - Layout tài khoản riêng (Sidebar Desktop + Tab ngang Mobile) cho các trang `/account/**`.
  - Trang danh sách đơn hàng lọc theo trạng thái (`Chờ xác nhận`, `Đang giao`, `Hoàn tất`, `Đã hủy`), phân trang.
  - Trang chi tiết đơn `/account/orders/[id]` với **Order Status Timeline** trực quan, nút hủy đơn (Confirm Dialog), nút **Mua lại (Reorder)** và nút **In hóa đơn (`@media print` sạch)**.
  - Trang công khai `/track-order` cho phép khách tra cứu nhanh tiến độ đơn hàng bằng mã đơn + SĐT/email.
  - *Nghiệm thu*: E2E xem đơn, hủy đơn hoàn kho, mua lại, tra cứu đơn; reset DB sau test.

- [x] **F4-2 [P1] — Hồ Sơ, Sổ Địa Chỉ & Điểm Thưởng Loyalty (`/account/profile`, `/account/addresses`, `/account/loyalty`)** (`mvnw test` **136/136 PASS**, `next typegen + lint + tsc + build` **0 error**, E2E chỉnh sửa profile/địa chỉ/đổi 500 điểm Loyalty + fix Mobile 390px overflow **0 console error**, đã reset DB sạch)
  - Cập nhật thông tin cá nhân & đổi mật khẩu (kèm kiểm tra độ mạnh mật khẩu).
  - CRUD sổ địa chỉ giao hàng, đặt địa chỉ mặc định dùng cho Checkout.
  - Trang Loyalty hiển thị điểm hiện tại, hạng thành viên (`Standard / Silver / Gold / VIP`), lịch sử tích/tiêu điểm và đổi điểm lấy voucher.
  - *Nghiệm thu*: Frontend build + E2E chỉnh sửa profile/địa chỉ/đổi điểm; reset DB sau test.

- [x] **F4-3 [P1] — Trung Tâm Thông Báo (`/account/notifications`) & Verified Reviews** *(Done: `GET /api/v1/account/reviews`, `NotificationBell` header dropdown + sync `unreadCount`, `/account/notifications` 2-tab Thông báo & Đánh giá của tôi, `VerifiedReviewDialog` trên đơn hoàn tất; `mvnw test` **136/136 PASS**, `lint+tsc+build` **0 error**, E2E `:8081/:3001` Desktop/Mobile Light/Dark PASS)*
  - Bell dropdown trên Header hiển thị số thông báo chưa đọc, xem nhanh & chuyển trang `/account/notifications`.
  - Đánh dấu đọc từng thông báo hoặc đọc tất cả (`/api/notifications/read-all`), quản lý đánh giá sau khi đơn hàng hoàn tất.
  - *Nghiệm thu*: Frontend build + E2E notification bell & mark-read.

---

## Round 5 — Admin Studio & Business Analytics Thực Chiến

- [x] **F5-1 [P0] — Backend Admin REST API v1 (`/api/v1/admin/**`)** *(Done: Flyway `V14__review_moderation.sql`, `StatsService` range series `7d|30d|12m`, 7 Admin v1 controllers `/dashboard`, `/products`, `/categories`, `/orders` + UTF-8 BOM `export.csv`, `/users`, `/vouchers`, `/reviews`, `V1ApiExceptionHandler` upload ProblemDetail + `SecurityConfig` RFC 7807 JSON; `mvnw test` **140/140 PASS**)*
  - Bảo vệ chặt bằng `ROLE_ADMIN` (trả `401`/`403` JSON chuẩn `ProblemDetail` cho caller không đủ quyền).
  - Endpoints:
    - `GET /dashboard?range=7d|30d|12m` (KPIs, chuỗi doanh thu, phân bổ trạng thái đơn, top sản phẩm, danh sách **Low-stock Alerts** tồn kho thấp) & `GET /orders/export.csv` (UTF-8 BOM + chống CSV formula injection).
    - CRUD `/products` (kèm upload ảnh & quản lý biến thể Size/Màu/SKU/Tồn kho) & CRUD `/categories`.
    - `/orders` (lọc/tìm kiếm/đổi trạng thái/hoàn kho), `/users` (khóa/mở khóa + invalidate session active), CRUD `/vouchers`, và `/reviews` (duyệt/ẩn đánh giá vi phạm).
  - *Nghiệm thu*: `.\mvnw.cmd test` 100% PASS gồm security test phân quyền USER vs ADMIN.

- [x] **F5-2 [P0] — Admin Shell & Dashboard (`/admin`)** *(Done: `StorefrontChrome` + `LenisController` `<Suspense>` tách biệt `/admin`, `AdminShell` sidebar thu gọn + Role Guard 403, `AdminDashboardView` `7d|30d|12m`, KPI `NumberTicker`, Recharts v3 Area + Donut, Low-stock Alerts, Urgent Orders + CSV export; `lint+tsc+build` **0 error**, E2E `:8081/:3001` Desktop/Mobile Light/Dark **0 console error** PASS)*
  - Admin layout tách biệt (Sidebar thu gọn được, Breadcrumb, Role Guard chuyển hướng an toàn nếu không phải `ADMIN`).
  - Bộ lọc khung thời gian (`7 ngày / 30 ngày / 12 tháng`), KPI Cards (`NumberTicker`), biểu đồ Doanh thu & Doughnut trạng thái đơn bằng `Recharts v3`, widget **Cảnh báo tồn kho thấp (Low-stock Alerts)** bấm mở thẳng sản phẩm, bảng đơn hàng cần xử lý gấp, nút Xuất CSV.
  - *Nghiệm thu*: Frontend build + E2E Admin Dashboard Desktop/Mobile, Light/Dark.

- [x] **F5-3 [P0] — Admin Quản Lý Sản Phẩm, Biến Thể & Danh Mục (`/admin/products`, `/admin/categories`)** *(Done: `AdminProductsView`, `AdminProductDrawer` basic + upload validation + color picker + variants + gallery, `AdminCategoriesView` + pagination + EmptyState; `typegen+lint+tsc+build` **0 error**, E2E `:8081/:3001` Desktop/Mobile Light/Dark PASS, đã reset DB sạch)*
  - Bảng sản phẩm có tìm kiếm, lọc danh mục, lọc tồn kho thấp, phân trang, bật/tắt trạng thái kinh doanh.
  - Modal/Drawer tạo & sửa sản phẩm kèm drag-drop upload ảnh preview và bảng chỉnh sửa nhanh biến thể (Size/Màu/SKU/Tồn kho/Giá).
  - CRUD danh mục với kiểm tra ràng buộc sản phẩm đang dùng.
  - *Nghiệm thu*: E2E tạo/sửa sản phẩm & danh mục trên `:8081/:3001`; reset DB sau test.

- [x] **F5-4 [P1] — Admin Đơn Hàng, Khách Hàng, Voucher & Đánh Giá (`/admin/orders`, `/admin/users`, `/admin/vouchers`, `/admin/reviews`)** *(Done: `AdminOrdersView` + packing slip `@media print` + CSV export, `AdminUsersView` lock/role Confirm Dialog, `AdminVouchersView` CRUD + toggle, `AdminReviewsView` filter + hide/show/delete; `typegen+lint+tsc+build` **0 error**, E2E `:8081/:3001` Desktop/Mobile Light/Dark PASS, đã reset DB sạch)*
  - Quản lý đơn hàng: lọc trạng thái, mở Drawer xem chi tiết, cập nhật trạng thái (`Xác nhận` → `Đang giao` → `Hoàn tất` / `Hủy hoàn kho`), nút **In phiếu giao hàng (`@media print`)**.
  - Quản lý khách hàng: tìm kiếm, khóa/mở khóa tài khoản (Confirm Dialog).
  - Quản lý Voucher: tạo/sửa/vô hiệu hóa mã giảm giá.
  - Quản lý Đánh giá (Review Moderation): xem, duyệt hoặc ẩn đánh giá spam/không phù hợp.
  - *Nghiệm thu*: E2E cập nhật trạng thái đơn, voucher & review; reset DB sau test.

---

## Round 6 — Production Hardening, SEO, Perf & Deploy

- [x] **F6-1 [P0] — SEO Động, JSON-LD & Bộ Trang Lỗi Thương Hiệu** *(Done: `next.config.ts` `authInterrupts`, `lib/seo.ts`, OG/Twitter/canonical root + `/products` + dynamic `generateMetadata` `/products/[id]`, JSON-LD `Organization`/`WebSite`/`Product`/`BreadcrumbList`, `robots.ts`, `sitemap.ts` dynamic products, `ErrorView` + `not-found.tsx`/`forbidden.tsx`/`error.tsx`/`global-error.tsx`; `typegen+lint+tsc+build` **0 error**, E2E `:8081/:3001` Light/Dark PASS)*
  - Triển khai `generateMetadata`, OpenGraph, Twitter Card và JSON-LD (`Organization`, `Product`, `BreadcrumbList`) cho `/`, `/products`, `/products/[id]`.
  - Tạo `sitemap.ts` (lấy sản phẩm động từ backend), `robots.ts` (chặn `/admin/**`, `/account/**`, `/checkout`, `/payment/**`).
  - Hoàn thiện bộ trang lỗi thương hiệu `not-found.tsx`, `error.tsx`, `global-error.tsx`, `forbidden.tsx` đồng bộ `DESIGN.md` với SVG editorial + CTA quay về an toàn.
  - *Nghiệm thu*: Frontend build + E2E kiểm tra `<title>`, meta OG, JSON-LD, `/sitemap.xml`, `/robots.txt`, `/404`.

- [x] **F6-2 [P1] — Frontend Test Suite, Dead-Link Sweep & Accessibility Audit**
  - Đã cài Vitest (`vitest@3.2.7`, `npm test`) với 6 test file (20 unit test PASS): `format`, `size-recommender`, `catalog-query`, `safe-redirect`, `seo`, `api-client`.
  - Quét Playwright 13 route công khai & 45 internal link: **0 dead link (`href="#"` / 404)**, **0 broken image**, `h1Count=1`, `mainCount=1`, `missingAlt=0`, `unlabeledButtons=[]`, **0 overflow** trên Desktop `1440×900` Light & Mobile `390×844` Dark.
  - Backend `140/140 PASS` & Frontend `npm test + typegen + lint + tsc + build` PASS 100%.

- [x] **F6-3 [P1] — Tối Ưu Hiệu Năng, Caching & Security Headers**
  - Áp dụng chuẩn Next.js 16 `"use cache"` / `cacheLife` / `cacheTag` / `revalidateTag(..., "max")` qua `src/lib/cached-catalog.ts` (với fallback TTL ngắn khi offline) cho `/` và `/products` (không waterfall via `Promise.all`).
  - Dynamic import (`next/dynamic` `ssr: false`) cho `CommandSearch`, `MiniCartDrawer`, `ShowroomMapPanel` (`maplibre-gl`), `AdminDashboardLoader` (`Recharts`) và `ProductQuickViewDialog`; ảnh `SimmenImage` có `sizes` & `priority` cho hero slide đầu.
  - Thêm `GET /api/health` kiểm tra kết nối `/actuator/health` (`200 OK`) & Security Headers (`X-Content-Type-Options`, `Referrer-Policy`, `X-Frame-Options`, `Permissions-Policy`, CSP tương thích MapLibre/VietQR/VNPay) trong `next.config.ts`.
  - *Nghiệm thu*: Frontend build 38 routes 0 error/0 warning, `/api/health` trả 200 (`backend: "UP"`), E2E `/`, `/products`, `/showrooms` & `/admin` (`Recharts` + `MapLibre`) 0 console/CSP error, 0 overflow.

- [x] **F6-4 [P1] — Docker Compose Fullstack & Tài Liệu Triển Khai**
  - Tạo `frontend/Dockerfile` multi-stage (`node:22-alpine`, `DOCKER_BUILD=1` -> `standalone` output tránh lỗi symlink Windows, user `nextjs`, `HEALTHCHECK` `/api/health`) & `frontend/.dockerignore`.
  - Tạo `docker-compose.yml` ở root chạy đồng bộ `sqlserver + backend + frontend` (kèm `healthcheck` và `depends_on: condition: service_healthy`, `mailhog` profile `dev`), `.env.example` chuẩn hóa tại root & `docs/DEPLOY_FULLSTACK.md`.
  - *Nghiệm thu*: Cấu trúc `docker-compose.yml` & `frontend/Dockerfile` hợp lệ (máy Windows hiện không cài sẵn `docker` CLI nên chưa chạy được `docker compose config`), Backend `140/140 PASS` & Frontend `Vitest 20/20 + lint + tsc + next build` PASS 100%.

---

## Round 7 — Đã Hoàn Tất (`F7-1`..`F7-4`)

Kết quả rà soát nhanh 7 trụ cột (`Luxury UI/UX`, `API Contract`, `Performance`, `Security`, `Resilience`, `Conversion & Admin DX`, `Production Readiness`) sau khi hoàn tất Round 6:
- **Điểm mạnh đã đạt**: 14 Flyway migration SQL Server, 140/140 Backend test PASS, 20/20 Frontend Vitest PASS, Dynamic Imports cho MapLibre/Recharts/modals, Next.js 16 `"use cache"` + `cacheLife` + `cacheTag`, 5 Security Headers + CSP, `GET /api/health`, bộ trang tin cậy & JSON-LD SEO đầy đủ.
- **Khoảng trống thực tế cần nâng cấp ở Round 7**:
  1. `revalidateCatalogCache()` đã có trong `cached-catalog.ts` nhưng chưa nối callback kích hoạt từ các thao tác sửa/xóa Admin (nhấn mạnh caching freshness tức thì).
  2. `SimmenImage` đang đặt `unoptimized` toàn cục; chưa có pipeline GitHub Actions CI (`.github/workflows` chưa tồn tại) hay script `test:e2e` cố định trong `frontend/package.json`.
  3. Root `docker-compose.yml` chưa kèm profile reverse proxy HTTPS (`Caddyfile` thống nhất `/api/*` -> `backend:8080`, `/*` -> `frontend:3000`).
  4. Thiếu các điểm chạm tăng tỉ lệ quay lại & chuyển đổi thực tế như "Sản phẩm vừa xem", "Nhắc khi có hàng", và đồng bộ hóa đơn in `@media print`.

- [x] **F7-1 [P0] — On-Demand Cache Revalidation & Next Image Optimization**
  - Thêm Route Handler bảo mật `/api/internal/revalidate` (xác thực quyền `ADMIN` qua cookie session chuyển tiếp tới `/api/v1/auth/me`) gọi `revalidateCatalogCache()`, và nối trigger sau các mutation Admin Sản phẩm / Danh mục / Voucher.
  - Gỡ `unoptimized` mặc định có điều kiện trên `SimmenImage` cho ảnh nội bộ/domain đã whitelist để Next.js tối ưu AVIF/WebP + kích thước responsive, giữ cơ chế fallback an toàn khi lỗi tải ảnh.
  - *Nghiệm thu*: Frontend `Vitest 21/21 + next typegen + lint + tsc + build (39 routes)` PASS; E2E `:8081/:3001` Desktop Light `/` & Mobile `390×844` Dark `/products` 0 console/image/overflow lỗi, `/_next/image` hoạt động, sửa sản phẩm #5 ở `/admin/products?edit=5` cập nhật tức thì trên `/products?q=Oxford`, `/api/internal/revalidate` trả `401` (anon) & `200` (admin).

- [x] **F7-2 [P1] — CI/CD GitHub Actions & Automated E2E Smoke Suite**
  - Tạo `.github/workflows/ci.yml` tự động chạy Backend Maven test/compile, Frontend `npm test + lint + tsc + build`, và kiểm tra `docker compose config` trên mọi push/PR.
  - Chuẩn hóa bộ Playwright smoke suite (`npm run test:e2e` trong `frontend/package.json`) phủ các luồng cốt lõi: guest -> cart -> checkout, merge giỏ khi đăng nhập, tìm kiếm `⌘K`, và Admin CRUD.
  - *Nghiệm thu*: `.github/workflows/ci.yml` (`backend-compile`, `frontend-ci`, `docker-validate`) hợp lệ; Frontend `Vitest 21/21 + next typegen + lint + tsc + build` PASS; `E2E_BASE_URL=http://localhost:3001 npm run test:e2e` chạy qua 5 nhóm kịch bản (Health + 8 SSR routes, Catalog/Search, Guest Cart -> Register/Login Merge -> COD Order -> Track -> Cancel, Anonymous 401 guard, Admin CRUD + `/api/internal/revalidate`) PASS 100%.

- [x] **F7-3 [P1] — Production TLS Reverse Proxy & Structured Observability**
  - Bổ sung `deploy/Caddyfile` tại root và profile `prod-tls` trong `docker-compose.yml` điều phối HTTPS tự động (routing `/api/*`, `/uploads/*`, `/images_simmen/*` về `backend:8080` và traffic web về `frontend:3000`).
  - Chuẩn hóa structured logging + Request ID MDC trên Spring Boot profile `prod` và mở rộng `/api/health` kiểm tra latency/trạng thái readiness rõ ràng.
  - *Nghiệm thu*: Backend `143/143 PASS` (thêm 3 test `RequestCorrelationFilterTest`); Frontend `Vitest 21/21 + next typegen + lint + tsc + build` PASS; kiểm chứng live `:8081/:3001` `/api/health?strict=true` trả `200` kèm `checks.backend.latencyMs`, `uptimeSeconds`, và echo `X-Request-Id` trên cả Frontend & Backend.

- [x] **F7-4 [P1] — Conversion & Retention Polish (Recently Viewed, Stock Notify & Print Invoice)**
  - Bổ sung dải "Thiết kế vừa xem" (`localStorage` synced an toàn SSR/CSR) trên trang chi tiết sản phẩm & giỏ hàng.
  - Thêm trạng thái UX "Thông báo khi có size" cho biến thể hết hàng (lưu danh sách quan tâm / API thông báo nhẹ) và rà soát đồng nhất mẫu hóa đơn in `@media print` cho cả Khách hàng & Admin.
  - *Nghiệm thu*: Backend `145/145 PASS` (`V15__stock_alerts.sql` + `V1StockAlertApiTest`), Frontend `Vitest 23/23 + next typegen + lint + tsc + build` PASS; E2E `:8081/:3001` Desktop Light (`/products/5` -> `/products/24`, stock-alert `201` + `200` idempotent) & Mobile `390×844` Dark (`/cart` sau khi sửa `getCachedProductCatalog` + `useMounted` hydration guard) đạt 0 console/hydration/image/overflow lỗi.

---

## Round 8 — Đã Hoàn Tất (`F8-1`..`F8-4`)

Kết quả rà soát 7 trụ cột sau Round 7 (`F7-1`..`F7-4`):
- **Điểm mạnh đã đạt**: `V15__stock_alerts.sql` + API `POST /api/v1/products/{id}/stock-alerts`, `145/145` Backend test PASS, `23/23` Frontend Vitest PASS, Caddy TLS reverse proxy + `X-Request-Id` observability, CI workflow `.github/workflows/ci.yml`, `next/image` AVIF/WebP + `/cart` hydration/prerender sạch.
- **Khoảng trống thực tế xử lý ở Round 8**:
  1. `products/[id]/page.tsx` & `vouchers/page.tsx` vẫn dùng `serverApiGet` (`no-store`) thay vì Next 16 `"use cache"` (`cached-catalog.ts`), làm bỏ lỡ deduplicate metadata/page fetch & `revalidateCatalogCache()`.
  2. `wishlist-view.tsx` còn import tĩnh `ProductQuickViewDialog` và thiếu `useMounted()` hydration guard; `/api/v1/products/*/stock-alerts` đã có bảng `StockAlerts` nhưng Admin chưa có API/UI xem nhu cầu chờ hàng & gửi thông báo khi restock.
  3. Cần mở rộng `e2e-smoke.mjs` & quét Playwright toàn site (Desktop Light + Mobile Dark) phủ các route mới và luồng Stock Alert end-to-end.

- [x] **F8-1 [P0] — Next 16 `"use cache"` Full Catalog Coverage & Wishlist Hydration Cleanliness**
  - Mở rộng `cached-catalog.ts` thêm `getCachedPublicVouchers()` (`CATALOG_TAGS.vouchers`) & `getCachedProductDetail(productId, reviewSize)` (`CATALOG_TAGS.products` + tag riêng theo sản phẩm), cập nhật `revalidateCatalogCache()`, chuyển `vouchers/page.tsx` và `products/[id]/page.tsx` sang `"use cache"`.
  - Sửa `wishlist-view.tsx`: bổ sung `useMounted()` hydration guard trước `if (loadingSession)` và chuyển `ProductQuickViewDialog` sang `next/dynamic(..., { ssr: false })`.
  - *Nghiệm thu*: Frontend `Vitest 23/23 + next typegen + lint + tsc + build` PASS (39 routes, `/vouchers` & `/products/[id]` chuyển sang `Partial Prerender` dùng `"use cache"`); E2E `:8081/:3001` Desktop Light & Mobile `390×844` Dark (`/vouchers`, `/wishlist`, `/products/5`) đạt 0 console/hydration/overflow lỗi.

- [x] **F8-2 [P1] — Admin Stock Alerts Dashboard & Restock Dispatch Loop**
  - Backend: mở rộng `StockAlertRepository`, `StockAlertService`, `EmailService` (HTML email báo có hàng thoát XSS an toàn), và thêm `V1AdminStockAlertController` (`GET /api/v1/admin/stock-alerts`, `POST /api/v1/admin/stock-alerts/products/{productId}/notify` đánh dấu `NOTIFIED` + gửi email bất đồng bộ khi `MAIL_ENABLED=true`) kèm `V1AdminStockAlertApiTest`.
  - Frontend: bổ sung khối "Yêu cầu chờ báo có hàng" (lọc PENDING/NOTIFIED, nút "Báo có hàng & hoàn tất") trên `/admin/products` (hoặc `/admin`) đồng bộ TypeScript DTOs.
  - *Nghiệm thu*: Backend `146/146 PASS` (`V1AdminStockAlertApiTest` kiểm chứng 401/403/200 + idempotency); Frontend `Vitest 23/23 + next typegen + lint + tsc + build` PASS; E2E `:8081/:3001` Desktop Light & Mobile `390×844` Dark (`/admin/products` -> click "Báo có hàng & hoàn tất" -> chuyển tab "Đã báo") đạt 0 console/overflow/image lỗi.

- [x] **F8-3 [P1] — Storefront Checkout & Error Recovery Hardening**
  - Nâng cấp resilience ở `wishlist-view.tsx`, `orders-list-view.tsx`, `notifications-view.tsx` & `checkout-view.tsx`: bổ sung nút "Thử lại" rõ ràng khi fetch lỗi, guard double-click nút voucher/checkout, và thêm Vitest test cho helper cache tag & invoice/alert formatting.
  - *Nghiệm thu*: Frontend `Vitest 25/25 (8 files) + next typegen + lint + tsc + build` PASS; E2E `:8081/:3001` Desktop Light (`/track-order`) & Mobile `390×844` Dark (`/account/orders`) đạt 0 console/hydration/overflow lỗi.

- [x] **F8-4 [P1] — Full-Site Automated E2E Expansion & Production Audit Sweep**
  - Mở rộng `frontend/scripts/e2e-smoke.mjs` (`npm run test:e2e`) kiểm tra thêm `/api/health?strict=true` + `X-Request-Id`, `POST /api/v1/products/{id}/stock-alerts` (201 + 200 idempotent), Admin `/api/v1/admin/stock-alerts` + notify dispatch, và SSR `/wishlist`, `/products/{id}`.
  - Chạy trọn bộ `mvnw test`, `npm test + lint + tsc + build`, `npm run test:e2e`, và Playwright Desktop `1440×900` Light / Mobile `390×844` Dark quét sạch 0 console/hydration/image/overflow lỗi.
  - *Nghiệm thu*: Backend `146/146 PASS`; Frontend `Vitest 25/25 + next typegen + lint + tsc + build (39 routes)` PASS; `npm run test:e2e` PASS **6/6 suite**; Playwright `/` Desktop Light & `/showrooms` Mobile `390×844` Dark đạt 0 console/overflow/image lỗi; đã tắt `:8081/:3001` & reset DB sạch (`SIMMEN_DB.sql`).

---

## Round 9 — Đã Hoàn Tất (`F9-1`..`F9-4`)

Kết quả rà soát 7 trụ cột (`Luxury UI/UX`, `API Contract`, `Performance`, `Security`, `Resilience`, `Conversion & Admin DX`, `Production Readiness`) + kiểm tra `D:\SIMMAN\Lỗi giao diện` *(chỉ gồm 18 ảnh chụp ngày 12/8/2026 từ giao diện Thymeleaf `:8080` cũ, không có ảnh lỗi mới; 0 dead link `href="#"`)*:
- **Điểm mạnh đã đạt**: Hoàn tất Round 7 & Round 8 (`23f2989`), `146/146` Backend tests PASS, `25/25` Frontend Vitest PASS, Next 16 `"use cache"` phủ toàn bộ trang catalog công khai (`/`, `/products`, `/products/[id]`, `/vouchers`, `/cart`), Caddy TLS + `X-Request-Id` observability, CI GitHub Actions & `npm run test:e2e` 6/6 suite PASS.
- **Khoảng trống thực tế đề xuất nâng cấp ở Round 9**:
  1. **API Contract (`AGENTS.md` §2)**: Frontend vẫn còn 9 điểm gọi endpoint `/api/**` cũ (`cart`, `cart/add`, `cart/update`, `cart/remove`, `vouchers/validate`, `products/suggest`, `products/{id}/quick-view`, `payments/{orderId}/status`) thay vì chuẩn `/api/v1/**`.
  2. **Performance & Image Fallback**: 14 vị trí Account & Admin còn dùng thẻ `<img>` thô thay vì `SimmenImage` (chưa hưởng tối ưu AVIF/WebP & fallback ảnh lỗi thống nhất; giữ `<img>` cho CAPTCHA & VietQR).
  3. **Conversion & Admin DX**: `AdminDashboardDto` & `/admin` chưa hiển thị KPI số lượng yêu cầu chờ báo có hàng (`pendingStockAlertCount`), và khi Admin bấm "Báo có hàng & hoàn tất" chưa gửi thông báo in-app (`NotificationService`) cho thành viên đã đăng nhập.
  4. **Production Launch Readiness**: Thiếu `manifest.ts` (PWA/brand icons), `opengraph-image.tsx` (ảnh chia sẻ MXH chuẩn Quiet Luxury), `sitemap.ts` mới fetch 1 trang `pageSize=100` thay vì duyệt hết phân trang, và root monorepo chưa có `README.md`.

- [x] **F9-1 [P0] — Chuyển Đổi 100% Frontend Sang REST `/api/v1/**`** *(Done: `V1CartController` `/api/v1/cart/**`, `/api/v1/products/suggest`, `/api/v1/products/{id}/quick-view`, `/api/v1/vouchers/validate`, `/api/v1/payments/{orderId}/status`, `SecurityConfig` + `V1StorefrontMigrationApiTest`, chuyển 100% frontend + `e2e-smoke.mjs` sang `/api/v1/**`; `mvnw test` **149/149 PASS**, Frontend `Vitest 25/25 + typegen + lint + tsc + build` **0 error**, `npm run test:e2e` **6/6 PASS**, Browser Desktop Light & Mobile Dark **0 console/legacy-API/overflow/broken-image**, đã tắt `:8081/:3001` & reset DB sạch)*
  - Backend: bổ sung bộ controller/endpoint chuẩn `/api/v1/cart/**`, `/api/v1/vouchers/validate`, `/api/v1/products/suggest`, `/api/v1/products/{id}/quick-view`, `/api/v1/payments/{orderId}/status` (bọc `ApiResponse<T>` + `ProblemDetail`, giữ nguyên `/api/**` cũ để tương thích ngược) kèm integration test.
  - Frontend: chuyển `storefront-provider.tsx`, `checkout-view.tsx`, `command-search.tsx`, `quick-view-dialog.tsx`, `payment-view.tsx` và `frontend/scripts/e2e-smoke.mjs` sang `/api/v1/**` đồng bộ TypeScript DTOs.
  - *Nghiệm thu*: Backend `mvnw test` 100% PASS, Frontend Gate PASS, `npm run test:e2e` PASS 100% không gọi endpoint `/api/**` cũ.

- [x] **F9-2 [P1] — Chuẩn Hóa 14 Thẻ `<img>` Thô Sang `SimmenImage` & Visual Fallback** *(Done: hỗ trợ `blob:` trong `format.ts` + `format.test.ts`, chuẩn hóa 14 thẻ `<img>` ở Account/Checkout/Track/Admin sang `SimmenImage` tối ưu AVIF/WebP + fallback, chỉ giữ `<img>` cho CAPTCHA & VietQR; Frontend `Vitest 25/25 + typegen + lint + tsc + build` **0 error**, Browser E2E `:8081/:3001` Desktop Light & Mobile Dark **0 broken-image/console/overflow**, đã tắt `:8081/:3001`)*
  - Chuyển toàn bộ ảnh sản phẩm/avatar tại Account (`notifications-view.tsx`, `order-detail-view.tsx`, `verified-review-dialog.tsx`), Tracking (`track-order-view.tsx`) và Admin (`admin-categories-view.tsx`, `admin-dashboard-view.tsx`, `admin-orders-view.tsx`, `admin-product-drawer.tsx`, `admin-products-view.tsx`, `admin-reviews-view.tsx`) sang `SimmenImage` (giữ `<img>` cho CAPTCHA trong `login-form.tsx` và VietQR động trong `checkout-view.tsx`/`payment-view.tsx`).
  - *Nghiệm thu*: Frontend `Vitest + lint + tsc + build` PASS, E2E `:8081/:3001` Desktop Light & Mobile `390×844` Dark (`/account/orders`, `/admin`, `/admin/products`, `/admin/reviews`, `/track-order`) 0 broken image, 0 console/overflow lỗi.

- [x] **F9-3 [P1] — Admin Operations Intelligence & In-App Restock Notification** *(Done: `StockAlertService.countPendingAlerts` + gửi thông báo `Notification.TYPE_PROMO` khi restock cho user đăng nhập, `pendingStockAlertCount` trong `AdminDashboardDto` & `V1AdminDashboardController`, dải KPI `/admin` -> `/admin/products#stock-alerts`; Backend `150/150 PASS`, Frontend `Vitest 25/25 + typegen + lint + tsc + build` **0 error**, E2E `:8081/:3001` Desktop Light & Mobile Dark `0 -> 1 -> 0` + chuông thông báo thành viên PASS, đã tắt `:8081/:3001` & reset DB sạch)*
  - Backend: bổ sung `pendingStockAlertCount` vào `AdminDashboardDto` & `V1AdminDashboardController`; mở rộng `StockAlertService.notifyPendingAlertsForProduct()` tạo thêm thông báo in-app qua `NotificationService` cho các `StockAlert` có `userId != null` kèm test unit/API.
  - Frontend: hiển thị badge/thẻ KPI "Chờ báo có hàng" trên `/admin` (`admin-dashboard-view.tsx`) liên kết tới `/admin/products` và đồng bộ `AdminDashboardDto` trong `types/admin.ts`.
  - *Nghiệm thu*: Backend `mvnw test` 100% PASS, Frontend Gate PASS, E2E `/admin` & chuông thông báo thành viên hoạt động trơn tru trên Desktop/Mobile Light/Dark.

- [x] **F9-4 [P1] — Production Launch Polish (`manifest.ts`, `opengraph-image.tsx`, Paginated `sitemap.ts` & Root `README.md`)** *(Done: `manifest.ts` `#b8924a`/`#0b0d11`, `opengraph-image.tsx` 1200×630 Quiet Luxury + gỡ `images` mặc định ở `layout.tsx`, `sitemap.ts` phân trang `pageSize=48`, viết `README.md` monorepo; Frontend `Vitest 25/25 + typegen + lint + tsc + build` **0 error (41 routes)**, `/manifest.webmanifest` `200`, `/opengraph-image` `200`, `/sitemap.xml` `200` đủ 24 sản phẩm, Browser Desktop Light & Mobile Dark **0 lỗi**, đã tắt `:8081/:3001`)*
  - Bổ sung `frontend/src/app/manifest.ts` (SIMMEN brand theme `#b9975b` / `#0f1014`), `frontend/src/app/opengraph-image.tsx` (OG image editorial chuẩn Quiet Luxury), nâng cấp `frontend/src/app/sitemap.ts` duyệt đầy đủ toàn bộ trang sản phẩm, và viết `README.md` ngắn gọn chuẩn thực tế tại root monorepo.
  - *Nghiệm thu*: Frontend Gate PASS 100%, kiểm tra trực tiếp `/manifest.webmanifest`, `/opengraph-image`, `/sitemap.xml` trên `:3001` trả HTTP `200` hợp lệ, 0 lỗi console/build.

---

## Round 10 — Đã Hoàn Tất (`F10-1`..`F10-3`)

Kết quả rà soát 7 trụ cột sau Round 9 (`F9-1`..`F9-4`):
- **Điểm mạnh đã đạt**: 100% frontend dùng `/api/v1/**`, `150/150` Backend tests PASS, `25/25` Frontend Vitest PASS, `SimmenImage` đồng bộ toàn hệ thống, `manifest.ts` + `opengraph-image.tsx` + paginated `sitemap.ts` + `README.md` hoàn chỉnh.
- **Khoảng trống thực tế xử lý ở Round 10**:
  1. **Conversion UX (`product-detail-client.tsx`, `quick-view-dialog.tsx`)**: Nút size hết hàng đang bị `disabled`, khiến khách không thể bấm chọn riêng 1 size hết hàng để mở form `"Thông báo khi có size"` khi các size khác còn hàng.
  2. **Mobile 390px & Admin Drawer Ergonomics**: Thanh tìm kiếm `/admin/products` trên `390px` bị ép chật cạnh select danh mục; `#catalog-sort` trên mobile căn dọc hơi sát viền; nút `"Lưu"` biến thể cuối trong `AdminProductDrawer` dễ bị toast góc dưới che thoáng qua.
  3. **Brand Icons & SEO Hygiene**: Thiếu `icon.tsx` / `apple-icon.tsx` mang monogram SIMMEN; `frontend/public/` còn 5 file SVG mặc định của Next.js starter (`file.svg`, `globe.svg`, `next.svg`, `vercel.svg`, `window.svg`); `buildOrganizationJsonLd()` còn placeholder `sameAs` gốc Facebook/Instagram.
  4. **E2E Regression Coverage**: `e2e-smoke.mjs` chưa tự động kiểm tra `/manifest.webmanifest`, `/opengraph-image`, `/icon`, `/apple-icon`, `/sitemap.xml` và luồng in-app restock notification cho thành viên.

- [x] **F10-1 [P0] — Per-Variant Out-of-Stock Selection & Mobile 390px Ergonomics Polish** *(Done: mở khóa click size hết hàng trên PDP `product-detail-client.tsx` & `quick-view-dialog.tsx` với viền nét đứt/gạch ngang + form Stock Alert theo size; chỉnh responsive bộ lọc `/admin/products` trên `390px`, căn giữa dọc `<select>` dùng `py-2 leading-normal` trên `/products` & `/admin/products`, và thêm `pb-20` cho `AdminProductDrawer`; Frontend `Vitest 25/25 + typegen + lint + tsc + build` **0 error**, E2E `:8081/:3001` Desktop Light & Mobile `390×844` Dark PASS, đã tắt `:8081/:3001` & reset DB sạch)*
  - Cho phép bấm chọn size hết hàng trên PDP (`product-detail-client.tsx`) & Quick View (`quick-view-dialog.tsx`) với trạng thái trực quan (viền nét đứt, gạch ngang nhẹ, giữ nút Thêm giỏ bị khóa và tự hiện form `"Thông báo khi có size"` trên PDP).
  - Tinh chỉnh responsive thanh lọc `/admin/products` trên `390px`, căn dọc `#catalog-sort` ở `/products`, và thêm `pb-20` cho `AdminProductDrawer`.
  - *Nghiệm thu*: Frontend Gate PASS; E2E `:8081/:3001` set 1 size về `0` (các size khác còn hàng) -> chọn được size hết để hiện form Stock Alert & quay lại size còn hàng; Mobile `390×844` Dark 0 overflow/console lỗi; reset DB sạch.

- [x] **F10-2 [P1] — Brand App Icons (`icon.tsx`, `apple-icon.tsx`), Starter Asset Cleanup & SEO Schema Polish** *(Done: `icon.tsx` 32×32 + `apple-icon.tsx` 180×180 `#0b0d11`/`#b8924a`, cập nhật `manifest.ts`, xóa 5 SVG starter thừa trong `frontend/public/`, bỏ `sameAs` giả trong `buildOrganizationJsonLd()` + test `seo.test.ts`; Frontend `Vitest 26/26 + typegen + lint + tsc + build` **0 error (43 routes)**, `/icon` `200` + `/apple-icon` `200`, Browser Desktop Light & Mobile Dark **0 lỗi**, đã tắt `:8081/:3001`)*
  - Thêm `frontend/src/app/icon.tsx` (`32×32`) & `frontend/src/app/apple-icon.tsx` (`180×180`) theo gu Quiet Luxury (`#0b0d11` + `#b8924a`), cập nhật `manifest.ts`, dọn 5 file SVG starter thừa trong `frontend/public/`, và dùng env cho `sameAs` trong `buildOrganizationJsonLd()` kèm test `seo.test.ts`.
  - *Nghiệm thu*: Frontend Gate PASS (build lộ rõ `/icon` & `/apple-icon`); E2E `:8081/:3001` kiểm tra HTTP `200`, `<link rel="icon">` / `<link rel="apple-touch-icon">` & Desktop Light / Mobile Dark 0 lỗi.

- [x] **F10-3 [P1] — Round 9–10 Automated E2E Smoke Coverage & Final Production Audit Sweep** *(Done: mở rộng `e2e-smoke.mjs` kiểm tra `/manifest.webmanifest`, `/opengraph-image`, `/icon`, `/apple-icon`, `/sitemap.xml` & luồng member stock-alert -> Admin `pendingStockAlertCount` -> notify -> member `PROMO` notification; Backend `150/150 PASS`, Frontend `Vitest 26/26 + typegen + lint + tsc + build` **0 error (43 routes)**, `npm run test:e2e` **7/7 suite PASS**, Browser Desktop Light & Mobile Dark **0 lỗi**, đã tắt `:8081/:3001` & reset DB sạch)*
  - Mở rộng `frontend/scripts/e2e-smoke.mjs` phủ SEO assets (`/manifest.webmanifest`, `/opengraph-image`, `/icon`, `/apple-icon`, `/sitemap.xml`) và luồng member stock-alert -> admin dashboard `pendingStockAlertCount` -> notify -> member `/api/v1/account/notifications`.
  - Chạy trọn bộ Backend `mvnw test`, Frontend `Vitest + typegen + lint + tsc + build`, `npm run test:e2e`, quét Browser Desktop Light & Mobile Dark, tắt sạch `:8081/:3001` và reset DB `SIMMEN_DB.sql`.

---

## Round 11 — Đã Hoàn Tất (`F11-1`..`F11-4`)

Kết quả rà soát 7 trụ cột sau Round 10 (`F10-1`..`F10-3`):
- **Điểm mạnh đã đạt**: `150/150` Backend test PASS, `26/26` Frontend Vitest PASS, `43` Next.js routes, `7/7` `e2e-smoke.mjs` suite PASS, per-variant OOS selection & brand app icons hoàn chỉnh.
- **Khoảng trống thực tế xử lý ở Round 11**:
  1. **Security & API Contract (`SecurityConfig.java`)**: `SessionInformationExpiredStrategy` vẫn đang `sendRedirect("/login?error=...")` ngay cả khi request gọi `/api/**`, làm `api-client.ts` nhận 302 HTML thay vì `401 ProblemDetail` khi Admin khóa tài khoản hoặc hết phiên đồng thời.
  2. **Cart Lifecycle (`V1CartController` + `/cart`)**: Backend đã có `CartService.clear(session)` nhưng `/api/v1/cart/clear` & nút "Xóa tất cả" (kèm Confirm Dialog) trên `/cart` chưa được mở.
  3. **Admin DX & Accessibility**: 3 thẻ `<select>` còn lại ở Admin (`admin-product-drawer.tsx`, `admin-reviews-view.tsx`, `admin-vouchers-view.tsx`) vẫn giữ chiều cao cố định `h-9`/`h-8` dễ lệch chữ trên Windows Chromium; Storefront thiếu link WCAG `"Chuyển đến nội dung chính"` (`#main-content`) và thiếu `loading.tsx` skeleton cho `/products/[id]` & `/vouchers`.
  4. **E2E Regression Coverage**: `e2e-smoke.mjs` cần kiểm chứng thêm `POST /api/v1/cart/clear` trong luồng giỏ hàng.

- [x] **F11-1 [P0] — Backend API Expired/Locked Session JSON `ProblemDetail`** *(Done: cập nhật `SessionInformationExpiredStrategy` trong `SecurityConfig.java` trả HTTP `401` `application/problem+json` (`SESSION_EXPIRED` / `ACCOUNT_LOCKED`) cho `/api/**` + test `V1AuthApiTest`; `mvnw test` **151/151 PASS**)*
  - Cập nhật `SessionInformationExpiredStrategy` trong `SecurityConfig.java` trả về HTTP `401` `application/problem+json` (`SESSION_EXPIRED` / `ACCOUNT_LOCKED`) cho mọi request `/api/**`, giữ redirect `/login?error=...` cho trang web thường.
  - Bổ sung integration test trong `V1AuthApiTest.java` kiểm chứng cả `SESSION_EXPIRED` (user active hết phiên) và `ACCOUNT_LOCKED` (user bị khóa).
  - *Nghiệm thu*: Backend `.\mvnw.cmd test` 100% PASS.

- [x] **F11-2 [P0] — Full Cart Lifecycle: `POST /api/v1/cart/clear` & Confirm Clear Cart Dialog** *(Done: thêm `POST /api/v1/cart/clear` trong `V1CartController.java` + `SecurityConfig.java` + test `V1StorefrontMigrationApiTest`, `clearCart()` Optimistic UI trong `storefront-provider.tsx` & nút "Xóa tất cả" kèm Confirm `<Dialog>` trên `cart-page-view.tsx`; Backend `151/151 PASS`, Frontend `26/26 + build` **0 error**, Browser E2E Desktop Light & Mobile Dark **0 lỗi**, đã tắt `:8081/:3001`)*
  - Backend: thêm `@PostMapping("/clear")` trong `V1CartController.java` + mở `permitAll()` trong `SecurityConfig.java` (vẫn bắt buộc CSRF) + test trong `V1StorefrontMigrationApiTest.java`.
  - Frontend: bổ sung `clearCart()` (Optimistic UI + rollback) trong `storefront-provider.tsx` và nút `"Xóa tất cả"` kèm Confirm `<Dialog>` trên `/cart` (`cart-page-view.tsx`).
  - *Nghiệm thu*: Backend & Frontend Gate PASS; Browser E2E `:8081/:3001` Desktop Light & Mobile Dark hủy rồi xác nhận xóa sạch giỏ hàng 0 lỗi.

- [x] **F11-3 [P1] — Remaining Admin `<select>` Vertical Alignment, WCAG Skip-to-Content & Editorial Route Skeletons** *(Done: sửa `<select>` ở `admin-product-drawer.tsx`, `admin-reviews-view.tsx`, `admin-vouchers-view.tsx` sang `py-2 leading-normal` / `py-1.5 leading-normal`; thêm WCAG skip link `"Chuyển đến nội dung chính"` tới `#main-content` ở `storefront-chrome.tsx` & `id="main-content"` ở `admin-shell.tsx`; thêm `loading.tsx` cho `/products/[id]` & `/vouchers`. Frontend `26/26 + lint + tsc + build` **0 error (43 routes)**; Browser E2E Desktop Light & Mobile Dark **0 lỗi**, đã tắt `:8081/:3001`)*
  - Sửa 3 `<select>` ở `admin-product-drawer.tsx`, `admin-reviews-view.tsx`, `admin-vouchers-view.tsx` sang `py-2 leading-normal` / `py-1.5 leading-normal`.
  - Thêm WCAG skip link (`#main-content`) ở `storefront-chrome.tsx` + `id="main-content"` ở `admin-shell.tsx`, và tạo `loading.tsx` cho `/products/[id]` & `/vouchers`.
  - *Nghiệm thu*: Frontend Gate PASS; Browser E2E `:8081/:3001` kiểm tra Tab skip link, `<select>` Admin, Desktop Light & Mobile Dark 0 lỗi.

- [x] **F11-4 [P1] — Round 11 Automated E2E Smoke Coverage & Final Regression Sweep** *(Done: mở rộng `e2e-smoke.mjs` kiểm chứng `POST /api/v1/cart/clear` -> re-add -> merge; Backend `mvnw test` **151/151 PASS**, Frontend `Vitest 26/26 + typegen + lint + tsc + build` **0 error (43 routes)**, `npm run test:e2e` **7/7 suite PASS**, Browser Desktop Light & Mobile Dark (`/` & `/cart`) **0 lỗi**, đã tắt `:8081/:3001` & reset DB `SIMMEN_DB.sql` + `SimmenDbConnectionTest` **2/2 PASS**)*
  - Mở rộng `frontend/scripts/e2e-smoke.mjs` kiểm tra `POST /api/v1/cart/clear`, chạy trọn bộ `mvnw test`, Frontend Gate, `npm run test:e2e`, quét Browser Desktop Light & Mobile Dark, tắt sạch `:8081/:3001` và reset DB `SIMMEN_DB.sql`.

---

## Round 12 — Đã Hoàn Tất (`F12-1`..`F12-4`)

Kết quả rà soát 7 trụ cột sau Round 11 (`F11-1`..`F11-4`):
- **Điểm mạnh đã đạt**: `151/151` Backend test PASS, `26/26` Frontend Vitest PASS, `43` Next.js routes, `7/7` `e2e-smoke.mjs` suite PASS, RFC 7807 `401` cho `/api/**` khi hết phiên/khóa tài khoản, full cart clear lifecycle & WCAG skip link.
- **Khoảng trống thực tế xử lý ở Round 12**:
  1. **Resilience & Security Contract (`api-client.ts` + `storefront-provider.tsx` + `login-form.tsx`)**: Backend đã trả `401 SESSION_EXPIRED` / `ACCOUNT_LOCKED`, nhưng frontend chưa xóa cache CSRF/session toàn cục, chưa điều hướng tự động từ route bảo vệ về `/login?error=...`, và `/login` chưa hiển thị banner cảnh báo theo query `?error=expired|locked`.
  2. **E-commerce Conversion (`/checkout?voucher=CODE`)**: Trang `/vouchers` dẫn sang `/checkout?voucher=...` và `checkout-view.tsx` mới điền sẵn text input chứ chưa tự động gọi `/api/v1/vouchers/validate` để áp dụng mã ngay khi đủ điều kiện.
  3. **Admin DX & Security (`V1AdminOrderController` + `RateLimitFilter` + `admin-product-drawer`)**: `GET /api/v1/admin/orders/export.csv` mới lọc theo `status` mà chưa lọc theo `q`; `GET /api/v1/orders/track` chưa vào bucket `"AUTH"` chống brute-force; `<select>` Danh mục trong product drawer cần hàng riêng rộng rãi hơn.
  4. **E2E Regression Coverage**: Mở rộng `e2e-smoke.mjs` kiểm chứng `/login?error=...` và CSV export lọc `?q=`.

- [x] **F12-1 [P0] — Global 401 `SESSION_EXPIRED` / `ACCOUNT_LOCKED` Frontend Recovery & `/login?error=` Banners** *(Done: thêm `onSessionInvalidated` + `clearCsrfCache()` on `401` trong `api-client.ts` + 2 unit test `api-client.test.ts`; listener trong `storefront-provider.tsx` xóa auth state, dedupe toast 3s & redirect `/account`, `/admin`, `/checkout` sang `/login?error=expired|locked`; banner cảnh báo ở `login-form.tsx`. Frontend `Vitest 28/28 + typegen + lint + tsc + build` **0 error (43 routes)**; Browser `/login?error=expired|locked` Desktop Light & Mobile Dark **0 lỗi**, đã tắt `:8081/:3001`)*
  - Bổ sung event bus `onSessionInvalidated` + `clearCsrfCache()` khi gặp `401` trong `api-client.ts` kèm unit test `api-client.test.ts`.
  - Đăng ký listener ở `storefront-provider.tsx` (dedupe 3s, xóa auth state, toast & redirect route `/account`, `/admin`, `/checkout` về `/login?error=expired|locked&next=...`) và hiển thị banner trên `login-form.tsx`.
  - *Nghiệm thu*: Frontend Gate PASS (Vitest 28/28 + build); Browser E2E `:8081/:3001` kiểm tra `/login?error=expired` & `/login?error=locked` trên Desktop Light & Mobile Dark 0 lỗi.

- [x] **F12-2 [P0] — Checkout Voucher Deep-Link Auto-Apply (`/checkout?voucher=CODE`) & Resilience** *(Done: thêm `useEffect` StrictMode-safe trong `checkout-view.tsx` tự động gọi `/api/v1/vouchers/validate` & áp dụng mã khi đi từ `/vouchers?` hoặc `?voucher=CODE`, kèm sửa `flex-wrap` stepper & `min-w-0` grid để mobile `390px` 0 overflow. Frontend `Vitest 28/28 + typegen + lint + tsc + build` **0 error (43 routes)**; Browser `/vouchers` -> `"Dùng ngay"` -> `/checkout?voucher=CHAOBAN` (`918.000₫` -> `888.000₫`) Desktop Light & Mobile `390×844` Dark **0 lỗi**, đã tắt `:8081/:3001`)*
  - Tự động gọi `/api/v1/vouchers/validate` trong `checkout-view.tsx` khi đi từ `/vouchers` hoặc notification `?voucher=CODE`, tự áp giảm giá hoặc báo lý do nếu chưa đạt mức tối thiểu.
  - *Nghiệm thu*: Frontend Gate PASS; Browser E2E `:8081/:3001` đăng nhập `thuyen`, thêm hàng vào giỏ -> `/vouchers` bấm `"Dùng ngay"` -> `/checkout?voucher=...` tự động áp dụng 0 lỗi.

- [x] **F12-3 [P1] — Filtered Admin CSV Export (`status` + `q`), Track-Order Rate-Limit Hardening & Product Drawer Layout** *(Done: thêm lọc `?q=` cho `V1AdminOrderController.exportCsv` & `OrderService.getOrdersForCsvExport`, đưa `GET /api/v1/orders/track` vào bucket `"AUTH"` ở `RateLimitFilter.java` + test `V1AdminApiTest` & `SecurityRedTeamTest`; truyền `statusFilter` + `submittedQ` vào `csvUrl` ở `admin-orders-view.tsx` và tách `<select>` Danh mục full-width ở `admin-product-drawer.tsx`. Backend `153/153 PASS`, Frontend `Vitest 28/28 + build` **0 error (43 routes)**; Browser Desktop Light & Mobile Dark **0 lỗi**, đã tắt `:8081/:3001`)*
  - Backend: hỗ trợ `?q=` cho `V1AdminOrderController.exportCsv` + `OrderService.getOrdersForCsvExport`, đưa `GET /api/v1/orders/track` vào bucket `"AUTH"` trong `RateLimitFilter.java`, bổ sung test backend.
  - Frontend: truyền `statusFilter` + `submittedQ` vào `csvUrl` ở `admin-orders-view.tsx` và tách `<select>` Danh mục thành full-width trong `admin-product-drawer.tsx`.
  - *Nghiệm thu*: Backend Gate PASS; Frontend Gate PASS; Browser E2E `/admin/orders` & `/admin/products?edit=5` Desktop Light & Mobile Dark 0 lỗi.

- [x] **F12-4 [P1] — Round 12 Automated E2E Smoke Coverage & Final Regression Sweep** *(Done: mở rộng `e2e-smoke.mjs` kiểm chứng `/login?error=expired|locked` SSR 200 & `GET /api/v1/admin/orders/export.csv?q=...`; Backend `mvnw test` **153/153 PASS**, Frontend `Vitest 28/28 + typegen + lint + tsc + build` **0 error (43 routes)**, `npm run test:e2e` **7/7 suite PASS**, Browser spot check Desktop Light & Mobile Dark **0 lỗi**, đã tắt `:8081/:3001` & reset DB `SIMMEN_DB.sql` + `SimmenDbConnectionTest` **2/2 PASS**)*
  - Mở rộng `frontend/scripts/e2e-smoke.mjs` kiểm chứng `/login?error=expired|locked` và `GET /api/v1/admin/orders/export.csv?q=...`, chạy trọn bộ `mvnw test`, Frontend Gate, `npm run test:e2e`, Browser spot check, tắt sạch `:8081/:3001` và reset DB `SIMMEN_DB.sql`.

---

## Round 13 — Đã Hoàn Tất (`F13-1`..`F13-4`)

Kết quả rà soát 7 trụ cột sau Round 12 (`F12-1`..`F12-4`):
- **Điểm mạnh đã đạt**: `153/153` Backend test PASS, `28/28` Frontend Vitest PASS, `43` Next.js routes, `7/7` `e2e-smoke.mjs` suite PASS, global 401 session recovery, checkout voucher auto-apply, filtered CSV export & strict `AUTH` rate limit cho `/api/v1/orders/track`.
- **Khoảng trống thực tế xử lý ở Round 13**:
  1. **Luxury UI/UX & Mobile (`sheet.tsx` + `admin-product-drawer.tsx` + `admin-orders-view.tsx`)**: `SheetContent` dùng `data-[side=right]:w-3/4` & `data-[side=right]:sm:max-w-sm` không bị `tailwind-merge` ghi đè bởi `w-full`/`sm:max-w-2xl`, làm drawer bị bó `384px` và trên `390px` `TabsList` 3 tab bị scroll ngang / tiêu đề chạm nút Close `X`.
  2. **Resilience (`payment-view.tsx`)**: Khi chuyển sang app ngân hàng rồi quay lại tab chưa poll ngay lập tức (`visibilitychange`), bộ đếm `00:00` chưa tự trigger refresh, banner spinner `"tự động kiểm tra mỗi 4 giây"` vẫn hiện khi đơn đã hết hạn/hủy, và dòng `txnRef` dài cần `break-all` + `min-w-0` chống tràn ngang `390px`.
  3. **E-commerce Conversion (`track-order-view.tsx`)**: Thành viên đang đăng nhập đi từ trang chi tiết đơn hàng sang `/track-order?orderId=...` vẫn phải gõ tay lại SĐT/Email và chưa có link tắt sang `/account/orders`.
  4. **Regression Sweep**: Kiểm tra hồi quy đầy đủ Backend, Frontend, `npm run test:e2e`, Browser Desktop Light & Mobile Dark và reset DB sạch.

- [x] **F13-1 [P0] — Fix `SheetContent` Width/Max-Width Specificity Cascade & Admin Drawer Mobile Polish** *(Done: chuyển `data-[side=*]` sang nhánh `sideClasses` trong `sheet.tsx` để `w-full`/`sm:max-w-md`/`sm:max-w-2xl` override chuẩn qua `tailwind-merge`; thêm `pr-12` ở `SheetHeader` (`admin-product-drawer.tsx`, `admin-orders-view.tsx`) và `flex-wrap group-data-horizontal/tabs:h-auto` ở `TabsList` (`admin-product-drawer.tsx`). Frontend `Vitest 28/28 + build` **0 error (43 routes)**; Browser MiniCart `448px`, Admin Drawers `672px` Desktop Light & `390px` full-width `TabsList` `62px` 0 scroll ngang Mobile Dark **0 lỗi**, đã tắt `:8081/:3001`)*
  - Chuyển `data-[side=*]` sang nhánh `sideClasses` trong `sheet.tsx` để `w-full`/`sm:max-w-md`/`sm:max-w-2xl` override chuẩn qua `tailwind-merge`; thêm `pr-12` ở `SheetHeader` và `flex-wrap` ở `TabsList` trong `admin-product-drawer.tsx`.
  - *Nghiệm thu*: Frontend Gate PASS; Browser `:8081/:3001` kiểm tra Mini Cart Drawer (~448px), Admin Product/Order Drawer (~672px Desktop & `w-full` 0 scroll ngang Mobile `390px` Dark).

- [x] **F13-2 [P0] — Payment Workspace Resilience: Instant Expiry/Tab-Return Poll, Expired State Cleanup & Mobile `390px` Fit** *(Done: thêm `visibilitychange` instant poll + tự refresh khi countdown chạm `00:00`, ẩn spinner polling khi đơn hủy/hết hạn kèm nút điều hướng, và `min-w-0` + `break-all` cho thẻ chuyển khoản trong `payment-view.tsx`. Frontend `Vitest 28/28 + build` **0 error (43 routes)**; Browser tạo đơn VietQR -> `/payment/7` -> sandbox confirm PAID Desktop Light & Mobile `390×844` Dark **0 overflow, 0 lỗi**, đã tắt `:8081/:3001` & reset DB sạch)*
  - Thêm `visibilitychange` instant poll, tự refresh khi countdown về `00:00`, ẩn spinner polling khi đã hủy/hết hạn, và `min-w-0` + `break-all` cho thẻ chuyển khoản trên `payment-view.tsx`.
  - *Nghiệm thu*: Frontend Gate PASS; Browser E2E tạo đơn VietQR trên Desktop Light & Mobile `390px` Dark, xác nhận QR/countdown/0 tràn ngang 0 lỗi rồi reset DB sạch.

- [x] **F13-3 [P1] — Frictionless Order Tracking for Signed-In Members (`/track-order?orderId=`)** *(Done: tự prefill derived SĐT/Email cho thành viên đang đăng nhập (`effectiveContact`, giữ trống với khách) và thêm link tắt `/account/orders` trong `track-order-view.tsx`. Frontend `Vitest 28/28 + build` **0 error (43 routes)**; Browser guest vs `thuyen` trên `/track-order?orderId=1` Desktop Light & Mobile `390×844` Dark **0 lỗi**, đã tắt `:8081/:3001`)*
  - Tự prefill derived SĐT/Email cho thành viên đang đăng nhập (giữ trống với khách) và thêm link tắt `/account/orders` trong `track-order-view.tsx`.
  - *Nghiệm thu*: Frontend Gate PASS; Browser E2E guest vs `thuyen` trên `/track-order?orderId=1` Desktop Light & Mobile Dark 0 lỗi.

- [x] **F13-4 [P1] — Round 13 Full Regression Sweep & Verification** *(Done: Backend `mvnw test` **153/153 PASS**, Frontend `Vitest 28/28 + typegen + lint + tsc + build` **0 error (43 routes)**, `npm run test:e2e` **7/7 suite PASS**, Browser spot check Desktop Light & Mobile Dark (`/`, `/products/5`, `/track-order?orderId=1`) **0 lỗi**, đã tắt `:8081/:3001` & reset DB `SIMMEN_DB.sql` + `SimmenDbConnectionTest` **2/2 PASS**)*
  - Chạy trọn bộ Backend `mvnw test`, Frontend Gate, `npm run test:e2e`, Browser spot check, tắt sạch `:8081/:3001` và reset DB `SIMMEN_DB.sql`.

---

## Round 14 — Đã Hoàn Tất (`F14-1`..`F14-4`)

Kết quả rà soát 7 trụ cột sau Round 13 (`F13-1`..`F13-4`):
- **Điểm mạnh đã đạt**: `153/153` Backend test PASS, `28/28` Frontend Vitest PASS, `43` Next.js routes, `7/7` `e2e-smoke.mjs` suite PASS, `SheetContent` width override chuẩn, Payment instant tab-return/expiry polling & Member track-order prefill hoàn chỉnh.
- **Khoảng trống thực tế xử lý ở Round 14**:
  1. **Resilience & Edge Cases (`loyalty-view.tsx`, `addresses-view.tsx`, `profile-view.tsx`, `account-overview-view.tsx`)**: Các màn hình Account Hub còn `catch {}` nuốt lỗi lặng lẽ — `loyalty-view` kẹt skeleton vô hạn, `addresses-view` & `account-overview-view` giả empty state, `profile-view` hiện form trống khi API tạm lỗi.
  2. **E-commerce Conversion & UX (`command-search.tsx`)**: Trong 220ms debounce khi người dùng gõ tìm kiếm `⌘K`, trạng thái `visibleResults.length === 0` nháy nhầm `"Không tìm thấy sản phẩm..."` trước khi API trả về; đồng thời thiếu thông báo lỗi khi rate-limit/mạng và thiếu nút `"Xóa lịch sử"` tìm kiếm gần đây.
  3. **Wishlist Edge Cases (`wishlist-view.tsx`)**: Khi bỏ tim hết item trên trang `page > 1` hoặc đang đồng bộ trang 1 mà `wishlistIds.length > 0`, UI hiện nhầm empty state trống hoàn toàn thay vì cho quay lại trang trước / tải lại.
  4. **Regression Sweep**: Kiểm tra hồi quy đầy đủ Backend, Frontend, `npm run test:e2e`, Browser Desktop Light & Mobile Dark và reset DB sạch.

- [x] **F14-1 [P0] — Account Hub Resilience: Error States & Retry for Loyalty, Addresses, Profile & Overview** *(Done: bổ sung `loadError` + `EmptyState` / inline notice kèm nút `"Thử lại"` cho `loyalty-view.tsx`, `addresses-view.tsx`, `profile-view.tsx`, `account-overview-view.tsx`. Frontend `Vitest 28/28 + build` **0 error (43 routes)**; Browser `/account`, `/loyalty`, `/addresses`, `/profile` Desktop Light & Mobile `390×844` Dark **0 lỗi**, đã tắt `:8081/:3001`)*
  - Bổ sung `loadError` + `EmptyState` (hoặc inline notice) có nút `"Thử lại"` cho `loyalty-view.tsx`, `addresses-view.tsx`, `profile-view.tsx` và `account-overview-view.tsx`.
  - *Nghiệm thu*: Frontend Gate PASS; Browser `:8081/:3001` kiểm tra `/account`, `/account/loyalty`, `/account/addresses`, `/account/profile` trên Desktop Light & Mobile Dark 0 lỗi.

- [x] **F14-2 [P1] — `⌘K` Command Search Resilience: Debounce Settled State, Error Feedback & Clear Recent Searches** *(Done: theo dõi `settledQuery` tránh nháy `"Không tìm thấy"` trong 220ms debounce, hiển thị `searchError` khi lỗi/429, và thêm nút `"Xóa lịch sử"` (`[data-testid="search-clear-history"]`) trong `command-search.tsx`. Frontend `Vitest 28/28 + build` **0 error (43 routes)**; Browser `⌘K` `"Oxford"`, lưu/xóa lịch sử gần đây & `"Polo"` Mobile `390×844` Dark **0 lỗi**, đã tắt `:8081/:3001`)*
  - Theo dõi `settledQuery` tránh nháy `"Không tìm thấy"` trong lúc debounce 220ms, hiển thị `searchError` khi lỗi/429, và thêm nút `"Xóa lịch sử"` ở `command-search.tsx`.
  - *Nghiệm thu*: Frontend Gate PASS; Browser E2E `:8081/:3001` tìm `"Oxford"`, mở lại xem lịch sử gần đây & xóa sạch bằng `[data-testid="search-clear-history"]`, Desktop Light & Mobile Dark 0 lỗi.

- [x] **F14-3 [P1] — Wishlist Pagination Edge-Case Recovery (`wishlist-view.tsx`)** *(Done: phân tách nhánh `page > 1 && wishlistIds.length > 0` ("Quay lại trang trước") và `wishlistIds.length > 0` ("Tải lại danh sách") khỏi nhánh trống hoàn toàn trong `wishlist-view.tsx`. Frontend `Vitest 28/28 + build` **0 error (43 routes)**; Browser `/wishlist` Desktop Light & Mobile `390×844` Dark **0 lỗi**, đã tắt `:8081/:3001`)*
  - Phân tách nhánh `page > 1 && wishlistIds.length > 0` ("Quay lại trang trước") và `wishlistIds.length > 0` ("Tải lại danh sách") khỏi nhánh trống hoàn toàn trong `wishlist-view.tsx`.
  - *Nghiệm thu*: Frontend Gate PASS; Browser E2E `/wishlist` Desktop Light & Mobile Dark 0 lỗi.

- [x] **F14-4 [P1] — Round 14 Full Regression Sweep & Verification** *(Done: Backend `mvnw test` **153/153 PASS**, Frontend `Vitest 28/28 + typegen + lint + tsc + build` **0 error (43 routes)**, `npm run test:e2e` **7/7 suite PASS**, Browser spot check Desktop Light & Mobile Dark (`/`, `/account/loyalty`, `/wishlist`) **0 lỗi**, đã tắt `:8081/:3001` & reset DB `SIMMEN_DB.sql` + `SimmenDbConnectionTest` **2/2 PASS**)*
  - Chạy trọn bộ Backend `mvnw test`, Frontend Gate, `npm run test:e2e`, Browser spot check, tắt sạch `:8081/:3001` và reset DB `SIMMEN_DB.sql`.

---

## Round 15 — Đã Hoàn Tất (`F15-1`..`F15-3`)

Kết quả rà soát 7 trụ cột sau Round 14 (`F14-1`..`F14-4`):
- **Điểm mạnh đã đạt**: `153/153` Backend test PASS, `28/28` Frontend Vitest PASS, `43` Next.js routes, `7/7` `e2e-smoke.mjs` suite PASS, Account Hub error recovery, `⌘K` search settled query & Wishlist pagination fallback hoàn chỉnh.
- **Khoảng trống thực tế xử lý ở Round 15**:
  1. **Resilience & Mobile Dialogs (`quick-view-dialog.tsx`)**: Modal xem nhanh dùng `overflow-hidden` không có `max-h-[90dvh] overflow-y-auto`, dễ kẹt cuộn trên màn nhỏ; khi đổi từ sản phẩm A sang B có thể nháy nhanh dữ liệu cũ của A trước khi tải xong B; chưa có nút `"Thử lại"` khi lỗi fetch.
  2. **Luxury UI & SEO Consistency (`product-tabs.tsx`, `smart-size-modal.tsx`, `product-detail-client.tsx`, `products/[id]/page.tsx`)**: `<TabsList variant="line">` trên PDP cũng kế thừa `group-data-horizontal/tabs:h-8` nên bị bó `32px` khi tab rớt 2 hàng ở `390px`; `SmartSizeModal` cần `max-h-[90dvh] overflow-y-auto`; cột grid PDP cần `min-w-0`; và JSON-LD `BreadcrumbList` đang dùng `?category=` thay vì `?categoryId=`.
  3. **Regression Sweep**: Kiểm tra hồi quy đầy đủ Backend, Frontend, `npm run test:e2e`, Browser Desktop Light & Mobile Dark và reset DB sạch.

- [x] **F15-1 [P0] — Quick View Dialog Mobile Scrollability, Stale-Product Flash Prevention & Error Retry** *(Done: thêm `loadedProductId` + `retryTick` chống nháy dữ liệu cũ giữa 2 sản phẩm và hiện nút `"Thử lại"`, đổi `DialogContent` sang `max-h-[90dvh] overflow-y-auto` & ảnh mobile `aspect-[4/3]` trên `quick-view-dialog.tsx`. Frontend `Vitest 28/28 + build` **0 error (43 routes)**; Browser mở Quick View 2 sản phẩm liên tiếp trên Desktop Light & `768×640` Dark (`436px <= 90dvh`) + Mobile `390×844` Dark `/products` **0 lỗi**, đã tắt `:8081/:3001`)*
  - Thêm `loadedProductId` + `retryTick` chống nháy dữ liệu cũ giữa 2 sản phẩm và hiện nút `"Thử lại"`, đổi `DialogContent` sang `max-h-[90dvh] overflow-y-auto` & khung ảnh mobile `aspect-[4/3]` trên `quick-view-dialog.tsx`.
  - *Nghiệm thu*: Frontend Gate PASS; Browser E2E `:8081/:3001` kiểm tra mở Quick View 2 sản phẩm liên tiếp trên Desktop Light & narrow/mobile Dark 0 lỗi.

- [x] **F15-2 [P1] — PDP Mobile `TabsList` Wrapping Fix, `SmartSizeModal` Scroll Safety & Canonical Breadcrumb JSON-LD** *(Done: thêm `h-auto group-data-horizontal/tabs:h-auto` cho `TabsList` ở `product-tabs.tsx`, `max-h-[90dvh] overflow-y-auto overflow-x-hidden` + `min-w-0` + `overflow-x-auto` bảng size cho `smart-size-modal.tsx`, `min-w-0` trên 2 cột grid ở `product-detail-client.tsx`, và chuẩn hóa `?categoryId=` trong `BreadcrumbList` tại `products/[id]/page.tsx`. Frontend `Vitest 28/28 + build` **0 error (43 routes)**; Browser `/products/5` Desktop Light & Mobile `390×844` Dark (`TabsList` `343×92px`, `SmartSizeModal` `375×519px` 0 clipping) **0 lỗi**, đã tắt `:8081/:3001`)*
  - Thêm `h-auto group-data-horizontal/tabs:h-auto` cho `TabsList` ở `product-tabs.tsx`, `max-h-[90dvh] overflow-y-auto` cho `smart-size-modal.tsx`, `min-w-0` trên 2 cột grid ở `product-detail-client.tsx`, và chuẩn hóa `?categoryId=` trong `BreadcrumbList` tại `products/[id]/page.tsx`.
  - *Nghiệm thu*: Frontend Gate PASS; Browser E2E `/products/5` Desktop Light & Mobile `390×844` Dark kiểm tra `TabsList` & `SmartSizeModal` 0 overlap, 0 overflow, 0 lỗi.

- [x] **F15-3 [P1] — Round 15 Full Regression Sweep & Verification** *(Done: Backend `mvnw test` **153/153 PASS**, Frontend `Vitest 28/28 + typegen + lint + tsc + build` **0 error (43 routes)**, `npm run test:e2e` **7/7 suite PASS**, Browser spot check Desktop `1440×900` Light & Mobile `390×844` Dark (`/`, `/products`, `/products/5`) **0 lỗi**, đã tắt `:8081/:3001` & reset DB `SIMMEN_DB.sql` + `SimmenDbConnectionTest` **2/2 PASS**)*
  - Chạy trọn bộ Backend `mvnw test`, Frontend Gate, `npm run test:e2e`, Browser spot check, tắt sạch `:8081/:3001` và reset DB `SIMMEN_DB.sql`.

---

## Round 16 — Đã Hoàn Tất (`F16-1`..`F16-4`)

Kết quả rà soát 7 trụ cột sau Round 15 (`F15-1`..`F15-3`):
- **Điểm mạnh đã đạt**: `153/153` Backend test PASS, `28/28` Vitest PASS, `43` routes sạch, `7/7` E2E smoke suite PASS, Quick View & PDP mobile tabs/modals hoàn chỉnh.
- **Khoảng trống thực tế xử lý ở Round 16**:
  1. **E-commerce Conversion & Resilience (`checkout-view.tsx`)**: Nếu khách đã áp mã giảm giá tại `/checkout` rồi mở Mini Cart Drawer để tăng/giảm số lượng làm thay đổi `subtotal`, mức giảm & điều kiện tối thiểu (`minOrderAmount` / `%` theo `subtotal`) chưa tự động kiểm tra lại với `/api/v1/vouchers/validate`; đồng thời nhấn `Enter` trong ô nhập mã voucher có thể vô tình submit cả form đặt hàng.
  2. **Mobile Dialog Safety & A11y (`ui/dialog.tsx`, `ui/command.tsx`)**: `DialogContent` dùng chung cho form Địa chỉ, Tạo/Sửa Voucher, Review... chưa có `max-h-[90dvh] overflow-y-auto` mặc định khiến màn `390×844` dễ bị tràn/kẹt cuộn khi nội dung cao; nhãn `sr-only` nút đóng còn tiếng Anh (`Close`).
  3. **Admin Operations Resilience (`admin-orders-view.tsx`)**: Drawer chi tiết đơn hàng chưa có state `activeDetail` so khớp `selectedOrderId` (dễ nháy đơn cũ khi đổi đơn nhanh) và nút khi lỗi đang đóng drawer thay vì `"Thử lại"`.
  4. **Regression Sweep**: Kiểm tra hồi quy đầy đủ Backend, Frontend, `npm run test:e2e`, Browser Desktop Light & Mobile Dark và reset DB sạch.

- [x] **F16-1 [P0] — Checkout Live Voucher Re-validation & Enter-Key Submit Guard** *(Done: thêm `useEffect` tự động re-validate voucher đang áp dụng khi `subtotal` đổi qua Mini Cart, reset `voucherError` khi gỡ mã, và tách `form="checkout-voucher-standalone"` + `e.preventDefault(); e.stopPropagation()` + `activeElement` guard chặn Enter submit nhầm đơn hàng ở `checkout-view.tsx`. Frontend `Vitest 28/28 + build` **0 error (43 routes)**; Browser E2E `/checkout` Desktop Light & Mobile `390×844` Dark thử Enter áp `VIP10` (`0` POST `/orders`, `-91.800₫`) + tăng số lượng Mini Cart `2 -> 3` tự cập nhật `-137.700₫` / `1.239.300₫` **0 lỗi**, đã tắt `:8081/:3001` & reset DB `SIMMEN_DB.sql`)*
  - Tự động re-validate mã voucher đang áp dụng khi `subtotal` thay đổi (qua Mini Cart hoặc cập nhật giỏ) và chặn phím `Enter` ở `checkout-voucher-input` khỏi submit nhầm form Checkout trong `checkout-view.tsx`.
  - *Nghiệm thu*: Frontend Gate PASS; Browser E2E `/checkout` Desktop Light & Mobile `390×844` Dark thử `Enter` áp mã + đổi số lượng trong Mini Cart cập nhật lại chiết khấu & tổng tiền, 0 lỗi.

- [x] **F16-2 [P0] — Global `DialogContent` Mobile Scrollability & Localized Close A11y** *(Done: bổ sung `max-h-[90dvh] overflow-y-auto` và `sr-only` `"Đóng hộp thoại"` vào `ui/dialog.tsx`, thêm `max-h-[85dvh]` cho `CommandDialog` ở `ui/command.tsx`. Frontend `Vitest 28/28 + build` **0 error (43 routes)**; Browser Desktop Light & Mobile `390×844` Dark kiểm tra tạo Voucher (`/admin/vouchers`, `358×700px`), Thêm địa chỉ (`/account/addresses`, `343×570.7px`) & `⌘K` CommandDialog (`375×208px`) **0 overflow, 0 lỗi**, đã tắt `:8081/:3001`)*
  - Bổ sung `max-h-[90dvh] overflow-y-auto` và `sr-only` tiếng Việt (`Đóng hộp thoại`) trong `ui/dialog.tsx`, giữ `max-h-[85dvh]` trên `CommandDialog` ở `ui/command.tsx`.
  - *Nghiệm thu*: Frontend Gate PASS; Browser Mobile `390×844` Dark & Desktop Light kiểm tra dialog tạo Voucher (`/admin/vouchers`), Thêm địa chỉ (`/account/addresses`), và `⌘K` CommandDialog cuộn mượt, 0 overflow, 0 lỗi.

- [x] **F16-3 [P1] — Admin Orders Detail Sheet Stale-Order Guard & Error Retry** *(Done: thêm `activeDetail` so khớp `selectedOrderId` + `detailRetryTick` với nút `"Thử lại"` trên `admin-orders-view.tsx` chống nháy/hủy/in nhầm đơn cũ. Frontend `Vitest 28/28 + build` **0 error (43 routes)**; Browser `/admin/orders` Desktop Light (`#5 -> #4` 0 stale flash) & Mobile `390×844` Dark (`SheetContent` 375px cuộn mượt) **0 lỗi**, đã tắt `:8081/:3001`)*
  - Dùng `activeDetail` khớp `selectedOrderId` + `detailRetryTick` với nút `"Thử lại"` trong `admin-orders-view.tsx` để tránh nháy/in nhầm đơn cũ khi chuyển đơn.
  - *Nghiệm thu*: Frontend Gate PASS; Browser `/admin/orders` Desktop Light & Mobile `390×844` Dark mở liên tiếp 2 đơn hàng, 0 stale flash, 0 lỗi.

- [x] **F16-4 [P1] — Round 16 Full Regression Sweep & Verification** *(Done: Backend `mvnw test` **153/153 PASS**, Frontend `Vitest 28/28 + typegen + lint + tsc + build` **0 error (43 routes)**, `npm run test:e2e` **7/7 suite PASS**, Browser spot check Desktop Light & Mobile Dark (`/`, `/checkout`, `/admin/orders`, `/admin/vouchers`, `/cart`) **0 lỗi**, đã tắt `:8081/:3001` & reset DB `SIMMEN_DB.sql` + `SimmenDbConnectionTest` **2/2 PASS**)*
  - Chạy trọn bộ Backend `mvnw test`, Frontend Gate, `npm run test:e2e`, Browser spot check, tắt sạch `:8081/:3001` và reset DB `SIMMEN_DB.sql`.

---

## Round 17 — Đã Hoàn Tất (`F17-1`..`F17-3`)

Kết quả rà soát 7 trụ cột sau Round 16 (`F16-1`..`F16-4`):
- **Điểm mạnh đã đạt**: `153/153` Backend test PASS, `28/28` Vitest PASS, `43` routes sạch, `7/7` E2E smoke suite PASS, Checkout live voucher sync & Enter-key guard, global `DialogContent` mobile scrollability, và `AdminOrdersView` stale-order guard hoạt động ổn định.
- **Khoảng trống thực tế xử lý ở Round 17**:
  1. **Admin DX & Resilience (`admin-stock-alerts-panel.tsx`, `admin-products-view.tsx`, `admin-product-drawer.tsx`)**: Dòng trong bảng `AdminStockAlertsPanel` ngay dưới `/admin/products` dùng `<Link href="/admin/products?edit=id">` nên bấm vào cùng route hiện tại không tự mở `AdminProductDrawer` (vì `useState(initialEdit)` chỉ chạy lúc mount); đồng thời `AdminProductDrawer` khi lỗi fetch chi tiết chỉ hiện `"Đóng bảng"` mà chưa có nút `"Thử lại"`.
  2. **Notification & Mobile Navigation Resilience (`notification-bell.tsx`, `navbar.tsx`)**: Chuông thông báo `NotificationBell` nuốt lỗi fetch lặng lẽ trong `catch {}` khiến người dùng không biết lỗi mạng/rate-limit và không có nút `"Thử lại"`; drawer menu di động (`SheetContent side="left"`) chưa có `overflow-y-auto` khi chiều cao màn hình hẹp.
  3. **Regression Sweep**: Kiểm tra hồi quy đầy đủ Backend, Frontend, `npm run test:e2e`, Browser Desktop Light & Mobile Dark và reset DB sạch.

- [x] **F17-1 [P0] — Admin Stock Alerts In-Page Edit Wiring & Product Drawer Error Retry** *(Done: nối callback `onEditProduct` từ `AdminProductsView` xuống `AdminStockAlertsPanel` mở `AdminProductDrawer` tại chỗ và thêm `detailRetryTick` + nút `"Thử lại"` ở `AdminProductDrawer`. Frontend `Vitest 28/28 + build` **0 error (43 routes)**; Browser `/admin/products` Desktop Light & Mobile `390×844` Dark (`AdminStockAlertsPanel`, `AdminProductDrawer` #24 3 tab 375px) **0 lỗi**, đã tắt `:8081/:3001`)*
  - Nối callback `onEditProduct` từ `AdminProductsView` xuống `AdminStockAlertsPanel` để mở `AdminProductDrawer` tại chỗ và bổ sung `detailRetryTick` + nút `"Thử lại"` trong `AdminProductDrawer`.
  - *Nghiệm thu*: Frontend Gate PASS; Browser `/admin/products` Desktop Light & Mobile `390×844` Dark bấm sửa sản phẩm / Stock Alerts mở `AdminProductDrawer` mượt, 0 lỗi.

- [x] **F17-2 [P0] — Notification Bell Error Recovery & Mobile Nav Drawer Scrollability** *(Done: bổ sung `loadError` + `retryTick` & nút `"Thử lại"` trên `notification-bell.tsx`, thêm `overflow-y-auto` cho menu di động `SheetContent side="left"` trong `navbar.tsx`. Frontend `Vitest 28/28 + build` **0 error (43 routes)**; Browser Desktop Light (`384×205px`) & Mobile `390×844` Dark (`351×205px` NotificationBell + `288×844` Nav Drawer `overflow-y: auto`) **0 lỗi**, đã tắt `:8081/:3001`)*
  - Bổ sung `loadError` + nút `"Thử lại"` cho `NotificationBell` (không vi phạm `set-state-in-effect`) và thêm `overflow-y-auto` vào `SheetContent side="left"` trong `navbar.tsx`.
  - *Nghiệm thu*: Frontend Gate PASS; Browser Desktop Light & Mobile `390×844` Dark kiểm tra `NotificationBell` và Mobile Nav Drawer, 0 overflow, 0 lỗi.

- [x] **F17-3 [P1] — Round 17 Full Regression Sweep & Verification** *(Done: Backend `mvnw test` **153/153 PASS**, Frontend `Vitest 28/28 + typegen + lint + tsc + build` **0 error (43 routes)**, `npm run test:e2e` **7/7 suite PASS**, Browser spot check Desktop Light & Mobile `390×844` Dark (`/`, `/admin/products` `stock-alert-edit` mở drawer #24 tại chỗ, NotificationBell, Mobile Nav Drawer) **0 lỗi**, đã tắt `:8081/:3001` & reset DB `SIMMEN_DB.sql` + `SimmenDbConnectionTest` **2/2 PASS**)*
  - Chạy trọn bộ Backend `mvnw test`, Frontend Gate, `npm run test:e2e`, Browser spot check, tắt sạch `:8081/:3001` và reset DB `SIMMEN_DB.sql`.

---

## Round 18 — Đã Hoàn Tất (`F18-1`..`F18-3`)

Kết quả rà soát 7 trụ cột sau Round 17 (`F17-1`..`F17-3`):
- **Điểm mạnh đã đạt**: `153/153` Backend test PASS, `28/28` Vitest PASS, `43` routes sạch, `7/7` E2E smoke suite PASS, Stock Alerts mở drawer tại chỗ, NotificationBell error retry & Mobile Nav Drawer cuộn mượt.
- **Khoảng trống thực tế xử lý ở Round 18**:
  1. **Security & Design Token Hygiene (`storefront-provider.tsx`, `showrooms-view.tsx`)**: Danh sách route bảo vệ trong `onSessionInvalidated` thiếu `/payment` nên nếu hết phiên hoặc khóa tài khoản khi đang chờ thanh toán `/payment/[orderId]`, người dùng không tự chuyển về `/login`; ngoài ra `ShowroomMapPanel` fallback đang dùng token chưa định nghĩa `bg-[var(--sm-surface-elevated)]`.
  2. **Conversion UX & Accuracy (`faq-view.tsx`, `voucher-center-view.tsx`)**: Bộ lọc danh mục / ô tìm kiếm ở `/faq` đổi kết quả nhưng `Accordion` giữ state đóng mở cũ thay vì tự mở câu hỏi đầu tiên khớp bộ lọc; thanh tiến độ lượt dùng voucher trên `/vouchers` ép tối thiểu `8%` cả khi `remaining === 0`.
  3. **Regression Sweep**: Kiểm tra hồi quy đầy đủ Backend, Frontend, `npm run test:e2e`, Browser Desktop Light & Mobile Dark và reset DB sạch.

- [x] **F18-1 [P0] — Payment Session-Expiry Redirect & Showrooms Undefined CSS Token Fix** *(Done: bổ sung `currentPath.startsWith("/payment")` vào `onSessionInvalidated` ở `storefront-provider.tsx` và thay `bg-[var(--sm-surface-elevated)]` bằng `bg-muted` trong `showrooms-view.tsx`. Frontend `Vitest 28/28 + build` **0 error (43 routes)**; Browser `/showrooms` Desktop Light & Mobile `390×844` Dark (MapLibre 5 city tabs, Positron Light + Dark Matter) **0 lỗi**, đã tắt `:8081/:3001`)*
  - Bổ sung `currentPath.startsWith("/payment")` vào `onSessionInvalidated` ở `storefront-provider.tsx` và thay `bg-[var(--sm-surface-elevated)]` bằng `bg-muted` trong `showrooms-view.tsx`.
  - *Nghiệm thu*: Frontend Gate PASS; Browser `/showrooms` Desktop Light & Mobile `390×844` Dark 0 overflow, 0 lỗi.

- [x] **F18-2 [P1] — FAQ Accordion Auto-Expand Sync & Voucher Depleted Progress Bar Fix** *(Done: thêm `key={filtered[0].id}` cho `Accordion` trong `faq-view.tsx` để tự mở câu hỏi đầu tiên khi lọc và hiển thị `"0%"` chính xác khi `remaining === 0` ở `voucher-center-view.tsx`. Frontend `Vitest 28/28 + build` **0 error (43 routes)**; Browser `/faq` (lọc danh mục, `"VietQR"`, EmptyState reset) & `/vouchers` Desktop Light & Mobile `390×844` Dark **0 lỗi**, đã tắt `:8081/:3001`)*
  - Thêm `key={filtered[0].id}` cho `Accordion` trong `faq-view.tsx` để tự mở kết quả đầu tiên khi lọc, và hiển thị `"0%"` chính xác khi `remaining === 0` ở `voucher-center-view.tsx`.
  - *Nghiệm thu*: Frontend Gate PASS; Browser `/faq` & `/vouchers` Desktop Light & Mobile `390×844` Dark 0 lỗi.

- [x] **F18-3 [P1] — Round 18 Full Regression Sweep & Verification** *(Done: Backend `mvnw test` **153/153 PASS**, Frontend `Vitest 28/28 + typegen + lint + tsc + build` **0 error (43 routes)**, `npm run test:e2e` **7/7 suite PASS**, Browser spot check Desktop `1440×900` Light & Mobile `390×844` Dark (`/`, `/showrooms`, `/faq`, `/vouchers`) **0 lỗi**, đã tắt `:8081/:3001` & reset DB `SIMMEN_DB.sql` + `SimmenDbConnectionTest` **2/2 PASS**)*
  - Chạy trọn bộ Backend `mvnw test`, Frontend Gate, `npm run test:e2e`, Browser spot check, tắt sạch `:8081/:3001` và reset DB `SIMMEN_DB.sql`.

---

## Round 19 — Đã Hoàn Tất (`F19-1`..`F19-3`)

Kết quả rà soát 7 trụ cột sau Round 18 (`F18-1`..`F18-3`):
- **Điểm mạnh đã đạt**: `153/153` Backend test PASS, `28/28` Vitest PASS, `43` routes sạch, `7/7` E2E smoke suite PASS, `/payment` session guard, Showrooms MapLibre Light/Dark, FAQ auto-expand & Voucher `0%` bar hoàn chỉnh.
- **Khoảng trống thực tế xử lý ở Round 19**:
  1. **Next.js 16 Scroll Contract & Shared Clipboard (`layout.tsx`, `lib/clipboard.ts`, `voucher-strip.tsx`, `voucher-center-view.tsx`)**: Next.js `16.5.1` ghi nhận cảnh báo `missing-data-scroll-behavior` khi chuyển route trên `<html data-scroll-behavior="smooth">`; đồng thời `VoucherStrip` trang chủ còn gọi trực tiếp `navigator.clipboard.writeText` (sẽ thất bại trên HTTP không bảo mật) và trùng lặp logic với `VoucherCenterView`.
  2. **Payment Verification Resilience (`vnpay-return-view.tsx`, `payment-view.tsx`)**: Màn hình kết quả trả về VNPay khi gặp lỗi mạng/server tạm thời chưa có nút `"Thử xác minh lại"`, và `PaymentView` copy số tài khoản/nội dung VietQR còn thiếu `execCommand` fallback.
  3. **Regression Sweep**: Kiểm tra hồi quy đầy đủ Backend, Frontend, `npm run test:e2e`, Browser Desktop Light & Mobile Dark và reset DB sạch.

- [x] **F19-1 [P0] — Next.js 16 `data-scroll-behavior="smooth"` Contract & Shared Clipboard Utility** *(Done: thêm `data-scroll-behavior="smooth"` vào `<html>` ở `layout.tsx`, tách helper dùng chung `copyTextToClipboard` tại `src/lib/clipboard.ts` + 3 unit test (`clipboard.test.ts`), và áp dụng cho `voucher-strip.tsx` & `voucher-center-view.tsx`. Frontend `Vitest 31/31 + build` **0 error (43 routes)**; Browser `/` & `/vouchers` Desktop Light & Mobile `390×844` Dark sao chép mã `"Đã chép"` / `"Đã sao chép"`, **0 lỗi**, đã tắt `:8081/:3001`)*
  - Bổ sung `data-scroll-behavior="smooth"` vào `<html>` trong `layout.tsx`, tách `copyTextToClipboard` dùng chung ở `src/lib/clipboard.ts` + 3 unit test, áp dụng cho `voucher-strip.tsx` & `voucher-center-view.tsx`.
  - *Nghiệm thu*: Frontend Gate PASS (`Vitest 31/31`); Browser Desktop Light & Mobile `390×844` Dark thử copy mã ở `/` & `/vouchers` + kiểm tra dev log không còn `missing-data-scroll-behavior`.

- [x] **F19-2 [P1] — VNPay Return Verification Error Retry & Payment Clipboard Consistency** *(Done: commit `1b2818c` — thêm `retryTick` + nút `"Thử xác minh lại"` khi có tham số VNPay trong `vnpay-return-view.tsx` và dùng `copyTextToClipboard` trong `payment-view.tsx`. Frontend `Vitest 31/31 + build` PASS; Browser `/payment/vnpay-return`, `/about`, `/policies` Desktop Light & Mobile Dark PASS 0 lỗi)*
  - Thêm `retryTick` + nút `"Thử xác minh lại"` (`data-testid="vnpay-verify-retry"`) khi có tham số VNPay trong `vnpay-return-view.tsx` và dùng `copyTextToClipboard` trong `payment-view.tsx`.
  - *Nghiệm thu*: Frontend Gate PASS (`Vitest 31/31`, `0` lint/tsc, `43/43` routes); Browser `/payment/vnpay-return` (thiếu tham số & chữ ký `97`), `/about`, `/policies` Desktop Light & Mobile Dark 0 lỗi.

- [x] **F19-3 [P1] — Round 19 Full Regression Sweep & Verification** *(Done: Backend `153/153` PASS, Frontend `Vitest 31/31 + build` (`43` routes) **0 error**, Playwright `npm run test:e2e` **7/7 PASS**, Browser spot-check `/`, `/vouchers`, `/payment/vnpay-return`, `/about`, `/policies` Desktop Light & Mobile Dark **0 lỗi**, đã tắt sạch `:8081/:3001` và reset DB `SIMMEN_DB.sql` + `SimmenDbConnectionTest` `2/2` PASS)*
  - Chạy trọn bộ Backend `mvnw test`, Frontend Gate, `npm run test:e2e`, Browser spot check, tắt sạch `:8081/:3001` và reset DB `SIMMEN_DB.sql`.

---

## Round 20 — Đã Hoàn Tất (`F20-1`..`F20-3`)

Kết quả rà soát 7 trụ cột sau Round 19 (`F19-1`..`F19-3`):
- **Điểm mạnh đã đạt**: `153/153` Backend test PASS, `31/31` Vitest PASS, `43` routes build sạch, `7/7` E2E smoke suite PASS, Storefront + Payment + Loyalty + Brand pages ổn định.
- **Khoảng trống thực tế xử lý ở Round 20**:
  1. **Admin Product Drawer Variant/Gallery Sync & A11y (`admin-product-drawer.tsx`)**: Sau khi cập nhật/xóa biến thể (backend soft-disable nếu đã có đơn hàng) `variantDrafts` không đồng bộ lại từ `res.data`; `handleAddVariant` chưa clamp tồn kho âm/validate giá riêng `<= 0`; `handleDeleteImage` chưa cập nhật `detail.image` khi backend gán lại ảnh chính mới; dialog xóa biến thể thiếu guard `disabled` + spinner; các nút xóa chỉ có icon thiếu `aria-label`.
  2. **Account Addresses/Notifications & Admin Vouchers Resilience (`addresses-view.tsx`, `notifications-view.tsx`, `admin-vouchers-view.tsx`)**: `handleSetDefault` chưa chặn double-click đồng thời; `handleMarkAllRead` khi ở trang `> 1` vừa gọi `reloadNotifications` vừa `setNotifPage(1)` gây 2 GET trùng nhau; `AdminVouchersView` chưa validate `maxDiscount <= 0` hay `minOrderAmount < 0`.
  3. **Regression Sweep**: Kiểm tra hồi quy toàn bộ Backend, Frontend, Playwright E2E, Browser Desktop Light & Mobile Dark và reset DB sạch.

- [x] **F20-1 [P0] — Admin Product Drawer Variant/Gallery State Integrity & A11y** *(Done: tách `buildVariantDrafts` dùng chung cho `hydrateFromDetail`, `handleAddVariant`, `handleSaveVariant`, `handleConfirmDeleteVariant`; clamp tồn kho âm & validate `priceOverride > 0`; đồng bộ `detail.image` khi `handleDeleteImage`; disable + spinner ở dialog xác nhận xóa và thêm `aria-label` cho nút xóa biến thể/ảnh. Frontend `Vitest 31/31 + build` (`43` routes) **0 error**; Browser `/admin/products` Desktop Light & Mobile `390×844` Dark xác minh tab Cơ bản/Biến thể/Thư viện ảnh + `aria-label` + validation `0` lỗi, đã tắt `:8081/:3001`)*
  - Tách `buildVariantDrafts` dùng chung cho `hydrateFromDetail`, `handleAddVariant`, `handleSaveVariant`, `handleConfirmDeleteVariant`; clamp stock & validate `priceOverride > 0`; sync `detail.image` sau `handleDeleteImage`; disable + spinner ở dialog xác nhận xóa biến thể và bổ sung `aria-label` cho nút xóa biến thể/ảnh.
  - *Nghiệm thu*: Frontend Gate PASS; Browser `/admin/products` mở `AdminProductDrawer` (Tab Cơ bản / Biến thể / Thư viện ảnh) Desktop Light & Mobile Dark 0 lỗi.

- [x] **F20-2 [P1] — Account Addresses/Notifications & Admin Vouchers Resilience** *(Done: thêm guard `settingDefaultId` + spinner chống double-click `handleSetDefault` ở `addresses-view.tsx`, bỏ gọi trùng GET khi `notifPage !== 1` trong `handleMarkAllRead` ở `notifications-view.tsx`, và validate `maxDiscount > 0` / `minOrderAmount >= 0` trong `admin-vouchers-view.tsx`. Frontend `Vitest 31/31 + build` (`43` routes) PASS; Browser `/account/addresses`, `/account/notifications`, `/admin/vouchers` Desktop Light & Mobile `390×844` Dark xác minh toast validation + modal scroll `0` lỗi, đã tắt `:8081/:3001`)*
  - Chặn double-click `handleSetDefault` ở `addresses-view.tsx`, bỏ gọi trùng GET trong `handleMarkAllRead` ở `notifications-view.tsx`, và validate `maxDiscount`/`minOrderAmount` trong `admin-vouchers-view.tsx`.
  - *Nghiệm thu*: Frontend Gate PASS; Browser `/account/addresses`, `/account/notifications`, `/admin/vouchers` Desktop Light & Mobile Dark 0 lỗi.

- [x] **F20-3 [P1] — Round 20 Full Regression Sweep & Verification** *(Done: vá hydration badge/reduced-motion với `useMounted()` trong `notifications-view.tsx` sau khi phát hiện ở Browser spot-check; Backend `153/153` PASS, Frontend `Vitest 31/31 + build` (`43` routes) **0 error**, Playwright `npm run test:e2e` **7/7 PASS**, Browser re-audit `/account/notifications` (load + reload Desktop Light & Mobile Dark), `/admin/products`, `/admin/vouchers`, `/account/addresses` **0 lỗi console/hydration/HTTP >= 400/overflow**, đã tắt sạch `:8081/:3001` và reset `SIMMEN_DB.sql` + `SimmenDbConnectionTest` `2/2` PASS)*
  - Chạy trọn bộ Backend `mvnw test`, Frontend Gate, `npm run test:e2e`, Browser spot check, tắt sạch `:8081/:3001` và reset DB `SIMMEN_DB.sql`.

---

## Round 21 — Đã Hoàn Tất (`F21-1`..`F21-3`)

Kết quả rà soát 7 trụ cột sau Round 20 (`F20-1`..`F20-3`):
- **Điểm mạnh đã đạt**: `153/153` Backend test PASS, `31/31` Vitest PASS, `43` routes sạch, `7/7` E2E smoke suite PASS, `AdminProductDrawer` & `NotificationsView` hydration ổn định.
- **Khoảng trống thực tế xử lý ở Round 21**:
  1. **Account Loyalty Clipboard/Copy & Order Detail Retry (`loyalty-view.tsx`, `order-detail-view.tsx`)**: `LoyaltyView` vẫn gọi trực tiếp `navigator.clipboard.writeText` (sẽ thất bại trên HTTP không bảo mật) và hardcode `"Đổi ngay 500 điểm"` thay vì `data.pointsToRedeemVoucher`; `OrderDetailView` chưa có nút `"Thử lại"` khi lỗi tải chi tiết đơn hàng.
  2. **Admin Reviews Cache Revalidation (`admin-reviews-view.tsx`)**: Khi admin ẩn/hiện hoặc xóa đánh giá chưa kích hoạt `triggerCatalogRevalidate` nên ISR trang chi tiết sản phẩm chưa làm mới ngay, và nút toggle ẩn/hiện mới disable đúng dòng đó thay vì toàn bộ thao tác đồng thời + thiếu spinner loading.
  3. **Regression Sweep**: Kiểm tra hồi quy đầy đủ Backend, Frontend, `npm run test:e2e`, Browser Desktop Light & Mobile Dark và reset DB sạch.

- [x] **F21-1 [P0] — Loyalty Shared Clipboard & Dynamic Redeem Copy + Order Detail Retry** *(Done: áp dụng `copyTextToClipboard` và nhãn động `data.pointsToRedeemVoucher` trong `loyalty-view.tsx`; bổ sung `retryTick` + nút `"Thử lại"` (`data-testid="order-detail-retry"`) khi lỗi tải đơn trong `order-detail-view.tsx`. Frontend `Vitest 31/31 + build` (`43` routes) **0 error**; Browser `/account/loyalty`, `/account/orders`, `/account/orders/999999` Desktop Light & Mobile `390×844` Dark xác minh nút Thử lại & retry re-fetch **0 lỗi console/overflow/broken images**, đã tắt `:8081/:3001`)*
  - Áp dụng `copyTextToClipboard` và nhãn động `data.pointsToRedeemVoucher` trong `loyalty-view.tsx`; bổ sung `retryTick` + nút `"Thử lại"` (`data-testid="order-detail-retry"`) khi lỗi tải đơn trong `order-detail-view.tsx`.
  - *Nghiệm thu*: Frontend Gate PASS; Browser `/account/loyalty`, `/account/orders`, `/account/orders/999999` Desktop Light & Mobile Dark 0 lỗi.

- [x] **F21-2 [P1] — Admin Reviews On-Demand Revalidation & Busy Spinner** *(Done: kích hoạt `triggerCatalogRevalidate(productId)` khi toggle hiển thị/xóa review, disable khi `busyId !== null` và hiển thị spinner `Loader2` trong `admin-reviews-view.tsx`. Frontend `Vitest 31/31 + build` (`43` routes) **0 error**; Browser `/admin/reviews` Desktop Light & Mobile `390×844` Dark thử tab/filter/search **0 lỗi console/hydration/HTTP >= 400/broken images/overflow**, đã tắt `:8081/:3001`)*
  - Kích hoạt `triggerCatalogRevalidate(productId)` khi toggle hiển thị/xóa review, disable khi `busyId !== null` và hiển thị spinner `Loader2` trong `admin-reviews-view.tsx`.
  - *Nghiệm thu*: Frontend Gate PASS; Browser `/admin/reviews` Desktop Light & Mobile Dark 0 lỗi.

- [x] **F21-3 [P1] — Round 21 Full Regression Sweep & Verification** *(Done: Backend `153/153` PASS, Frontend `Vitest 31/31 + build` (`43` routes) **0 error**, Playwright `npm run test:e2e` **7/7 PASS**, Browser spot-check `/`, `/account/loyalty`, `/account/orders`, `/admin/reviews` Desktop Light & Mobile `390×844` Dark **0 lỗi console/hydration/HTTP >= 400/broken images/overflow**, đã tắt sạch `:8081/:3001` và reset `SIMMEN_DB.sql` + `SimmenDbConnectionTest` `2/2` PASS)*
  - Chạy trọn bộ Backend `mvnw test`, Frontend Gate, `npm run test:e2e`, Browser spot check, tắt sạch `:8081/:3001` và reset DB `SIMMEN_DB.sql`.

---

## Round 22 — Đã Hoàn Tất (`F22-1`..`F22-3`)

Kết quả rà soát 7 trụ cột sau Round 21 (`F21-1`..`F21-3`):
- **Điểm mạnh đã đạt**: `153/153` Backend test PASS, `31/31` Vitest PASS, `43` routes sạch, `7/7` E2E smoke PASS, `NotificationsView` & `AdminReviewsView` ổn định.
- **Khoảng trống thực tế xử lý ở Round 22**:
  1. **Next.js 16 Auth Hydration Guard (`account-overview-view.tsx`, `track-order-view.tsx`)**: Dưới `cacheComponents: true`, `AccountOverviewView` (`auth?.user`) và `TrackOrderView` (`auth?.authenticated` + auto-fill `phone/email`) đọc thẳng context `auth` ngay lần render hydrate đầu tiên khi `StorefrontProvider` đã hoàn tất `/api/v1/auth/me` trong nền, dễ gây lệch DOM với bản SSR tĩnh.
  2. **Admin Studio Role Hydration Guard (6 views `admin-*.tsx`)**: `isAdmin` ở 6 màn Admin Studio (`Products`, `Categories`, `Orders`, `Users`, `Vouchers`, `Reviews`) cũng chưa bọc `useMounted()`, nên loading state lần đầu có thể lệch giữa SSR và client hydration.
  3. **Regression Sweep**: Chạy đầy đủ Backend `mvnw test`, Frontend Gate, `npm run test:e2e`, Browser Desktop Light & Mobile Dark và reset DB sạch.

- [x] **F22-1 [P0] — Next.js 16 Hydration Hardening on Account Overview & Order Tracking** *(Done: bọc `useMounted()` cho `user` trong `account-overview-view.tsx` và cho `effectiveContact` + link `/account/orders` trong `track-order-view.tsx`. Frontend `Vitest 31/31 + build` (`43` routes) **0 error**; Browser load & reload `/account`, `/track-order` Desktop Light & Mobile `390×844` Dark xác minh auto-fill `0901000001` & **0 lỗi console/hydration/HTTP >= 400/overflow**, đã tắt `:8081/:3001`)*
  - Bọc `useMounted()` cho `user` trong `account-overview-view.tsx` và cho `effectiveContact` + link `/account/orders` trong `track-order-view.tsx`.
  - *Nghiệm thu*: Frontend Gate PASS; Browser load & reload `/account`, `/track-order` Desktop Light & Mobile Dark 0 lỗi console/hydration/overflow.

- [x] **F22-2 [P1] — Next.js 16 Hydration Hardening Across Admin Views** *(Done: bọc `useMounted()` cho `isAdmin` trên 6 màn Admin (`admin-products-view.tsx`, `admin-categories-view.tsx`, `admin-orders-view.tsx`, `admin-users-view.tsx`, `admin-vouchers-view.tsx`, `admin-reviews-view.tsx`) + `AdminStockAlertsPanel` tránh fetch 401 trước khi mount/xác thực. Frontend `Vitest 31/31 + build` (`43` routes) **0 error**; Browser load & reload 16 lượt trên `/admin/products`, `/admin/categories`, `/admin/orders`, `/admin/users` Desktop Light & Mobile `390×844` Dark **0 lỗi console/hydration/HTTP >= 400/broken images/overflow**, đã tắt `:8081/:3001`)*
  - Bọc `useMounted()` cho `isAdmin` trên cả 6 màn Admin (`admin-products-view.tsx`, `admin-categories-view.tsx`, `admin-orders-view.tsx`, `admin-users-view.tsx`, `admin-vouchers-view.tsx`, `admin-reviews-view.tsx`) và `AdminStockAlertsPanel`.
  - *Nghiệm thu*: Frontend Gate PASS; Browser load & reload `/admin/categories`, `/admin/orders`, `/admin/users`, `/admin/products` Desktop Light & Mobile Dark 0 lỗi console/hydration/overflow.

- [x] **F22-3 [P1] — Round 22 Full Regression Sweep & Verification** *(Done: Backend `153/153` PASS, Frontend `Vitest 31/31 + build` (`43` routes) **0 error**, Playwright `npm run test:e2e` **7/7 PASS**, Browser spot-check `/account`, `/track-order`, `/admin`, `/admin/orders` Desktop Light & Mobile `390×844` Dark **0 lỗi console/hydration/HTTP >= 400/broken images/overflow**, đã tắt sạch `:8081/:3001` và reset `SIMMEN_DB.sql` + `SimmenDbConnectionTest` `2/2` PASS)*
  - Chạy trọn bộ Backend `mvnw test`, Frontend Gate, `npm run test:e2e`, Browser spot check, tắt sạch `:8081/:3001` và reset DB `SIMMEN_DB.sql`.

---

## Round 23 — Đã Hoàn Tất (`F23-1`..`F23-2`)

Kết quả rà soát 7 trụ cột sau Round 22 (`F22-1`..`F22-3`):
- **Điểm mạnh đã đạt**: `153/153` Backend test PASS, `31/31` Vitest PASS, `43` routes sạch, `7/7` E2E smoke PASS, Account + Track Order + Admin Studio hydration ổn định.
- **Khoảng trống thực tế xử lý ở Round 23**:
  1. **PDP Stock-Alert Email Clearing Bug & Storefront Hydration (`product-detail-client.tsx`, `product-card.tsx`, `navbar.tsx`)**: Ở `ProductDetailClient`, `stockEmail || auth?.user?.email` khiến khách đã đăng nhập không thể xóa trống input để nhập email khác vì khi rỗng sẽ tự nhảy lại email tài khoản; đồng thời `wishlistIds` và `useReducedMotion()` trên PDP / `ProductCard` / `Navbar` chưa bọc `useMounted()`, dễ lệch DOM nếu context hoặc media query resolve trước khi hydrate.
  2. **Regression Sweep**: Chạy đầy đủ Backend `mvnw test`, Frontend Gate, `npm run test:e2e`, Browser Desktop Light & Mobile Dark và reset DB sạch.

- [x] **F23-1 [P0] — PDP Stock Alert Email Editing Fix & Storefront Wishlist/Motion Hydration Hardening** *(Done: bổ sung `stockEmailTouched` + `useMounted()` cho `isWishlisted` và `prefersReduced` trong `product-detail-client.tsx`, `product-card.tsx` và `navbar.tsx`. Frontend `Vitest 31/31 + build` (`43` routes) **0 error**; Browser load & reload `/`, `/products`, `/products/24` Desktop Light & Mobile `390×844` Dark xác minh variant switching & wishlist **0 lỗi console/hydration/HTTP >= 400/broken images/overflow**, đã tắt `:8081/:3001`)*
  - Bổ sung `stockEmailTouched` + `useMounted()` cho `isWishlisted` và `prefersReduced` trong `product-detail-client.tsx`, `product-card.tsx` và `navbar.tsx`.
  - *Nghiệm thu*: Frontend Gate PASS; Browser load & reload `/`, `/products`, `/products/24` Desktop Light & Mobile Dark 0 lỗi console/hydration/overflow.

- [x] **F23-2 [P1] — Round 23 Full Regression Sweep & Verification** *(Done: Backend `153/153` PASS, Frontend `Vitest 31/31 + build` (`43` routes) **0 error**, Playwright `npm run test:e2e` **7/7 PASS**, Browser spot-check `/`, `/products`, `/products/24`, `/cart` Desktop Light & Mobile `390×844` Dark **0 lỗi console/hydration/HTTP >= 400/broken images/overflow**, đã tắt sạch `:8081/:3001` và reset `SIMMEN_DB.sql` + `SimmenDbConnectionTest` `2/2` PASS)*
  - Chạy trọn bộ Backend `mvnw test`, Frontend Gate, `npm run test:e2e`, Browser spot check, tắt sạch `:8081/:3001` và reset DB `SIMMEN_DB.sql`.

---

## Round 24 — Đã Hoàn Tất (`F24-1`..`F24-2`, Vòng Đánh Bóng Cuối Cùng)

Kết quả rà soát cuối cùng trước phát hành Production:
1. **Đồng bộ icon điều hướng Quiet Luxury & Mobile / Hydration Polish (`F24-1`)**: Chuyển toàn bộ 5 chuỗi `→` thô (`policies/page.tsx`, `brand-story-section.tsx`, `voucher-strip.tsx`, `wishlist-view.tsx`, `cart-page-view.tsx`) và 13 chỗ dùng `<ArrowRight />` trên 11 file sang `<ChevronRight strokeWidth={1.6} />` (`>`), đồng thời bọc `mounted` cho `showCaptcha` ở `login-form.tsx` và xếp hàng nút duyệt đánh giá xuống đáy card ở mobile `390px` trong `admin-reviews-view.tsx`.
2. **Chuẩn hóa URL đơn hàng trong Email & Kiểm chứng toàn diện (`F24-2`)**: Sửa `orderUrl` trong `EmailService.java` từ `/orders/{id}` thành `/account/orders/{id}` khớp App Router, bổ sung assertion trong `PasswordResetAndEmailTest.java`, chạy trọn bộ Backend/Frontend/Playwright/Browser E2E, dọn sạch `:8081/:3001` và reset DB.

- [x] **F24-1 [P0] — Unify ChevronRight Navigation Icons, Login Hydration & Mobile Review Card Polish** *(Done: thay toàn bộ 5 chữ `→` và 13 `<ArrowRight />` JSX sang `<ChevronRight strokeWidth={1.6} />`, giữ nguyên `e.key === "ArrowRight"` ở `product-gallery.tsx`; bọc `mounted` cho `showCaptcha` trong `login-form.tsx`; tách hàng nút duyệt ở mobile `390px` trong `admin-reviews-view.tsx`)*
- [x] **F24-2 [P1] — Align Email Order Links & Final Production Verification** *(Done: sửa `/account/orders/` trong `EmailService.java` + test `PasswordResetAndEmailTest.java`; Backend `mvnw test` **153/153 PASS**, Frontend `Vitest 31/31 + next typegen + eslint + tsc + build` (`43` routes) **0 error**, Playwright `test:e2e` **7/7 PASS**, Browser Desktop `1440×900` Light & Mobile `390×844` Dark **0 lỗi console/hydration/HTTP >= 400/broken images/overflow/literal `→`**, đã tắt `:8081/:3001`, reset `SIMMEN_DB.sql` + `SimmenDbConnectionTest` **2/2 PASS**)*

---

## Round 25 — Production Payment Gateway (`VietQR SePay + Admin Manual Confirm + VNPay Toggle`)

- [x] **F25-1 [P0] — VietQR Real-Time Webhook (SePay), Admin Manual Reconciliation & Configurable VNPay Gate** *(Done: cấu hình tài khoản MB `0349901691` / `HOANG THUYEN` & secret SePay trong `backend/.env.properties` ngoài Git; bổ sung `POST /api/v1/payments/vietqr-webhook` xác thực constant-time `Authorization: Apikey`, parse linh hoạt `SM<id>_<ref>` kể cả khi ngân hàng bỏ dấu `_`, kiểm tra chiều tiền vào/số tài khoản/số tiền `>= totalAmount` & idempotent; bổ sung `POST /api/v1/admin/orders/{id}/confirm-payment` (`ROLE_ADMIN`) kèm dialog đối soát thủ công ở `AdminOrdersView`; thêm cờ `VNPAY_ENABLED` + `GET /api/v1/payments/config` ẩn VNPay ở Checkout khi chưa ký hợp đồng và kiểm tra chặt `vnp_TransactionStatus=00` theo chuẩn VNPay 2.1.0. Backend `158/158 PASS`, Frontend `lint + tsc + Vitest 31/31 + build 43/43` 0 lỗi, `npm run test:e2e` `7/7 PASS`, Playwright Browser E2E `/checkout`, `/payment/[orderId]` tự nhảy biên lai qua Webhook SePay & `/admin/orders` xác nhận thủ công trên Desktop Light & Mobile `390×844` Dark **0 lỗi**, đã tắt `:8081/:3001` và reset DB `SIMMEN_DB.sql` + `SimmenDbConnectionTest` PASS)*
- [x] **F25-2 [P0] — Payment Confirmation/Auto-Cancel Emails, SePay Duplicate Gateway Ref Guard & Env Docs Sync** *(Done: bổ sung `EmailService.sendPaymentReceived` / `renderPaymentReceivedHtml` chuẩn HTML thương hiệu SIMMEN + XSS escaping; thêm `existsByGatewayTransNoAndOrder_OrderIdNot` chặn tái sử dụng cùng `referenceCode` giữa 2 đơn trên Webhook SePay (`DUPLICATE_GATEWAY_REF`); kích hoạt email xác nhận thanh toán khi VNPay IPN / SePay Webhook / Admin confirm thành công và email hủy đơn khi auto-cancel quá hạn 15 phút; đồng bộ `backend/.env.example` & `.env.example`. Backend `mvnw test` **159/159 PASS**, `:8081/:3001` tắt sạch)*
- [x] **F25-3 [P0] — Docker Compose Production Env Sync, VNPay Production CSP & Deploy Docs** *(Done: đổi default `VIETQR_ACCOUNT_NAME=HOANG THUYEN` và truyền đủ `VIETQR_WEBHOOK_SECRET`, `VIETQR_WEBHOOK_CHECK_ACCOUNT`, `VNPAY_ENABLED`, `REGISTER_OTP_REQUIRED` trong `docker-compose.yml` & `backend/docker-compose.yml`; cập nhật `form-action` CSP ở `frontend/next.config.ts` thêm `https://pay.vnpayment.vn`; bổ sung hướng dẫn SePay Webhook / `VNPAY_ENABLED` / `REGISTER_OTP_REQUIRED` trong `docs/DEPLOY_FULLSTACK.md`. Frontend `Vitest 31/31 + eslint + tsc + next build 43/43` **0 error**)*

---

## Khung Deep-Audit Tự Sinh Round N+1 (7 Trụ Cột — Áp Dụng Khi Hết Round Hiện Tại)
Mỗi khi toàn bộ chặng trong Round hiện tại đã `[x]`, AI phải rà soát toàn diện mã nguồn + chạy thử E2E theo **7 trụ cột** dưới đây để tự đề xuất Round nâng cấp kế tiếp (`Round N+1`) gồm 3–5 chặng `[P0]`/`[P1]` cụ thể:
1. **Luxury UI/UX & Motion**: Tuân thủ `DESIGN.md`, tỉ lệ hình ảnh, khoảng trắng editorial, micro-interactions, Dark/Light contrast, responsiveness trên 390px & 1440px.
2. **API Contract & Type Safety**: Độ khớp DTO Java ↔ TypeScript, loại bỏ endpoint dư thừa hoặc kiểu `any`, chuẩn lỗi `ProblemDetail`.
3. **Performance & Core Web Vitals**: Chiến lược cache Next.js 16, tối ưu ảnh, tránh N+1 query JPA, index SQL Server.
4. **Security & Data Integrity**: Bảo vệ CSRF/Session/Role, rate limit, transaction rollback, kiểm soát file upload, security headers.
5. **Resilience & Edge Cases**: Trải nghiệm khi hết hàng, merge giỏ Guest → User, voucher hết hạn/lượt, mất mạng/timeout, thông báo lỗi thân thiện.
6. **E-commerce Conversion & Admin DX**: Độ mượt của tìm kiếm `⌘K`, Quick Add size trên card, Smart Size Recommender, Mini Cart Drawer, Checkout 3 bước, Admin lọc thời gian & low-stock alerts.
7. **Production Launch Readiness**: Đủ trang tin cậy thương hiệu (`/showrooms`, `/about`, `/policies`, `/faq`, `/track-order`), 0 dead link/broken image, in hóa đơn (`@media print`), duyệt đánh giá, `/api/health` & SEO JSON-LD.
