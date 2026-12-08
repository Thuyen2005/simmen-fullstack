# SIMMEN Menswear — Lộ Trình Triển Khai Thực Tế & Tái Thiết Kế Noir–Flame (Phase P8: M0 → M6)

> Tài liệu kiến trúc & lộ trình kỹ thuật chi tiết để đưa **SIMMEN Spring Boot** (`d:\SIMMAN\SIMMEN_SPRING`) từ bản hoàn thiện nội bộ lên chuẩn **thương mại điện tử thời trang nam triển khai thực tế (Production Go-Live)**. Mọi chặng `M0 → M6` đều có schema SQL Server cụ thể, kiến trúc Java/Spring Boot, tiêu chuẩn UI/UX tham chiếu trực tiếp từ 8 ảnh trong `D:\SIMMAN\Giao diện tham khảo\`, và tiêu chí nghiệm thu bắt buộc.

---

## 1. Quy Chuẩn Vận Hành Tự Động (`/goal`) & Kỷ Luật Bất Biến

Để đảm bảo AI hoặc kỹ sư làm việc xuyên suốt không làm ẩu, không bỏ sót kiểm thử và không mất tiến độ khi gián đoạn ngữ cảnh:

1. **Phạm vi Workspace**: Chỉ chỉnh sửa mã nguồn trong `d:\SIMMAN\SIMMEN_SPRING`. Tuyệt đối **không** đụng `d:\SIMMAN\Nhom4` hoặc `d:\SIMMAN\SIMMEN_JAVA`.
2. **Bảo mật & Dữ liệu**:
   - 100% truy vấn SQL/JPQL phải tham số hóa (`@Param` / `PreparedStatement`), không nối chuỗi `createStatement()`.
   - Không hardcode mật khẩu DB, SMTP hoặc Secret Key thanh toán trong Git (luôn đọc từ `.env.properties` hoặc biến môi trường).
3. **Vòng lặp 1 Chặng = 1 Nghiệm Thu = 1 Git Commit**:
   - Không nhảy chặng khi chặng trước chưa đạt chuẩn.
   - Kết thúc mỗi chặng bắt buộc:
     1. Chạy `.\mvnw.cmd test` → **100% PASS** (không skip, không nới lỏng assertion).
     2. Chạy server kiểm thử trên cổng riêng `--server.port=8081` (không tắt cổng `8080` của người dùng), kiểm chứng trực quan bằng trình duyệt thật ở cả **Desktop + Mobile** và **Light + Dark Mode** (kiểm tra `naturalWidth > 0`, contrast, 0 lỗi Console, 0 tràn ngang).
     3. Dọn process cổng `8081`, khôi phục DB sạch nếu kiểm thử làm bẩn dữ liệu, cập nhật dấu `[x]` vào [`docs/tasks/todo.md`](tasks/todo.md), và `git commit` qua hook `verify-spring.ps1`.
4. **Cơ chế dừng an toàn khi gần cạn token**:
   - Chặng nào đã xong đều đã nằm trong Git + `docs/tasks/todo.md`. Lượt `/goal` tiếp theo chỉ cần đọc 2 file này để chạy tiếp đúng chặng kế tiếp `[ ]`.

---

## 2. Hệ Thống Thiết Kế Noir–Flame v3.0 (Chắt lọc từ 8 Ảnh Tham Khảo)

### 2.1. Bảng màu chuẩn Noir–Flame (Trích xuất từ ảnh số 8 — Fluxora)
| Token CSS | Light Mode | Dark Mode | Vai trò & Quy chuẩn WCAG 2.1 AA |
|---|---|---|---|
| `--sm-obsidian` | `#010002` | `#010002` | Đen sâu làm nền Hero, Header tối, Footer và nút tối Light Mode |
| `--sm-flame` | `#D23800` | `#D23800` | Cam cháy chủ đạo cho nút CTA chính, viền nhấn, hiệu ứng hào quang Hero, thanh tiến độ |
| `--sm-flame-hover` | `#B53000` | `#E3460C` | Trạng thái hover CTA chính |
| `--sm-flame-ink` | `#B53000` | `#FF6B35` | Màu chữ/icon cam trên nền tương ứng (Light `>= 5.1:1`, Dark `>= 6.8:1`) |
| `--sm-ivory` | `#FEFCFA` | `#010002` | Màu nền trang tổng thể (Trắng sứ ấm ở Light, Đen Obsidian ở Dark) |
| `--sm-surface` | `#FFFFFF` | `#111014` | Bề mặt thẻ sản phẩm, card nội dung, modal, drawer |
| `--sm-surface-subtle` | `#F6F2EE` | `#1B191F` | Nền phụ vùng ảnh studio, input readonly, header bảng |
| `--sm-border` | `#E8E0DA` | `#2B2730` | Viền card, đường phân cách (>= 3:1 khi cần nhận diện control) |
| `--sm-text` | `#010002` | `#FEFCFA` | Văn bản chính |
| `--sm-muted` | `#524E4B` | `#B8B0AA` | Văn bản phụ đạt độ tương phản AA |

