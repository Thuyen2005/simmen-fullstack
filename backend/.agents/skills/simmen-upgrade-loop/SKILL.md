---
name: simmen-upgrade-loop
description: >-
  Quy trình chuẩn của dự án SIMMEN_SPRING cho vòng lặp nâng cấp tự động (Continuous Autonomous Upgrade Loop)
  kết hợp ROADMAP.md, HANDOFF.md, Maven test, kiểm thử trình duyệt cổng 8081 và reset DB trước khi commit.
---

# SIMMEN Autonomous Upgrade Loop Protocol

1. **Đọc trạng thái đầu vòng**: Đọc `ROADMAP.md` và `HANDOFF.md` ở root `d:\SIMMAN\SIMMEN_SPRING`, chọn hạng mục `[ ]` ưu tiên cao nhất (`P0 -> P1 -> P2`).
2. **Đọc skill chuyên môn trước khi sửa**:
   - Giao diện/CSS/JS/Thymeleaf: `.agents/skills/frontend-design/SKILL.md`
   - Kiến trúc/Service/DAO/Flyway: `.agents/skills/springboot-patterns/SKILL.md`, `.agents/skills/spring-bo-dao-sqlserver/SKILL.md`
   - Bảo mật/RateLimit/Headers/Validation: `.agents/skills/springboot-security/SKILL.md`
   - Kiểm thử JUnit/MockMvc: `.agents/skills/springboot-tdd/SKILL.md`
3. **Thực thi & Mở rộng Test**: Nâng cấp code theo đúng hạng mục, đồng thời bổ sung Unit/Integration test trong `src/test/java/vn/simmen/`.
4. **Kiểm chứng bắt buộc**:
   - Chạy `.\mvnw.cmd test` đạt 100% PASS (`0` failures, `0` errors, `0` skipped).
   - Khởi động app thử nghiệm riêng ở cổng `--server.port=8081` (không đụng cổng `8080`), kiểm tra qua Browser E2E (Desktop `1280x800` & Mobile `390x844`, Light & Dark Mode, `0` console error), sau đó dừng ngay tiến trình `8081`.
   - Reset seed DB từ `..\CSDL_SIMMEN\SIMMEN_DB.sql`.
5. **Cập nhật & Commit**: Đánh dấu `[x]` trong `ROADMAP.md`, cập nhật `HANDOFF.md` (<80 dòng kèm 1 dòng `/goal` bàn giao), và chạy `git add -A && git commit` (vượt qua `.git/hooks/pre-commit`).
6. **Vòng mới**: Hết toàn bộ mục trong `ROADMAP.md` thì chạy deep-audit lại toàn repo để sinh danh sách mới vào `ROADMAP.md`.
