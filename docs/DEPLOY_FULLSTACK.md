# Hướng Dẫn Triển Khai Fullstack — SIMMEN Menswear

Tài liệu hướng dẫn vận hành đồng bộ **SQL Server + Spring Boot 4.2 Backend + Next.js 16 Frontend** cho cả môi trường Local Preview, E2E tách làn và Production Docker Compose.

---

## 1. Yêu Cầu Hệ Thống

- **Local phát triển**: Java 21, Maven Wrapper (`./mvnw`), Node.js 22+, SQL Server 2022 (`SIMMEN`).
- **Container Production**: Docker Engine + Docker Compose v2 (`docker compose`).

---

## 2. Chạy Local Theo 2 Làn Tách Biệt

### Làn A — Preview Người Dùng (`:8080` + `:3000`)
```powershell
.\scripts\dev-preview.ps1 -Action start
```
- Frontend Storefront: `http://localhost:3000`
- Backend REST API: `http://localhost:8080` (`BACKEND_INTERNAL_URL=http://localhost:8080`)
- Healthcheck Next.js: `http://localhost:3000/api/health`
- Tắt làn preview:
```powershell
.\scripts\dev-preview.ps1 -Action stop
```

### Làn B — E2E Kiểm Thử Tự Động (`:8081` + `:3001`)
```powershell
.\scripts\e2e-servers.ps1 -Action start
# ... chạy Playwright / kiểm thử trên http://localhost:3001 ...
.\scripts\e2e-servers.ps1 -Action stop
```
> **Lưu ý**: E2E dùng `NEXT_DIST_DIR=.next-e2e` và tách cổng hoàn toàn khỏi `:8080/:3000`.

---

## 3. Chạy Fullstack Với Docker Compose

1. Tạo file `.env` tại root từ mẫu:
   ```bash
   cp .env.example .env
   ```
   Cập nhật tối thiểu `DB_SA_PASSWORD`, `VNPAY_HASH_SECRET`, `NEXT_PUBLIC_SITE_URL`, `ALLOWED_ORIGINS`.

2. Khởi động toàn bộ stack (`sqlserver` -> `backend` -> `frontend`):
   ```bash
   docker compose up -d --build
   ```
   Nếu cần SMTP test mail cục bộ (Mailhog UI tại `:8025`):
   ```bash
   docker compose --profile dev up -d --build
   ```

3. Kiểm tra sức khỏe container:
   ```bash
   docker compose ps
   curl -fsS http://localhost:3000/api/health
   curl -fsS http://localhost:8080/actuator/health
   ```

4. Dừng hệ thống (giữ nguyên dữ liệu volume `simmen_sql_data`):
   ```bash
   docker compose down
   ```

---

## 4. Sao Lưu & Khôi Phục Database (`SIMMEN`)

- **Khôi phục DB sạch (Windows Local)**:
  ```powershell
  sqlcmd -S localhost -U sa -P "<DB_PASSWORD>" -C -i D:\SIMMAN\CSDL_SIMMEN\SIMMEN_DB.sql
  ```
- **Khởi tạo DB trong container SQL Server lần đầu**:
  ```bash
  docker cp /path/to/SIMMEN_DB.sql simmen-sqlserver:/tmp/SIMMEN_DB.sql
  docker exec simmen-sqlserver /opt/mssql-tools18/bin/sqlcmd \
    -S localhost -U sa -P "<DB_SA_PASSWORD>" -C -i /tmp/SIMMEN_DB.sql
  ```
- **Sao lưu `.bak` từ container**:
  ```bash
  docker exec simmen-sqlserver /opt/mssql-tools18/bin/sqlcmd \
    -S localhost -U sa -P "<DB_SA_PASSWORD>" -C \
    -Q "BACKUP DATABASE [SIMMEN] TO DISK = N'/var/opt/mssql/simmen_backup.bak' WITH INIT"
  ```

---

## 5. Checklist Go-Live Production

1. **Secrets & HTTPS (`--profile prod-tls`)**: Đặt `DB_SA_PASSWORD` mạnh, `PAYMENT_SANDBOX_CONFIRM=false`, dùng cấu hình merchant thật cho `VNPAY_TMN_CODE`/`VNPAY_HASH_SECRET`. Cấu hình `SITE_DOMAIN` + `CADDY_EMAIL` trong `.env` và chạy `docker compose --env-file .env --profile prod-tls up -d --build` để Caddy (`deploy/Caddyfile`) cấp chứng chỉ HTTPS tự động (đẩy `/api/health`, `/api/internal/*`, giao diện web về `frontend:3000`; đẩy `/api/*`, `/uploads/*`, `/images_simmen/*`, `/captcha/*`, `/actuator/health` về `backend:8080`), kèm `NEXT_PUBLIC_SITE_URL=https://simmen.vn` và `ALLOWED_ORIGINS=https://simmen.vn`.
2. **Observability (`X-Request-Id` & Readiness)**: Backend tự gắn `X-Request-Id` vào MDC log (`[req=%X{requestId:-none}]`) và response header; `/api/health?strict=true` trả `503` nếu Backend chưa sẵn sàng (kèm `checks.backend.latencyMs` & `uptimeSeconds`).
3. **Media Storage**: Chuyển `STORAGE_PROVIDER=s3` (Cloudflare R2 / AWS S3) thay cho volume cục bộ nếu chạy multi-instance.
4. **Email & OTP Đăng Ký**: Đặt `MAIL_ENABLED=true` và cấu hình SMTP thật (Resend / SendGrid / SES). Đặt `REGISTER_OTP_REQUIRED=true` để bắt buộc xác thực OTP qua email khi đăng ký (mặc định tự theo `MAIL_ENABLED` nếu bỏ trống).
5. **Thanh Toán Thực Tế (VietQR SePay & Cờ VNPay)**:
   - **VietQR SePay Webhook**: Trỏ SePay về `POST https://<domain>/api/v1/payments/vietqr-webhook` với header xác thực `Authorization: Apikey <VIETQR_WEBHOOK_SECRET>`. Khai báo `VIETQR_ACCOUNT_NAME=HOANG THUYEN`, `VIETQR_WEBHOOK_SECRET=<secret_thật>`, và `VIETQR_WEBHOOK_CHECK_ACCOUNT=true` để lọc đúng tài khoản nhận tiền.
   - **VNPay Toggle**: Đặt `VNPAY_ENABLED=false` để ẩn phương thức VNPay trên `/checkout` khi chỉ dùng VietQR; khi có tài khoản Merchant thật mới bật `VNPAY_ENABLED=true` cùng `VNPAY_TMN_CODE`/`VNPAY_HASH_SECRET`/`VNPAY_PAY_URL=https://pay.vnpayment.vn/vpcpay.html`.
6. **Build Frontend Standalone**: `frontend/Dockerfile` tự đặt `DOCKER_BUILD=1` để kích hoạt `output: "standalone"` mà không gây lỗi symlink khi build trực tiếp trên Windows.
