# Kiến Trúc Hệ Thống & Lộ Trình Đưa SIMMEN Đến Chuẩn Production Thực Tế

Tài liệu này tổng hợp đánh giá chuyên sâu ở góc độ Principal Engineer về:
1. **Mức độ phù hợp của `greensock/gsap-skills` và `nateherkai/scroll-craft`** đối với nền tảng thương mại điện tử **SIMMEN**.
2. **Kiểm toán cấu trúc toàn bộ dự án `SIMMEN_SPRING`** (`config`, `security`, `controller`, `service`, `repository`, `entity`, `templates/static`, `Docker`) — điểm mạnh hiện có, các lỗ hổng thực tế đã được vá trong **Phase P5**, và những hạng mục Enterprise cần hạ tầng ngoài nếu triển khai thương mại thật.

---

## 1. Đánh giá chuyên sâu: `greensock/gsap-skills` vs `nateherkai/scroll-craft`

| Tiêu chí | `greensock/gsap-skills` | `nateherkai/scroll-craft` |
|---|---|---|
| **Bản chất** | Bộ quy chuẩn kỹ thuật chính chủ từ GreenSock cho GSAP 3 (`gsap-core`, `gsap-scrolltrigger`, `gsap-performance`): ưu tiên `transform`/`autoAlpha`, `gsap.matchMedia()`, batch reveal, không layout thrashing. | Bộ framework/skill cho **Scrollytelling Landing Page** (pin section dài, scroll-jacking, chữ chạy theo từng nhịp cuộn kiểu agency/showcase). |
| **Phù hợp với E-commerce SIMMEN?** | **RẤT PHÙ HỢP** khi dùng tiết chế theo phong cách *Quiet Luxury Editorial*. Tăng chiều sâu thị giác ở Hero Carousel, Batch Reveal thẻ sản phẩm và Parallax nhẹ ở lookbook **SIMMEN Atelier** mà vẫn giữ 60fps. | **KHÔNG PHÙ HỢP áp toàn trang**. Scroll-jacking hoặc pin section quá lâu làm khách mua hàng bị khựng khi lướt danh mục, cản trở thao tác Thêm vào giỏ / Thanh toán và dễ vỡ bố cục trên màn hình điện thoại nhỏ. |
| **Quyết định áp dụng** | **Đã cài đặt global** (`gsap-core`, `gsap-scrolltrigger`, `gsap-performance`) và triển khai trực tiếp vào `simmen-motion.js` với fallback `IntersectionObserver` khi offline hoặc `prefers-reduced-motion: reduce`. | **Không cài toàn cục**. Chỉ chắt lọc nguyên tắc *editorial pacing* (nhịp điệu tương phản nhẹ) cho khu vực `#smAtelierSection` trên Trang chủ. |

---

## 2. Phân tích cấu trúc toàn bộ dự án `SIMMEN_SPRING` (Audit từng tầng)

### Tầng 1: `vn.simmen.config` & `vn.simmen.security`
- **Điểm mạnh sẵn có:**
  - CSRF bật mặc định toàn hệ thống, tách riêng filter `LoginCaptchaFilter` sau 3 lần đăng nhập sai.
  - Mật khẩu mới dùng BCrypt qua `SmartBCryptPasswordEncoder`, vẫn tương thích tài khoản seed MD5 cũ và so sánh bằng `MessageDigest.isEqual` (constant-time).
- **Lỗ hổng đã vá trong Phase P5:**
  1. **Tài khoản cũ mãi giữ MD5**: `SmartBCryptPasswordEncoder` chưa implement `upgradeEncoding()` và `CustomUserDetailsService` chưa implement `UserDetailsPasswordService` -> người dùng seed cũ không tự nâng cấp lên BCrypt khi đăng nhập thành công. **Đã sửa:** Tự động nâng cấp MD5 -> BCrypt ngay trong luồng đăng nhập chuẩn của Spring Security.
  2. **Thiếu OWASP HTTP Security Headers**: Chưa cấu hình tường minh `X-Frame-Options: SAMEORIGIN`, `Referrer-Policy`, `Permissions-Policy`, và `sessionFixation().migrateSession()`. **Đã sửa** trong `SecurityConfig.java`.
  3. **API `/api/**` trả về 302 Redirect thay vì JSON `401`**: Khi người dùng chưa đăng nhập gọi AJAX tới endpoint được bảo vệ, mặc định formLogin redirect sang `/login` (HTML) gây khó xử lý ở JS. **Đã sửa:** `defaultAuthenticationEntryPointFor` cho `/api/**` trả JSON `401`, kết hợp `ApiExceptionHandler` (`@RestControllerAdvice`) trả JSON lỗi chuẩn hóa.

