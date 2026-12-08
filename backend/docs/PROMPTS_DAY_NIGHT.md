# Bộ Prompt Chạy Tự Động Ca Sáng / Ca Tối — SIMMEN_SPRING

Tài liệu này cung cấp sẵn **2 prompt copy-paste** để vận hành dự án `D:\SIMMAN\SIMMEN_SPRING` theo 2 nhịp:
- **Ca Sáng / Ban ngày (Phương án 1)**: Chạy ngắn 2–3 chặng rồi tự dừng để bạn kiểm tra thực tế.
- **Ca Tối / Đêm (Phương án 2)**: Chạy dài 6–8 chặng (trong Antigravity hoặc qua `scripts\ralph-loop.ps1`) và tự dừng khi chạm chốt an toàn hoặc gần hết quota.

---

## Prompt 1 — Ca Sáng / Ban ngày (Phương án 1: Chạy ngắn 2–3 chặng & dừng kiểm tra)

Copy nguyên đoạn dưới đây vào khung chat Antigravity:

```text
/goal Chế độ Ca Sáng (tối đa 3 chặng) trên D:\SIMMAN\SIMMEN_SPRING. Đọc AGENTS.md, ROADMAP.md, HANDOFF.md và kiểm tra docs/NEEDS_HUMAN.md trước: nếu đang có [NEEDS_HUMAN] hoặc [BLOCKED] chưa xử lý thì dừng ngay để tôi làm trước. Tuân thủ nghiêm 4 Chốt Dừng An Toàn: (1) Gặp CAPTCHA/2FA/đăng nhập/thanh toán/thiếu quyết định -> ghi [NEEDS_HUMAN] vào docs/NEEDS_HUMAN.md gồm 3 mục (kẹt ở đâu, vì sao AI không làm được, tôi cần bấm/nhập gì) và dừng ngay; (2) Sửa 1 lỗi build/test quá 2 lần vẫn fail -> ghi [BLOCKED], hoàn tác phần hỏng và dừng; (3) Không đụng cổng 8080 hay thư mục D:\SIMMAN\SIMMEN_PREVIEW, chỉ test E2E ở cổng 8081; (4) Chạy tối đa 3 chặng (nếu có ảnh mới trong D:\SIMMAN\Lỗi giao diện thì kiểm tra từng ảnh đối chiếu code/UI thực tế trước: đúng lỗi thật thì gom sửa như chặng đầu, cảnh báo giả/chủ đích thiết kế thì bỏ qua và giải thích ngắn; phần còn lại lấy theo thứ tự [ ] trong ROADMAP.md; nếu hết Round hiện tại thì sinh Round kế tiếp vào ROADMAP.md rồi dừng để tôi duyệt). Mỗi chặng: Code -> .\mvnw.cmd test 100% PASS -> Browser E2E 8081 (Desktop/Mobile, Light/Dark) -> Reset DB SIMMEN_DB.sql -> Cập nhật ROADMAP.md & HANDOFF.md -> Commit sạch (và git push origin main nếu có remote). Hết 3 chặng hoặc gần cạn lượt: dừng và in bảng báo cáo ngắn (chặng xong, commit hash, số test PASS, trang nào tôi nên mở xem trên http://localhost:8080 sau khi chạy .\scripts\sync-preview.ps1 -Restart, và việc kế tiếp).
```

---

## Prompt 2A — Ca Tối / Đêm trong Antigravity (Phương án 2 không cần cài thêm CLI)

Copy nguyên đoạn dưới đây khi chạy qua đêm hoặc lúc bận nhiều giờ trong Antigravity:

```text
/goal Chế độ Ca Tối chạy dài (tối đa 8 chặng hoặc đến khi chạm quota) trên D:\SIMMAN\SIMMEN_SPRING. Đọc AGENTS.md, ROADMAP.md, HANDOFF.md và kiểm tra docs/NEEDS_HUMAN.md trước: nếu còn [NEEDS_HUMAN] hoặc [BLOCKED] thì dừng ngay. Tuân thủ 4 Chốt Dừng An Toàn: (1) Gặp CAPTCHA/2FA/đăng nhập/thanh toán/thiếu quyết định -> ghi [NEEDS_HUMAN] vào docs/NEEDS_HUMAN.md (3 mục: kẹt ở đâu, lý do, tôi cần làm gì) và dừng ngay; (2) Sửa 1 lỗi quá 2 lần vẫn fail -> hoàn tác phần hỏng, ghi [BLOCKED] vào docs/NEEDS_HUMAN.md và HANDOFF.md rồi dừng; (3) Tuyệt đối không đụng cổng 8080 hay thư mục D:\SIMMAN\SIMMEN_PREVIEW, chỉ chạy E2E trên cổng 8081. Thực hiện lần lượt từng chặng [ ] trong ROADMAP.md (nếu xong Round hiện tại thì chạy deep-audit sinh Round kế tiếp rồi làm tiếp trong giới hạn 8 chặng). Mỗi chặng bắt buộc: Code -> .\mvnw.cmd test 100% PASS -> Browser E2E 8081 (Desktop/Mobile, Light/Dark) -> Reset DB SIMMEN_DB.sql -> Cập nhật ROADMAP.md & HANDOFF.md (<80 dòng) -> Commit sạch -> git push origin main (nếu có remote). Khi xong 8 chặng hoặc sắp hết quota/ngữ cảnh: chốt commit sạch, cập nhật tóm tắt đầy đủ vào HANDOFF.md để sáng mai tôi kiểm tra và bàn giao tiếp.
```

---

## Cách 2B — Ca Tối / Đêm ngoài Antigravity bằng `scripts\ralph-loop.ps1` (Ralph Loop)

Nếu bạn muốn mỗi task mở một phiên CLI mới tinh (sạch bộ nhớ hoàn toàn, có tiếng bíp + thông báo Windows khi dừng):

1. **Cài 1 lần duy nhất** (máy đã có sẵn Node/npm):
   ```powershell
   npm install -g @google/gemini-cli
   gemini
   ```
   *(Lần đầu chạy `gemini`, chọn đăng nhập bằng tài khoản Google Pro của bạn trên trình duyệt, sau đó thoát ra).*

2. **Chạy ca tối tại `D:\SIMMAN\SIMMEN_SPRING`**:
   ```powershell
   .\scripts\ralph-loop.ps1 -MaxLoops 6 -MaxMinutes 180 -AutoPush
   ```
   - Tự dừng nếu: thấy `docs/NEEDS_HUMAN.md` có `[NEEDS_HUMAN]`/`[BLOCKED]`, hết 180 phút, xong 6 vòng, hết `[ ]` trong `ROADMAP.md` (thêm `-AllowNewRound` nếu muốn tự sinh Round mới), hoặc CLI báo lỗi (hết quota/rớt mạng).

---

## Quy trình kiểm tra 2 phút mỗi khi mở máy

1. Kiểm tra xem có file `docs/NEEDS_HUMAN.md` không (nếu có → đọc 3 dòng hướng dẫn, xử lý xong rồi xóa hoặc bỏ thẻ `[NEEDS_HUMAN]`/`[BLOCKED]`).
2. Đọc `HANDOFF.md` và chạy:
   ```powershell
   git log -n 5 --oneline
   ```
3. Đồng bộ code mới sang làn xem song song (cổng `8080`) để tự bấm kiểm tra web mà không ảnh hưởng thư mục AI đang sửa:
   ```powershell
   .\scripts\sync-preview.ps1 -Restart
   ```
4. Mở `http://localhost:8080` để nghiệm thu các màn hình AI vừa báo cáo.
