# HANDOFF — SIMMEN Fullstack Monorepo

## Trạng thái hiện tại
- **Round 11–25 hoàn tất 100%** — đã nâng cấp xong **Cổng thanh toán thực tế VietQR (SePay Webhook + Admin Đối soát thủ công) & Cờ bật/tắt VNPay**:
  - **VietQR (MB `0349901691` — `HOANG THUYEN`)**:
    - Tự động gạch nợ qua `POST /api/v1/payments/vietqr-webhook` (xác thực `Authorization: Apikey <VIETQR_WEBHOOK_SECRET>` constant-time, hỗ trợ nội dung chuyển khoản chuẩn `SIMMEN SM...` lẫn trường hợp ngân hàng bỏ `_`/thêm chữ, kiểm tra tiền vào, số tài khoản, số tiền `>= totalAmount`, chống tái sử dụng `gatewayTransNo` giữa 2 đơn khác nhau `DUPLICATE_GATEWAY_REF`, idempotent).
    - Dự phòng đối soát thủ công bởi Admin qua `POST /api/v1/admin/orders/{id}/confirm-payment` (`ROLE_ADMIN`) và card **Đối soát thanh toán** trong `AdminOrdersView` (nhập mã giao dịch ngân hàng + ghi chú).
  - **Email Giao Dịch Thanh Toán & Auto-Cancel**:
    - Bổ sung `EmailService.sendPaymentReceived` (HTML thương hiệu SIMMEN, link `/account/orders/{id}`, escape XSS) kích hoạt khi VNPay IPN, SePay Webhook hoặc Admin xác nhận thành công; kích hoạt `sendOrderStatusUpdated` khi đơn quá hạn 15 phút tự hủy hoàn kho.
    - Đồng bộ biến môi trường (`VIETQR_ACCOUNT_NAME=HOANG THUYEN`, `VIETQR_WEBHOOK_SECRET`, `VIETQR_WEBHOOK_CHECK_ACCOUNT`, `VNPAY_ENABLED`, `REGISTER_OTP_REQUIRED`) trong `.env.example`, `backend/.env.example`, `docker-compose.yml`, `backend/docker-compose.yml`, `docs/DEPLOY_FULLSTACK.md`, và thêm `https://pay.vnpayment.vn` vào CSP `form-action` (`frontend/next.config.ts`).
  - **VNPay 2.1.0**: Bổ sung kiểm tra `vnp_TransactionStatus=00`, cấu hình cờ `VNPAY_ENABLED` (`GET /api/v1/payments/config`) để tự ẩn VNPay ở `/checkout` khi chưa ký Merchant (`VNPAY_ENABLED=false` trong `.env.properties` & `application-prod.properties`).
  - **Cô lập test & bảo mật**: Cấu hình thật nằm ngoài Git tại `backend/.env.properties`; `backend/pom.xml` cô lập `VNPAY_ENABLED=true`, `PAYMENT_SANDBOX_CONFIRM=true`, `MAIL_ENABLED=false` cho Maven tests.
- **Kiểm chứng gần nhất**:
  - Backend: `.\mvnw.cmd test` **159/159 PASS** (0 failures, 0 errors).
  - Frontend: `eslint`, `tsc --noEmit`, `Vitest 31/31`, `next build` (`43/43` routes) **0 lỗi**.
  - E2E & Browser Audit (`:8081/:3001`): `npm run test:e2e` **7/7 PASS**; Playwright verified `/checkout`, `/payment/[orderId]` tự nhận biên lai qua Webhook SePay, và `/admin/orders` xác nhận thủ công trên Desktop `1440×900` Light & Mobile `390×844` Dark **0 lỗi**.
  - Làn E2E `:8081/:3001` đã tắt sạch (`STOPPED`) và DB đã reset sạch bằng `SIMMEN_DB.sql` (`SimmenDbConnectionTest` PASS).

## Lưu ý cấu hình SePay khi lên mạng
- Đường dẫn Webhook: `POST https://<domain-cua-ban>/api/v1/payments/vietqr-webhook`
- Kiểu xác thực: `API Key` (`Authorization: Apikey <VIETQR_WEBHOOK_SECRET>` — lấy giá trị từ `backend/.env.properties`).

## Lệnh khởi chạy xem trực tiếp (Preview cho người dùng)
- `powershell -ExecutionPolicy Bypass -File scripts\dev-preview.ps1` (Backend `:8080` + Frontend `:3000`).