- Kết hợp `<meta name="color-scheme" content="light dark">` + `:root[data-theme="dark"]` + Bootstrap 5.3 `[data-bs-theme="dark"]` + script inline chống chớp trắng (FOUC) đặt ngay trong `<head>` theo chuẩn **Modern Web Guidance**.

### 2.2. Tinh hoa UX chắt lọc từ Shopee (ảnh 1–3) & Nô Tì (ảnh 4–7)
> **Nguyên tắc "Có Gu"**: Áp dụng cấu trúc tiện ích thân quen với người dùng Việt nhưng **loại bỏ** banner rác, flash-sale nhấp nháy hay minigame rối mắt, giữ trọn vẻ lịch lãm của thương hiệu thời trang nam.

1. **Hero Editorial Đen–Cam (Ảnh 8)**: Nền `#010002` + vầng sáng `#D23800` nhẹ, tiêu đề `Playfair Display` kết hợp điểm nhấn *serif italic* tiếng Việt (`#FF6B35`), nút CTA dạng pill, và cụm thẻ kính tối mờ (`glass KPI cards`).
2. **Công tắc giao diện `Sáng / Tối / Hệ thống` (Ảnh 7 — Nô Tì)**: Pill chọn theme trong Hồ sơ cá nhân + nút chuyển nhanh gọn trên Navbar, lưu `localStorage('simmen-theme')`.
3. **Trung tâm Tài khoản & Đơn hàng (Ảnh 2 — Shopee)**: Trên `/profile` hiển thị dải 4 trạng thái đơn hàng có badge số lượng thực (`Chờ xác nhận` / `Đang giao` / `Hoàn thành` / `Đã hủy`).
4. **Kho Voucher dạng Thẻ Vé (Ảnh 6 — Nô Tì)**: Trang `/vouchers` hiển thị mã giảm giá dạng vé khuyết cạnh có thanh tiến độ lượt dùng và nút 1 chạm áp thẳng vào Checkout.
5. **Trung tâm Thông báo Đơn hàng (Ảnh 1 — Shopee)** + **Tích điểm thành viên SIMMEN Points (Ảnh 4–5 — Nô Tì)**: Chuông thông báo trạng thái đơn tự động trên Navbar và cộng `1%` điểm khi đơn hoàn thành để quy đổi Voucher.

---

## 3. Chi Tiết Kỹ Thuật 7 Chặng Go-Live (`M0 → M6`)

### Chặng M0 — Chuẩn hóa Skill & Tài liệu Kiến trúc
- **Mục tiêu**: Cài `googlechrome/modern-web-guidance@modern-web-guidance`, đọc chuẩn kỹ thuật mới nhất về Dark Mode, Contrast và Image Priority; khóa lộ trình trong `docs/GO_LIVE_MASTER_PLAN.md` và `docs/tasks/todo.md`.
- **Nghiệm thu**: Skill cài đặt thành công; 2 file tài liệu đầy đủ, commit sạch.

---

