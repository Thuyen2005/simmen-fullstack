# HANDOFF — SIMMEN Fullstack Monorepo

## Trạng thái hiện tại
- **Round 11–24 & Đăng ký xác thực Email OTP**: Hoàn tất 100% và đã kiểm chứng sạch.
- **Đăng ký thành viên qua Email OTP (`RegistrationOtpService` + `/register`)**:
  - Đã nâng cấp luồng đăng ký sang 2 bước: gửi mã OTP 6 chữ số về email (`POST /api/v1/auth/register/send-otp`, mẫu HTML [register-otp.html](backend/src/main/resources/templates/mail/register-otp.html)), hiệu lực 10 phút, chờ 60 giây gửi lại, tối đa 5 lần nhập sai, và chặn đăng ký tắt không có OTP hợp lệ khi `MAIL_ENABLED=true`.
  - Giao diện [register-form.tsx](frontend/src/components/auth/register-form.tsx) hỗ trợ 6 ô nhập mã (`one-time-code`, dán 6 số, Backspace/Arrow), đếm ngược gửi lại, và quay lại sửa thông tin.
- **SMTP Email Thật (Production-Ready)**: Cấu hình Gmail SMTP thật và `APP_BASE_URL=http://localhost:3000` trong `backend/.env.properties` (ngoài Git); cô lập `MAIL_ENABLED=false` ở [pom.xml](backend/pom.xml) & [e2e-servers.ps1](scripts/e2e-servers.ps1).
- **Kiểm chứng gần nhất**: Backend `154/154 PASS`, Frontend `Vitest 31/31 + build 43/43 routes 0 error`, Playwright `7/7 PASS`, Browser Audit `/register` 2 bước Desktop Light & Mobile `390×844` Dark **0 lỗi**.
- **Làn E2E `:8081` & `:3001`**: Đã tắt sạch (`STOPPED`).

## Lệnh khởi chạy xem trực tiếp (Preview cho người dùng)
- Preview chạy script dự án: `powershell -ExecutionPolicy Bypass -File scripts\dev-preview.ps1` (hoặc bật thủ công Backend `:8080` và Frontend `:3000`).
