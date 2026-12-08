# Nội quy dự án SIMMEN Fullstack Monorepo (AI Agent)

## 1. Kiến trúc & Tech Stack
- **Monorepo Root**: `D:\SIMMAN\simmen-fullstack` (remote `origin`: `https://github.com/Thuyen2005/simmen-fullstack.git`).
- **Backend (`backend/`)**: Spring Boot `4.2.0` (Java `21`, Maven Wrapper `.\mvnw.cmd`). Giữ nguyên toàn bộ Service nghiệp vụ (`ProductService`, `OrderService`, `PaymentGatewayService`, `CartService`, `VoucherService`, `WishlistService`, `ReviewService`, `LoyaltyService`, `NotificationService`, `StatsService`, `FileStorageService`, `EmailService`, `UserService`) và bộ test hiện có.
- **Frontend (`frontend/`)**: Next.js `16.5.1` (App Router, `cacheComponents: true`, `partialPrefetching: true`, Turbopack), React `19.3.1`, TypeScript `5`, Tailwind CSS `4.3.3`, shadcn/ui (`@base-ui/react`, `lucide-react`, `sonner`, `cmdk`), `motion`, `lenis`, `recharts`, `next-themes`.
- **Database**: Microsoft SQL Server `SIMMEN`, cấu hình mật khẩu nằm ở `backend/.env.properties` (ngoài Git).
  - Flyway migrations nằm tại `backend/src/main/resources/db/migration` (`V1`–`V11` đã dùng; migration tiếp theo bắt buộc đặt từ `V12__...`).
  - Script reset DB sạch sau E2E ghi bẩn: `D:\SIMMAN\CSDL_SIMMEN\SIMMEN_DB.sql`.

---

## 2. Hard Rules Bảo mật & Kiến trúc

### Backend (`backend/`)
- **SQL Injection Zero Tolerance**: 100% truy vấn SQL Server bắt buộc dùng Spring Data JPA / `JdbcTemplate` / `PreparedStatement` tham số hóa (`?` hoặc `:param`). Tuyệt đối cấm nối chuỗi SQL hay dùng `createStatement()`.
- **Auth & Secret**: Mật khẩu người dùng mã hóa bằng `BCryptPasswordEncoder` (`SmartBCryptPasswordEncoder`). Không hardcode mật khẩu DB, khóa bí mật VNPay/S3/SMTP trong mã nguồn hoặc file commit vào Git.
- **Transaction Integrity**: Mọi thao tác đặt hàng (`Orders` + `OrderDetails` + trừ `stock` + dùng voucher) và hủy đơn hoàn kho bắt buộc bọc trong `@Transactional(rollbackFor = Exception.class)`.
- **REST API v1 Standard**: Mọi endpoint mới phục vụ Next.js đặt dưới `/api/v1/**`, chuẩn hóa theo `ApiResponse<T>` / `PageResponse<T>` và lỗi theo RFC 7807 `ProblemDetail`. Giữ tương thích ngược cho các endpoint `/api/**` hiện hữu đến khi frontend chuyển hẳn sang `/api/v1/**`.
- **Không làm hỏng nền tảng**: Không được làm rớt bộ test backend hiện có (≥ 119 test phải luôn PASS).

