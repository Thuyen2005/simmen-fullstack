---
name: e2e-browser-verify
description: >-
  Quy trình tự động kiểm thử giao diện và luồng nghiệp vụ thực tế trên trình duyệt localhost:8080.
  Bắt buộc kích hoạt sau khi hoàn thành code cho bất kỳ chặng nào trước khi đánh dấu hoàn thành.
---

# Quy trình kiểm thử E2E trên trình duyệt thật

1. Chạy `.\mvnw.cmd test` trên terminal xác nhận **0 lỗi biên dịch** và **100% Unit/Integration Test PASS**.
2. Kiểm tra xem server local đã chạy ở `http://localhost:8080` chưa; nếu chưa, khởi động bằng `.\mvnw.cmd spring-boot:run`.
3. Mở trình duyệt (qua browser subagent hoặc Chrome DevTools) truy cập đúng URL tính năng vừa làm trên `http://localhost:8080`.
4. Kiểm tra kỹ:
   - Không có lỗi Console JavaScript đỏ.
   - Không có HTTP `500` hoặc `404` thiếu ảnh `/images_simmen/*.jpg` hoặc CSS `/assets/css/simmen.css`.
5. Thực hiện đầy đủ cả 2 nhóm kịch bản theo `docs/spec.md`:
   - **Happy Path**: điền dữ liệu chuẩn, bấm submit, tải lại trang (F5) xác nhận dữ liệu lưu đúng xuống SQL Server.
   - **Edge Case**: nhập trống, nhập số lượng âm/vượt tồn kho, truy cập `/admin/**` bằng tài khoản khách -> xác nhận báo lỗi gọn gàng hoặc chặn truy cập đúng quyền.
6. Nếu phát hiện bất kỳ lỗi nào: dừng tiến độ, sửa code, chạy lại `.\mvnw.cmd test` và test lại trình duyệt cho đến khi xanh 100%.
7. Dừng server background nếu tự bật để giải phóng cổng `8080`.
