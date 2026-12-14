# HANDOFF — SIMMEN Fullstack Monorepo

## Trạng thái hiện tại
- **Round 11–24**: Hoàn tất 100% (`F24-1`..`F24-2`, vòng đánh bóng cuối cùng).
- **SMTP Email Thật (Production-Ready)**:
  - Đã cấu hình Gmail SMTP thật và `APP_BASE_URL=http://localhost:3000` trong `backend/.env.properties` (ngoài Git).
  - Nâng cấp [MailDispatchTask.java](backend/src/main/java/vn/simmen/service/MailDispatchTask.java) (hiển thị tên người gửi `SIMMEN Menswear`), [application.properties](backend/src/main/resources/application.properties) (`starttls.required`, timeout 5s, tách `MAIL_HEALTH_CHECK_ENABLED`), và đồng bộ màu Quiet Luxury (`#B9975B` / `#111111`) cho 3 mẫu Thymeleaf mail.
  - Cô lập môi trường test (`MAIL_ENABLED=false` ở `maven-surefire-plugin` trong [pom.xml](backend/pom.xml) và [e2e-servers.ps1](scripts/e2e-servers.ps1)) để chạy test không bắn thư rác.
  - Đã kiểm chứng `mvnw test` **153/153 PASS** và test gửi email thật qua `:8081` thành công.
- **Làn E2E `:8081` & `:3001`**: Đã tắt sạch (`STOPPED`).

## Lệnh khởi chạy xem trực tiếp (Preview cho người dùng)
- Preview chạy script dự án: `powershell -ExecutionPolicy Bypass -File scripts\dev-preview.ps1` (hoặc bật thủ công Backend `:8080` và Frontend `:3000`).