### Chặng M1 — Lột xác Noir–Flame (`#010002` / `#D23800` / `#FEFCFA`), Dark/Light Mode & Bộ Ảnh Studio Thực Tế
- **Mục tiêu**: Thay toàn bộ bộ ảnh minh họa vector phẳng (`646.8 KB`) bằng bộ ảnh chụp thời trang nam studio thực tế có gu cho toàn bộ 24 sản phẩm (`sp01.jpg` → `sp24.jpg` + `default.jpg`), chuyển sang bảng màu Noir–Flame và hỗ trợ chuyển đổi `Sáng / Tối / Hệ thống` mượt mà không FOUC.
- **Ảnh & LCP**:
  - Tạo 24 ảnh editorial studio chuẩn tỉ lệ `4:5` (`800x1000`, JPEG chất lượng `82`, dung lượng tối ưu `~45–110 KB/ảnh`).
  - Bật `spring.web.resources.chain.strategy.content.paths=/assets/**,/images_simmen/**` trong `application.properties` để trình duyệt tự động nhận ảnh mới qua content hash mà không cần xóa cache thủ công.
  - Slide 1 Hero giữ `fetchpriority="high" decoding="sync"`; Slides 2–3 dùng `loading="lazy" fetchpriority="low"` theo Modern Web Guidance.
- **Giao diện & CSS**:
  - Cập nhật `favicon.svg` (`#010002` + `#D23800`/`#FEFCFA`).
  - Nâng cấp `simmen.css` với token Noir–Flame và đầy đủ biến `[data-theme="dark"]` + `color-scheme`.
  - Cập nhật `fragments/layout.html` (inline bootstrap theme + menu `Sáng / Tối / Hệ thống`), `home.html` (Hero kiểu ảnh 8 + Atelier thích ứng Dark Mode), `profile.html` (Segmented pill chọn giao diện), `admin/fragments/admin-layout.html`, và `simmen-ui.js` (`initThemeSwitcher()`).
- **Nghiệm thu**: `.\mvnw.cmd test` PASS (thêm test kiểm tra theme bootstrap, asset hash ảnh, `/images_simmen/sp21.jpg` HTTP 200); Browser E2E Desktop + Mobile kiểm tra cả Light và Dark mode đều rõ nét, không vỡ chữ, không lỗi Console.

---

### Chặng M2 — Flyway DB Migration, Biến Thể SKU (Size/Màu) & Multi-Image Gallery
- **Mục tiêu**: Chấm dứt việc chạy tay file SQL khi nâng cấp schema; quản lý tồn kho chính xác theo từng biến thể `(productId, size, colorName)` thay vì gộp 1 số `stock` chung, đồng thời hỗ trợ nhiều góc ảnh trên trang chi tiết sản phẩm.
- **Schema SQL Server (`src/main/resources/db/migration/`)**:
  - `V1__baseline_schema.sql`: Baseline 8 bảng + 2 view hiện tại (`Categories`, `Products`, `Users`, `Orders`, `Vouchers`, `Wishlists`, `ProductReviews`, `OrderDetails`, `View_OrderDetails`, `View_DailyRevenue`), cấu hình `spring.flyway.baseline-on-migrate=true` cho DB sẵn có.
  - `V2__variants_and_gallery.sql`:
    - Bảng `dbo.ProductVariants (variantId PK, productId FK, sku VARCHAR(50) UNIQUE, size VARCHAR(10), colorName NVARCHAR(40), colorHex VARCHAR(7), stock INT CHECK (stock >= 0), priceOverride BIGINT NULL, active BIT DEFAULT 1, CONSTRAINT UQ_Variant UNIQUE(productId, size, colorName))`.
    - Bảng `dbo.ProductImages (imageId PK, productId FK ON DELETE CASCADE, imageUrl NVARCHAR(255), altText NVARCHAR(150), sortOrder INT DEFAULT 0, isPrimary BIT DEFAULT 0)`.
    - Bổ sung cột `variantId INT NULL` vào `dbo.OrderDetails` để ghi nhận chính xác SKU đã bán; backfill biến thể mặc định từ `Products.sizeList` & `Products.stock` và đồng bộ `Products.stock = SUM(variants.stock)`.
- **Backend & Frontend**:
  - Entity `ProductVariant`, `ProductImage`, cập nhật `CartItem`, `CartService`, `OrderService` (atomic `UPDATE ProductVariants SET stock = stock - ? WHERE variantId = ? AND stock >= ?` và hoàn kho đúng `variantId` khi hủy đơn).
  - `product-detail.html`: Gallery thumbnail nhiều góc chụp + chọn Màu/Size trực quan hiển thị đúng tồn kho từng biến thể (disable size hết hàng).
  - `admin/products.html` & `AdminProductController`: Tab quản lý biến thể SKU và upload nhiều ảnh sản phẩm.
