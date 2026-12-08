# Hướng Dẫn Preview Song Song & Deploy Miễn Phí 100% — SIMMEN_SPRING

Dự án `SIMMEN_SPRING` dùng **Java 21 + Spring Boot + Flyway + Microsoft SQL Server 2022**. Dưới đây là 2 làn xem và deploy **0 đồng hoàn toàn**, giữ nguyên 100% database SQL Server hiện có.

---

## Làn 1 — Xem Song Song Trên Máy & Chia Sẻ Link Online (0đ, giữ nguyên 100% SQL Server local)

### 1. Xem web mượt ở cổng `8080` trong lúc AI sửa ở cổng `8081`
- Thư mục AI làm việc: `D:\SIMMAN\SIMMEN_SPRING` (test E2E trên cổng `8081`).
- Thư mục Preview riêng của bạn: `D:\SIMMAN\SIMMEN_PREVIEW` (chạy cố định trên cổng `8080`).
- Mỗi khi AI xong ca và commit vào `main`, bạn chỉ cần chạy 1 lệnh tại `D:\SIMMAN\SIMMEN_SPRING`:
  ```powershell
  .\scripts\sync-preview.ps1 -Restart
  ```
  Lệnh này kéo đúng commit ổn định sang `D:\SIMMAN\SIMMEN_PREVIEW` và khởi động lại web ở `http://localhost:8080` mà không làm vướng AI.

### 2. Mở xem trên điện thoại / gửi người khác xem (Cloudflare Quick Tunnel — 0đ)
- Chạy lệnh sau tại `D:\SIMMAN\SIMMEN_SPRING`:
  ```powershell
  .\scripts\share-preview-free.ps1
  ```
  *(Nếu thiếu file thực thi, thêm `-Install` để tự tải bản chính thức từ GitHub về `D:\SIMMAN\tools\cloudflared.exe`.)*
- Cloudflare sẽ cấp ngay một link HTTPS công khai dạng `https://....trycloudflare.com` (miễn phí, không cần thẻ, không giới hạn băng thông; chỉ hoạt động khi máy bạn đang bật cổng `8080`).

---

## Làn 2 — Deploy Cloud Miễn Phí 24/7 Khi Tắt Máy

> **Lưu ý kỹ thuật**: Render / Railway không có sẵn gói miễn phí cho SQL Server Docker (vì SQL Server cần ~2GB RAM). Do đó cần tách DB sang dịch vụ SQL Server miễn phí hoặc dùng gói sinh viên.

### Cách A (Khuyên dùng nếu có email sinh viên `.edu.vn`): Azure for Students
- **Chi phí**: \$0 (được tặng \$100 credit miễn phí, không cần thẻ tín dụng khi đăng ký bằng email sinh viên).
- **Cách dựng**:
  1. Tạo **Azure SQL Database** (giữ nguyên 100% T-SQL & Flyway `V1..V10` của dự án).
  2. Tạo **Azure App Service** (Linux Container) trỏ trực tiếp tới `Dockerfile` trong repo GitHub `Thuyen2005/simmen-spring`.
  3. Cấu hình biến môi trường: `SPRING_PROFILES_ACTIVE=prod`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `APP_BASE_URL`, `MAIL_ENABLED=false`, `PAYMENT_SANDBOX_CONFIRM=false`.

### Cách B (Không có email sinh viên): Render Free + Azure SQL Database Free Offer
File [`render.yaml`](../render.yaml) đã được cấu hình sẵn ở thư mục gốc repo.
1. **Tạo DB SQL Server miễn phí**: Dùng **Azure SQL Database Free Offer** (miễn phí 100.000 vCore giây/tháng, 32GB storage) hoặc SQL Server cloud tương thích, lấy chuỗi JDBC `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`.
2. **Đưa web lên Render (Free Tier)**:
   - Đăng nhập [render.com](https://render.com) bằng tài khoản GitHub `Thuyen2005`.
   - Chọn **New + → Blueprint** (hoặc **Web Service**) → chọn repo `Thuyen2005/simmen-spring`.
   - Render tự đọc [`render.yaml`](../render.yaml) (`plan: free`, `runtime: docker`, `autoDeploy: true`).
   - Điền 4 biến môi trường còn trống trên dashboard Render:
     - `DB_URL`
     - `DB_USERNAME`
     - `DB_PASSWORD`
     - `APP_BASE_URL` (URL `.onrender.com` mà Render cấp cho bạn).
3. **Tự động cập nhật**: Từ đó trở đi, mỗi lần AI `git push origin main` và GitHub Actions CI (`ci.yml`) chạy xanh, Render tự build lại Docker và cập nhật bản mới lên web.
   *(Lưu ý: Gói Free của Render sẽ tạm ngủ sau 15 phút không có người truy cập; lần mở lại đầu tiên mất ~30–50 giây để đánh thức).*
