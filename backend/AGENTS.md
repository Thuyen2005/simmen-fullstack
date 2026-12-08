# Nội quy dự án SIMMEN Spring Boot (AI Agent)

## Tech Stack & Lệnh kiểm chứng
- **Backend/Frontend**: Spring Boot 4.2 (Java 21, Maven Wrapper `.\mvnw.cmd`), Thymeleaf + Bootstrap 5.
- **Database**: Microsoft SQL Server (`SIMMEN`), cấu hình mật khẩu nằm ở `.env.properties` (ngoài Git).
- **Lệnh build & test bắt buộc**: `.\mvnw.cmd test`
- **URL chạy thử local**: `http://localhost:8080` (`.\mvnw.cmd spring-boot:run`)

## Quy tắc bảo mật & kiến trúc (Hard Rules)
- MỌI truy vấn SQL Server bắt buộc dùng Spring Data JPA / `JdbcTemplate` / `PreparedStatement` tham số hóa (`?` hoặc `:param`), tuyệt đối cấm nối chuỗi SQL hoặc dùng `createStatement()`.
- Mật khẩu người dùng bắt buộc mã hóa bằng `BCryptPasswordEncoder`; không hardcode mật khẩu SQL Server trong mã nguồn hoặc file `.properties` nằm trong Git.
- Tách tầng rõ ràng: `Entity / Repository (DAO)` → `Service (BO)` → `Controller` → `Thymeleaf Templates`.
- Thao tác đặt hàng COD (`Orders` + `OrderDetails` + trừ `stock`) và hủy đơn hoàn kho bắt buộc bọc trong `@Transactional(rollbackFor = Exception.class)`.

## Luật CHỐNG LÀM ẨU (Bắt buộc tuân thủ)
1. CHỈ làm đúng 1 chặng nhỏ được giao trong phiên hiện tại (hoặc đi tuần tự từng chặng khi chạy `/goal`). KHÔNG nhảy cóc hoặc làm lướt cho xong danh sách.
2. KHÔNG ĐƯỢC đánh dấu `[x]` trong `docs/tasks/todo.md` nếu chưa đủ 3 bằng chứng:
   - Chạy `.\mvnw.cmd test` trên terminal đạt 0 lỗi biên dịch và 100% test PASS.
   - Kích hoạt skill `e2e-browser-verify` mở trình duyệt thật kiểm tra `http://localhost:8080` (0 lỗi Console, 0 HTTP 404/500).
   - Báo cáo rõ: danh sách file đã sửa, lệnh đã chạy, kết quả test pass/fail.
3. Nếu sửa 1 lỗi quá 2 lần chưa hết, DỪNG LẠI và báo nguyên nhân gốc thay vì đoán mò.

## Chốt dừng an toàn (Human-in-the-Loop)
1. **Chốt 1 — Gặp CAPTCHA / 2FA / Đăng nhập / Thanh toán / Thiếu quyết định (`[NEEDS_HUMAN]`)**: Tuyệt đối không cố vượt CAPTCHA hay đoán mò. Ghi ngay vào `docs/NEEDS_HUMAN.md` gồm 3 mục: `(1) Đang kẹt ở đâu`, `(2) Lý do AI không tự làm được`, `(3) Hành động cụ thể người dùng cần làm`, đánh dấu dòng đầu `[NEEDS_HUMAN]`, rồi **dừng ngay lập tức**.
2. **Chốt 2 — Chống lặp lỗi (Circuit Breaker)**: Sửa cùng 1 lỗi build/test quá **2 lần** vẫn fail → đánh dấu `[BLOCKED]` vào `docs/NEEDS_HUMAN.md` và `HANDOFF.md` kèm log lỗi ngắn gọn, hoàn tác phần sửa đang hỏng, và dừng.
3. **Chốt 3 — Checkpoint ca làm việc**: Khi đạt giới hạn số chặng của ca (Ca sáng: 2–3 chặng; Ca tối: 6–8 chặng) hoặc gần cạn ngữ cảnh/quota → hoàn tất commit sạch, cập nhật `ROADMAP.md` & `HANDOFF.md`, in bảng báo cáo kiểm tra ngắn (commit nào, file đổi, số test PASS, màn hình cần xem thử, việc kế tiếp) rồi dừng chờ nghiệm thu.
4. **Chốt 4 — Tách làn xem song song**: Không đụng tiến trình đang chạy cổng `8080` và không sửa thư mục `D:\SIMMAN\SIMMEN_PREVIEW`; AI chỉ chạy server E2E trên cổng `8081`.