- **Nghiệm thu**: Integration test kiểm tra mua cùng lúc 2 biến thể khác nhau & rollback khi vượt kho biến thể; Browser E2E chọn size hết hàng bị chặn, Admin sửa tồn kho SKU.

---

### Chặng M3 — Trung Tâm Tài Khoản Pro (UX Shopee / Nô Tì)
- **Mục tiêu**: Biến trải nghiệm khách hàng thành thói quen quay lại mua lặp lại mà vẫn giữ phong cách tối giản.
- **Schema (`V3__account_hub_loyalty.sql`)**:
  - Bảng `dbo.Notifications (notificationId PK, userId FK, title NVARCHAR(120), message NVARCHAR(300), type VARCHAR(20), linkUrl VARCHAR(200), isRead BIT DEFAULT 0, createdAt DATETIME DEFAULT GETDATE())`.
  - Bảng `dbo.LoyaltyTransactions (txId PK, userId FK, orderId INT NULL, pointsDelta INT, reason NVARCHAR(120), createdAt DATETIME DEFAULT GETDATE())` + cột `loyaltyPoints INT NOT NULL DEFAULT 0` trên `dbo.Users`.
- **Backend & Frontend**:
  - `/profile`: Hiển thị thanh 4 trạng thái đơn hàng kèm số lượng đếm (`countByUserIdAndStatus`), tổng điểm `SIMMEN Points` & lịch sử cộng/đổi điểm.
  - `/vouchers`: Giao diện thẻ vé (ticket cards) lọc còn hạn/hết lượt, lưu vào session hoặc bấm **"Dùng ngay"** chuyển thẳng sang `/checkout?voucher=...`.
  - `/notifications` + chuông thông báo trên Header + `POST /api/notifications/read-all`: Tự tạo thông báo khi đặt đơn, Admin duyệt giao hàng, hoàn thành hoặc hủy đơn.
  - Khi đơn chuyển sang `STATUS_COMPLETED` (`2`), tự động cộng `floor(totalAmount / 1000)` hoặc `1%` điểm; cho phép đổi điểm lấy mã Voucher cá nhân hóa một lần.
- **Nghiệm thu**: Test chống IDOR đọc/đánh dấu thông báo của người khác; test chỉ cộng điểm 1 lần khi đơn hoàn thành; E2E kiểm chứng toàn bộ luồng thông báo & Kho Voucher.

---

### Chặng M4 — Thanh Toán Online Thực Chiến (VietQR + VNPay Sandbox & IPN Webhook)
- **Mục tiêu**: Mở rộng ngoài COD, cho phép khách chuyển khoản QR ngân hàng hoặc cổng VNPay an toàn tuyệt đối (idempotent + auto-cancel nếu không thanh toán).
- **Schema (`V4__payment_transactions.sql`)**:
  - Bảng `dbo.PaymentTransactions (paymentTxId PK, orderId FK UNIQUE, provider VARCHAR(20), txnRef VARCHAR(64) UNIQUE, idempotencyKey VARCHAR(64) UNIQUE, amount BIGINT, status VARCHAR(20), gatewayTransNo VARCHAR(64) NULL, rawPayload NVARCHAR(MAX) NULL, expiresAt DATETIME, paidAt DATETIME NULL, createdAt DATETIME DEFAULT GETDATE())`.
  - Bổ sung `paymentStatus VARCHAR(20) NOT NULL DEFAULT 'UNPAID'` (`UNPAID`, `PENDING`, `PAID`, `FAILED`, `EXPIRED`) trên `dbo.Orders`.