### Tầng 2: `vn.simmen.controller` & `vn.simmen.controller.api`
- **Điểm mạnh sẵn có:** Phân tách rõ Customer MVC, Admin MVC (`/admin/**`) và AJAX API (`/api/**`); dùng `MethodArgumentTypeMismatchException` gọn gàng.
- **Lỗ hổng đã vá trong Phase P5:**
  1. **N+1 SQL trên mọi request API/Captcha**: `@ControllerAdvice` trong `GlobalModelAttributes` luôn nạp `categories`, `currentUser`, `wishlistProductIds` ngay cả với `/api/products/suggest`, `/api/cart/**`, `/captcha/**`. **Đã sửa:** Chặn sớm bằng `isNonViewRequest(request)` + bật `@EnableCaching` & `@Cacheable("categories")` trên `CategoryService`.
  2. **Admin Orders chưa phân trang & thiếu tìm kiếm**: `/admin/orders` trước đây tải toàn bộ bảng đơn hàng (`findAll...`) kèm `details`, dễ chậm khi dữ liệu lớn dần. **Đã sửa:** Phân trang `Page<Order>` 10 đơn/trang, tìm kiếm theo mã đơn / tên / SĐT / `@username`, tính tổng số lượng sản phẩm bằng 1 batch query `SUM(quantity) GROUP BY orderId` (không dính cảnh báo Hibernate `HHH90003004`).
  3. **Thiếu In hóa đơn (Print Invoice) & SEO nền tảng**: Bổ sung nút **In hóa đơn** kèm `@media print` cho cả Khách hàng & Admin; thêm `/sitemap.xml` động, OpenGraph meta tags và `Schema.org/Product` JSON-LD an toàn qua Jackson.

### Tầng 3: `vn.simmen.service` & `vn.simmen.repository`
- **Điểm mạnh sẵn có:** `placeOrder` trừ kho nguyên tử `deductStockIfAvailable`, dùng `VoucherRepository.incrementUsageIfAvailable` chống race condition khi hết lượt mã giảm giá, và dùng `@Transactional(readOnly = true)` cho các hàm đọc.
- **Lỗ hổng đã vá trong Phase P5:**
  1. **Double-restore tồn kho khi 2 tab Admin hủy cùng lúc**: `updateOrderStatusByAdmin` trước đây gọi `order.setStatus(CANCELLED); saveAndFlush(order)` nên nếu 2 request song song đi qua kiểm tra `current` cùng lúc thì kho có thể bị hoàn 2 lần. **Đã sửa:** Dùng query nguyên tử `OrderRepository.updateStatusIfMatches(orderId, expectedStatus, newStatus)` — chỉ request nào cập nhật được `1` dòng mới hoàn kho.
  2. **Không hoàn lượt Voucher khi hủy đơn**: Khi khách hoặc Admin hủy đơn đã áp mã giảm giá, `usedCount` của `Voucher` không giảm lại, làm mất lượt khuyến mãi. **Đã sửa:** Bổ sung `VoucherRepository.decrementUsageByCode` và gọi qua `VoucherService.releaseVoucherIfUsed(...)` trong cả `cancelOrderByCustomer` và `updateOrderStatusByAdmin`.
  3. **Thiếu Structured Audit Log**: Bổ sung SLF4J Logger ghi lại các sự kiện nghiệp vụ quan trọng (đặt đơn, hủy đơn, chuyển trạng thái admin, nâng cấp mật khẩu BCrypt, thay đổi voucher).

### Tầng 4: `templates` / `static` (UI & Motion) & `Docker`
- **Nâng cấp trong Phase P5:**
  - Tích hợp **GSAP 3.12.7 + ScrollTrigger** vào `simmen-motion.js` với `gsap.matchMedia()`, thanh tiến độ cuộn vàng gold (`#smScrollProgress`), Hero Slide Choreography, `ScrollTrigger.batch()` cho thẻ sản phẩm & danh mục, và parallax tinh tế cho `#smAtelierSection` — tự động fallback về `IntersectionObserver` nếu không có CDN.
  - `Dockerfile` thêm tham số JVM tối ưu container (`-XX:MaxRAMPercentage=75.0 -XX:+UseG1GC`) và `docker-compose.yml` thêm `healthcheck` cho SQL Server (`condition: service_healthy`).

---

## 3. Lộ trình Go-Live thương mại quy mô lớn (Cần hạ tầng ngoài)

Những hạng mục dưới đây không nằm trong phạm vi code cục bộ nhưng là bước bắt buộc khi đưa SIMMEN lên môi trường thương mại có người dùng thật & dòng tiền thật:

1. **Quản trị Schema CSDL bằng Flyway/Liquibase**: Chuyển `SIMMEN_DB.sql` thành các file migration có version (`V1__init.sql`, `V2__vouchers_wishlist_reviews.sql`) thay vì chạy tay script SQL.
2. **Thanh toán trực tuyến thật (VNPay / MoMo / VietQR)**: Tích hợp cổng thanh toán có chữ ký HMAC SHA-512, IPN webhook, `Idempotency-Key` và job đối soát đơn treo quá 15 phút để tự hoàn kho.
3. **Lưu trữ ảnh trên Object Storage (Cloudflare R2 / AWS S3)**: Di chuyển ảnh upload từ thư mục local `./uploads` sang S3/R2 + CDN để có thể scale nhiều container app song song mà không mất ảnh.
4. **Thông báo giao dịch & Bảo mật mở rộng**: Tích hợp SMTP/Resend gửi email xác nhận đơn hàng & đặt lại mật khẩu, Rate Limiting (Bucket4j + Redis) cho `/login`, `/api/**`, và Redis HTTP Session nếu chạy đa node.
5. **CI/CD & Giám sát tập trung**: GitHub Actions chạy `mvnw test` + build Docker image + Trivy vulnerability scan, kết nối Prometheus/Grafana hoặc Sentry theo dõi lỗi real-time.