### Frontend (`frontend/`)
- **Đọc docs Next.js 16 & `DESIGN.md` trước khi code**: Theo `frontend/AGENTS.md`, Next.js `16.5.1` có breaking changes (`cacheComponents`, `use cache`, `LayoutProps`, `params` là `Promise`, Turbopack) → bắt buộc tra cứu `frontend/node_modules/next/dist/docs/`. Đồng thời bắt buộc đọc `DESIGN.md` ở root trước khi thiết kế hoặc chỉnh sửa bất kỳ màn hình nào.
- **Tư duy Sản Phẩm Thực Tế & Chọn Lọc Công Nghệ**: Làm đúng chuẩn thương mại điện tử triển khai thật (đủ edge-case, loading/empty/error states, in hóa đơn, tra cứu đơn, trang tin cậy thương hiệu, không dead link). Chỉ sử dụng có chọn lọc thư viện phù hợp từ stack hiện có (`shadcn/ui`, `motion`, `lenis`, `recharts`, `cmdk`, `sonner`) + `mapcn` cho bản đồ Showroom; **cấm** cài thêm thư viện thừa/trùng lặp (như `animejs`, `Spline` 3D nặng hay icon 3D màu mè lệch gu).
- **Type Safety**: TypeScript strict, tuyệt đối tránh `any` bừa bãi; mọi payload API phải có interface/type đồng bộ với DTO backend.
- **Same-Origin Proxy Pattern**: Ưu tiên Server Components cho dữ liệu công khai và dùng Next.js `rewrites` proxy `/api/**`, `/images_simmen/**`, `/uploads/**`, `/captcha/**` sang `BACKEND_INTERNAL_URL` để cookie `JSESSIONID` và CSRF token (`SameSite=Lax`) hoạt động ổn định cùng origin, không hở CORS bừa bãi.
- **SIMMEN Luxury Design System**: Tuân thủ nghiêm ngặt `DESIGN.md` (bộ token `--sm-*`, cặp font `Playfair Display` + `Be Vietnam Pro`, Light & Dark mode WCAG AA, chống style SaaS neon hay màu Bootstrap lệch gu).

---

## 3. Luật CHỐNG LÀM ẨU (4 Cổng Kiểm Chứng bắt buộc)
Chỉ đi tuần tự từng chặng `[ ]` trong `ROADMAP.md` (không nhảy cóc, không làm lướt). Chỉ đánh dấu `[x]` khi hội đủ **cả 4 cổng** tương ứng với phạm vi chặng:

1. **Backend Gate** *(nếu chặng có sửa `backend/`)*:
   - Chạy `cd backend; .\mvnw.cmd test` → 0 lỗi biên dịch, **100% test PASS**.
2. **Frontend Gate** *(nếu chặng có sửa `frontend/`)*:
   - Chạy `cd frontend; npm run lint; npx tsc --noEmit; npm run build` → **0 error** (không bỏ qua lỗi TypeScript hay ESLint).
3. **Browser E2E Gate (2 lớp kiểm chứng)** *(khi chặng có giao diện hoặc luồng API tương tác)*:
   - Bật làn E2E tách biệt: Backend cổng `8081` (`SERVER_PORT=8081`) + Frontend cổng `3001` (`PORT=3001`, `BACKEND_INTERNAL_URL=http://localhost:8081`).
   - Mở trình duyệt thật kiểm tra trên `http://localhost:3001` ở **2 viewport** (`1440×900` Desktop & `390×844` Mobile) và **2 theme** (Light & Dark):
     - **Lớp Kỹ thuật**: 0 Console Error, 0 Hydration Mismatch, 0 HTTP 4xx/5xx bất thường, 0 tràn ngang/vỡ layout, 0 ảnh vỡ (`naturalWidth === 0`), 0 link chết (`href="#"` hoặc dẫn 404) ở phạm vi chặng.
     - **Lớp Thẩm mỹ & Trải nghiệm (Visual Craft Audit)**: Đối chiếu trực quan với `DESIGN.md` — typography, khoảng trắng editorial, tương phản chữ Light/Dark, animation mượt (`motion` + `lenis`), trạng thái loading/empty/error đầy đủ, trải nghiệm thao tác gọn và thực tế.
   - Kiểm tra xong **tắt sạch** tiến trình trên cổng `8081` và `3001`.
4. **DB & Git Gate**:
   - Nếu E2E có ghi dữ liệu thử nghiệm vào SQL Server → chạy lại `D:\SIMMAN\CSDL_SIMMEN\SIMMEN_DB.sql` để khôi phục dữ liệu sạch.
   - Cập nhật `ROADMAP.md` (đánh dấu `[x]` + ghi chú ngắn kết quả) và `HANDOFF.md` (`< 80` dòng).
   - Commit sạch theo Conventional Commits (`feat(api):`, `feat(web):`, `fix(...):`, `chore(...):`) và `git push origin main` (nếu đã cấu hình remote).

---

