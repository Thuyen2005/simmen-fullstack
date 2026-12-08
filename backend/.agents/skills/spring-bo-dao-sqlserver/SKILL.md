---
name: spring-bo-dao-sqlserver
description: >-
  Chuẩn viết Entity, Repository (DAO), Service (BO) và Controller trong SIMMEN Spring Boot
  kết nối SQL Server với bảo mật PreparedStatement/JPA, BCrypt và @Transactional.
---

# Quy chuẩn phát triển Module Spring Boot + SQL Server

1. **Tầng Entity & Repository (DAO)**:
   - Khớp chính xác tên bảng và cột trong `../CSDL_SIMMEN/SIMMEN_DB.sql` (`Categories`, `Products`, `Users`, `Orders`, `OrderDetails`).
   - Luôn dùng tham số hóa (`@Query` JPQL/native với `:param` hoặc `JdbcTemplate` với `?`). Tuyệt đối không nối chuỗi input người dùng.
2. **Tầng Service (BO)**:
   - Toàn bộ nghiệp vụ kiểm tra tồn kho, tính tổng tiền đơn hàng từ giá DB, mã hóa mật khẩu `BCryptPasswordEncoder`, và kiểm tra trùng lặp nằm ở Service.
   - Đặt hàng và Hủy đơn phải gắn `@Transactional(rollbackFor = Exception.class)`.
   - Trừ kho an toàn bằng câu lệnh điều kiện `UPDATE Products SET stock = stock - :qty WHERE productId = :id AND stock >= :qty AND active = 1`.
3. **Tầng Controller & Thymeleaf**:
   - Validate form bằng Jakarta Validation (`@Valid` + `BindingResult`) và xử lý lỗi thân thiện, không để lộ stack trace.
   - Dùng `th:text` (tự escape XSS), hạn chế tối đa `th:utext`.
   - Áp dụng Post-Redirect-Get (PRG) sau mọi thao tác POST thành công.
4. **Kiểm chứng bắt buộc**:
   - Viết test trong `src/test/java/vn/simmen/` và chạy `.\mvnw.cmd test` đạt 100% PASS trước khi chuyển sang bước test trình duyệt.