---

## 4. Đánh giá 6 Skill từ `/find-skills` & Nơi áp dụng vào SIMMEN (Phase P6)

| Skill được hỏi | Quyết định | Lý do & Nơi áp dụng thực tế trong `SIMMEN_SPRING` |
|---|---|---|
| `emilkowalski/skills@apple-design` (`359.8K` installs) | **ĐÃ CÀI & ÁP DỤNG** | Phản hồi tức thì `:active { transform: scale(0.97) }`, chuyển animation về compositor GPU (`transform` thay cho `width`/`left` ở `.sm-freeship-fill` và `.btn-shimmer::after`), làm mịn cảm giác bấm nút & kéo drawer. |
| `leonxlnx/taste-skill@design-taste-frontend` (`871.1K` installs) | **ĐÃ CÀI & ÁP DỤNG** | Quy tắc ảnh sạch không chữ đè/mô tả cắt ngắn bên dưới: thiết kế lại 6 thẻ `.sm-cat-bento` dạng studio card nền sáng tách ảnh `.sm-cat-media` và tiêu đề `.sm-cat-body`, xóa gradient đục che sản phẩm. |
| `vercel-labs/agent-skills@web-design-guidelines` + `impeccable` | **ĐÃ CÓ & ÁP DỤNG TRIỆT ĐỂ** | Rà soát & sửa toàn bộ lỗi từ 9 ảnh audit: bỏ 100% kicker/eyebrow badge thừa, sửa thứ tự heading (`h1→h2→h3`), đạt độ tương phản chữ/huy hiệu (`--sm-gold-ink: #7a5b1e`, `.sm-badge-stock-ok`, `.sm-footer-text`), `.sm-prose` `60ch`, padding chuẩn cho filter/tabs/bảng, bỏ hairline border thừa. |
| `microsoft/playwright-cli@playwright-cli` (`238.3K` installs) | **ĐÃ CÀI** | Sẵn sàng cho quy trình kiểm thử trình duyệt CLI / script hóa hồi quy E2E ngoài quy trình subagent browser tích hợp. |
| `wearescientist/awesome-design-md` (`1.6K` installs) | **KHÔNG CẦN CÀI** | Dự án đã có hệ thống Design System & Audit đầy đủ trong `PRO_AUDIT_AND_DESIGN_SYSTEM.md`, `impeccable`, `apple-design` và `design-taste-frontend`; cài thêm sẽ gây phình Context Window. |
| `leonxlnx/taste-skill@image-to-code` (`386K` installs) | **KHÔNG ÁP DỤNG** | Dùng để dựng lại HTML từ một ảnh mockup tĩnh; không cần thiết vì dự án đang tinh chỉnh hệ thống Thymeleaf + Bootstrap 5.3 có sẵn. |

---

## 5. Đánh giá & Triển khai Phase P7 (`lenis.dev`, `gsap`, `threejs`, `blender`, LCP & A11y)

| Công nghệ | Skill tương ứng | Kết quả áp dụng trong `SIMMEN_SPRING` |
|---|---|---|
| **GSAP + Lenis** | `greensock/gsap-skills` + `mengto/skills@cinematic-gsap-lenis-motion-system` (**Đã cài**) | Tích hợp `lenis@1.1.20` đồng bộ 1:1 với `ScrollTrigger.update` và `gsap.ticker` trên Desktop (`pointer: fine`), tắt trên thiết bị cảm ứng, tự `lenis.stop()` / `lenis.start()` khi mở/đóng Offcanvas Cart Drawer & Modal, và giữ Slide 1 Hero hiển thị ngay lập tức lúc initial paint để bảo vệ LCP. |
| **Three.js** | `cloudai-x/threejs-skills` | **Không cài / Không nhúng** theo Phương án A đã chốt để giữ tốc độ tải nhanh và phong cách Quiet Luxury Editorial trên mọi thiết bị. |
| **Blender** | `roble3/cc-blender-skill` / `affaan-m/ecc` | **Không cài** (chỉ là công cụ render/dựng 3D `.glb` offline ngoài runtime Spring Boot). |
| **LCP + A11y + Cache-Busting** | `/debug-optimize-lcp` + `/a11y-debugging` | Preload + `fetchpriority="high"` cho ảnh LCP (`HomeController`, `ProductDetailController`), `defer` Bootstrap JS, Skip Link `.sm-skip-link` + `#main-content` toàn trang Storefront, `aria-label` bảng giỏ hàng, và bật `ResourceUrlEncodingFilter` + `spring.web.resources.chain.strategy.content` gắn mã hash cho `/assets/**` để xóa triệt để lỗi dính cache 7 ngày. |