- **Backend & Frontend**:
  - `checkout.html`: Radio chọn `COD` / `VIETQR` / `VNPAY`.
  - Trang `/payment/{orderId}`: Hiển thị mã VietQR (chuẩn Napas/VietQR URL) + đồng hồ đếm ngược 15 phút + tự poll `/api/payments/{orderId}/status` mỗi 5 giây.
  - `PaymentGatewayService` & `PaymentWebhookController`:
    - Tạo URL VNPay sandbox có chữ ký HMAC-SHA512; webhook IPN `/api/payments/vnpay-ipn` và `/api/payments/vnpay-return` kiểm tra chữ ký + kiểm tra số tiền + idempotent (`UPDATE ... WHERE status = 'PENDING'`).
  - `@Scheduled(fixedDelay = 60000)` tự hủy các đơn `VIETQR/VNPAY` quá `expiresAt` mà vẫn `PENDING`, hoàn trả kho SKU (`ProductVariants`) và hoàn lượt Voucher nguyên tử.
- **Nghiệm thu**: Unit test ký/xác thực HMAC-SHA512, test gửi trùng IPN 2 lần chỉ ghi nhận 1 lần, test auto-cancel hoàn kho; E2E đặt đơn VietQR/VNPay Sandbox.

---

### Chặng M5 — Quên Mật Khẩu & Email Giao Dịch Bất Đồng Bộ
- **Mục tiêu**: Hoàn thiện vòng đời tài khoản (tự khôi phục mật khẩu) và gửi thông báo giao dịch chuyên nghiệp qua email.
- **Schema (`V5__password_reset_tokens.sql`)**:
  - Bảng `dbo.PasswordResetTokens (tokenId PK, userId FK ON DELETE CASCADE, tokenHash CHAR(64) UNIQUE, expiresAt DATETIME, usedAt DATETIME NULL, createdAt DATETIME DEFAULT GETDATE())`.
- **Backend & Frontend**:
  - `spring-boot-starter-mail`: `EmailService` dùng `@Async` + Thymeleaf HTML email templates (`templates/mail/order-confirmation.html`, `order-status.html`, `reset-password.html`).
  - Thêm dịch vụ **Mailhog** (`image: mailhog/mailhog`, SMTP `1025`, Web UI `8025`) vào `docker-compose.yml` để kiểm thử email thật trong môi trường local mà không lộ dữ liệu ra ngoài.
  - Luồng `/forgot-password` (luôn trả về thông báo trung tính tránh lộ email tồn tại hay không) → `/reset-password?token=...` (hash SHA-256 đối chiếu DB, kiểm tra hết hạn 15 phút & dùng 1 lần, băm BCrypt mật khẩu mới).
- **Nghiệm thu**: Test token hết hạn, token sai, token đã dùng đều bị từ chối; test reset thành công & đăng nhập lại được bằng mật khẩu mới; E2E kiểm chứng.

---

### Chặng M6 — Hạ Tầng Production Ready (Storage, Rate Limit, HTTPS Caddy & CI/CD)
- **Mục tiêu**: Bảo vệ hệ thống trước tải thật/tấn công spam và tự động hóa kiểm thử + triển khai HTTPS.
- **Thành phần kỹ thuật**:
  1. **Storage Abstraction (`StorageService`)**: Interface tách `LocalDiskStorageService` (profile mặc định/dev) và `S3CompatibleStorageService` (AWS S3 / Cloudflare R2 cho profile `prod` — cấu hình qua env `S3_ENDPOINT`, `S3_BUCKET`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`).
  2. **Rate Limiting Filter**: Bộ lọc trượt theo IP (sử dụng `ConcurrentHashMap`/token bucket gọn nhẹ, không phụ thuộc Redis nếu chưa chạy cluster) cho `/login`, `/register`, `/forgot-password`, `/product-detail/*/reviews`, `/api/**` trả về HTTP `429 Too Many Requests`.
  3. **Reverse Proxy HTTPS (`deploy/Caddyfile` + `docker-compose.yml`)**: Caddy tự cấp chứng chỉ TLS Let's Encrypt, reverse proxy vào app `8080`, nén zstd/gzip và bảo mật header.
  4. **CI/CD (`.github/workflows/ci.yml`)**: Tự động build Maven JDK 21, chạy toàn bộ test, kiểm tra secret scan mỗi khi push/PR vào `main`.
- **Nghiệm thu**: Test Rate Limit trả `429` khi vượt ngưỡng; test `LocalDiskStorageService`; xác thực `docker compose config`; tổng duyệt Regression E2E toàn bộ Storefront + Admin trên Desktop & Mobile (Light & Dark).
