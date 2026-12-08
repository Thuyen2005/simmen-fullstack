# Trạng Thái Can Thiệp Con Người (`NEEDS_HUMAN`)

**Trạng thái hiện tại: CLEAR** — Không có chốt chặn nào đang mở. AI có thể tiếp tục chạy bình thường theo `ROADMAP.md` và `HANDOFF.md`.

---

## Quy định ghi nhận khi kích hoạt Chốt Dừng An Toàn
Nếu gặp **Chốt 1** (CAPTCHA ngoài ý muốn / 2FA / đăng nhập tài khoản bên thứ 3 / thanh toán thật / thiếu quyết định nghiệp vụ) hoặc **Chốt 2** (sửa cùng 1 lỗi build/test/E2E quá 2 lần vẫn fail), AI phải thay thế dòng trạng thái `CLEAR` ở trên bằng đúng mẫu bên dưới rồi **dừng ngay lập tức**:

```markdown
[NEEDS_HUMAN] (hoặc [BLOCKED] nếu là lỗi lặp > 2 lần)
1. Đang kẹt ở đâu: <tên chặng, file/command/màn hình đang xử lý>
2. Vì sao AI không tự làm được: <lý do gốc hoặc log lỗi ngắn gọn>
3. Hành động cụ thể người dùng cần làm: <bước bấm/nhập/quyết định cần thực hiện>
```

Sau khi người dùng xử lý xong, chỉ cần xóa thẻ đang mở và đặt lại `**Trạng thái hiện tại: CLEAR**`.