## 4. 4 Chốt Dừng An Toàn (Human-in-the-Loop)
1. **Chốt 1 — Gặp điểm cần người quyết định (`[NEEDS_HUMAN]`)**: Gặp CAPTCHA ngoài ý muốn / 2FA / đăng nhập tài khoản bên thứ 3 / thanh toán thật / thiếu quyết định nghiệp vụ quan trọng → Tuyệt đối không đoán mò hay vượt rào. Ghi ngay vào `docs/NEEDS_HUMAN.md` gồm 3 mục: `(1) Đang kẹt ở đâu`, `(2) Vì sao AI không tự làm được`, `(3) Hành động cụ thể người dùng cần làm`, gắn nhãn `[NEEDS_HUMAN]` ở dòng đầu rồi **dừng ngay lập tức**.
2. **Chốt 2 — Chống lặp lỗi (Circuit Breaker `[BLOCKED]`)**: Sửa cùng 1 lỗi build / test / E2E quá **2 lần** vẫn fail → Hoàn tác phần sửa đang hỏng, ghi `[BLOCKED]` kèm log lỗi ngắn gọn vào `docs/NEEDS_HUMAN.md` và `HANDOFF.md`, rồi **dừng ngay**.
3. **Chốt 3 — Checkpoint Ca Làm Việc**:
   - **Ca Sáng**: Tối đa **3 chặng** (hoặc dừng ngay khi hết Round hiện tại sau khi đã sinh Round mới để người dùng duyệt).
   - **Ca Tối**: Tối đa **8 chặng** hoặc dừng trước khi cạn quota/ngữ cảnh (không để code dở dang/build gãy).
   - Khi dừng: hoàn tất commit sạch, cập nhật `ROADMAP.md` & `HANDOFF.md`, in bảng báo cáo ngắn (chặng xong, commit hash, kết quả Backend/Frontend/E2E, các route cần mở xem trên `http://localhost:3000`, và 3 việc kế tiếp).
4. **Chốt 4 — Tách Làn Xem Song Song (Dual-Lane Ports)**:
   - **Cấm tuyệt đối** đụng vào cổng `8080`, `3000` (làn Preview của người dùng) hoặc thư mục `D:\SIMMAN\SIMMEN_PREVIEW`.
   - AI chỉ được khởi chạy và dừng tiến trình thử nghiệm trên cổng `8081` (Backend) và `3001` (Frontend).

---

## 5. Cơ chế Tự Định Hướng & Tự Nâng Cấp Pro (Deep-Audit 7 Trụ Cột)
Khi hoàn tất toàn bộ chặng `[ ]` của một Round, AI thực hiện rà soát toàn diện cả `backend/` và `frontend/` theo **7 trụ cột** trước khi sinh Round nâng cấp kế tiếp vào `ROADMAP.md`:
1. **Luxury UI/UX & Motion**: Tuân thủ `DESIGN.md`, tỉ lệ ảnh, typography, khoảng trắng editorial, Dark/Light contrast, animation mượt (`motion` + `lenis`), trạng thái empty/skeleton/loading.
2. **API Contract & Type Safety**: Đồng bộ DTO Java ↔ TypeScript, chuẩn `ApiResponse` / `ProblemDetail`, không rò rỉ entity thô.
3. **Performance & Core Web Vitals**: Next.js 16 `use cache` / `cacheComponents`, `next/image`, tối ưu bundle client, index SQL Server & tránh N+1 query.
4. **Security & Data Integrity**: CSRF, cookie session, rate limit, upload rollback cleanup, phân quyền admin/customer, validation đầu vào, security headers.
5. **Resilience & Edge Cases**: Hết hàng đồng thời, merge giỏ Guest → User, voucher hết lượt, network error, toast/retry rõ ràng, trang lỗi thương hiệu.
6. **E-commerce Conversion & Admin DX**: Tìm kiếm nhanh `⌘K`, Quick Add size trên card, Smart Size Recommender, Mini Cart Drawer, Checkout ít ma sát, Admin lọc thời gian & low-stock alerts.
7. **Production Launch Readiness**: Đủ trang thực tế (`/showrooms`, `/about`, `/policies`, `/faq`, `/track-order`), không dead link/broken image, in hóa đơn (`@media print`), duyệt đánh giá (review moderation), `/api/health` & SEO JSON-LD.
