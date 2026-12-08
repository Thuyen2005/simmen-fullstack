# Bộ Prompt Tự Động Ca Sáng / Ca Tối — SIMMEN Fullstack (Pro Edition)

Tài liệu này cung cấp sẵn bộ prompt copy-paste để vận hành dự án monorepo **`D:\SIMMAN\simmen-fullstack`** (Spring Boot 4.2 REST API + Next.js 16.5 App Router + SQL Server `SIMMEN`) ở chuẩn **sản phẩm thương mại điện tử triển khai thực tế**.

---

## Prompt 1 — Ca Sáng / Ban Ngày (Tối đa 3 chặng, chuẩn Production & Visual Craft)

Copy nguyên khối dưới đây dán vào Antigravity:

```text
/goal Chế độ Ca Sáng (tối đa 3 chặng) trên D:\SIMMAN\simmen-fullstack — hướng tới chất lượng sản phẩm thương mại điện tử triển khai thực tế (Production-Ready, Quiet Luxury Menswear), KHÔNG làm kiểu demo cơ bản.

1. Khởi động & Đọc chuẩn:
- Đọc kỹ AGENTS.md, DESIGN.md, ROADMAP.md, HANDOFF.md và kiểm tra docs/NEEDS_HUMAN.md trước (nếu đang mở chốt cần người xử lý thì dừng ngay để tôi làm trước).
- Khi làm Frontend/Next.js 16, bắt buộc tra cứu frontend/node_modules/next/dist/docs/ theo frontend/AGENTS.md và tuân thủ tuyệt đối gu thẩm mỹ, token, Motion Primitives & quy tắc chọn lọc trong DESIGN.md (tận dụng shadcn/ui, motion, lenis, recharts, cmdk, mapcn cho Showroom; KHÔNG cài thư viện thừa làm nặng web hay dùng màu neon/Bootstrap lệch gu).
- Nếu có ảnh mới trong D:\SIMMAN\Lỗi giao diện thì đối chiếu code/UI thực tế trên làn E2E trước: lỗi thật thì gom sửa như chặng đầu, cảnh báo giả thì ghi chú ngắn và bỏ qua; phần còn lại đi tuần tự từng chặng [ ] trong ROADMAP.md.

2. Tư duy Design-Engineer (Trước khi code mỗi chặng):
- Tự phản biện ngắn: "Nếu ngày mai web này mở bán thật, màn hình/API này còn thiếu edge-case, trạng thái loading/empty/error, validation, tối ưu tốc độ hay chi tiết UX thực tế nào không?" -> bổ sung trọn vẹn trong phạm vi chặng, không để link chết (#) hay ảnh vỡ.

3. Tuân thủ nghiêm 4 Chốt Dừng An Toàn:
(1) Gặp CAPTCHA ngoài ý muốn / 2FA / đăng nhập tài khoản bên thứ 3 / thanh toán thật / thiếu quyết định nghiệp vụ -> ghi 3 mục (kẹt ở đâu, lý do, tôi cần làm gì) với thẻ [NEEDS_HUMAN] vào docs/NEEDS_HUMAN.md và dừng ngay;
(2) Sửa cùng 1 lỗi build/test/E2E quá 2 lần vẫn fail -> hoàn tác phần hỏng, ghi [BLOCKED] vào docs/NEEDS_HUMAN.md & HANDOFF.md rồi dừng;
(3) Tách làn cổng: tuyệt đối KHÔNG đụng cổng 8080, 3000 hay thư mục D:\SIMMAN\SIMMEN_PREVIEW; AI chỉ chạy E2E trên Backend :8081 và Frontend :3001 (BACKEND_INTERNAL_URL=http://localhost:8081) rồi tắt sạch sau khi test;
(4) Chạy tối đa 3 chặng [ ] trong ROADMAP.md (nếu hoàn tất Round hiện tại thì chạy Deep-Audit 7 trụ cột trong AGENTS.md, tự đề xuất & ghi Round nâng cấp kế tiếp vào ROADMAP.md rồi dừng để tôi duyệt).

4. Chu trình bắt buộc mỗi chặng:
Lập kế hoạch ngắn -> Code sạch & Type-safe -> Backend (nếu sửa): cd backend && .\mvnw.cmd test 100% PASS -> Frontend (nếu sửa): cd frontend && npm run lint && npx tsc --noEmit && npm run build (0 lỗi) -> Browser E2E 2 lớp trên http://localhost:3001 (Desktop 1440x900 & Mobile 390x844, Light & Dark mode): Lớp Kỹ thuật (0 console/hydration/4xx/5xx/overflow/ảnh vỡ/link chết) + Lớp Visual Craft (đối chiếu thực tế với DESIGN.md) -> Tắt server :8081 & :3001 -> Reset DB D:\SIMMAN\CSDL_SIMMEN\SIMMEN_DB.sql (nếu E2E ghi bẩn DB) -> Cập nhật ROADMAP.md & HANDOFF.md (<80 dòng) -> Commit sạch (và git push origin main nếu có remote).

Hết 3 chặng hoặc gần cạn lượt: dừng và in bảng báo cáo ngắn gồm (chặng xong, commit hash, kết quả Backend/Frontend/E2E, các route tôi nên mở xem trên http://localhost:3000 sau khi chạy preview, đề xuất nâng cấp thực tế nếu có, và 3 chặng tiếp theo).
```

---

## Prompt 2 — Ca Tối / Đêm Chạy Dài (Tối đa 8 chặng, tự Deep-Audit 7 Trụ Cột & Nâng Cấp Liên Tục)

Copy nguyên khối dưới đây khi chạy qua đêm hoặc để AI tự nâng cấp dài hơi:

```text
/goal Chế độ Ca Tối chạy dài (tối đa 8 chặng hoặc đến khi sắp chạm quota/ngữ cảnh) trên D:\SIMMAN\simmen-fullstack — mục tiêu đưa toàn bộ hệ thống đạt chuẩn thương mại điện tử triển khai thực tế (Production-Ready, Quiet Luxury Menswear), không làm sơ sài hay mức demo.

1. Khởi động & Quy chuẩn:
- Đọc kỹ AGENTS.md, DESIGN.md, ROADMAP.md, HANDOFF.md và kiểm tra docs/NEEDS_HUMAN.md trước: nếu còn chốt đang mở thì dừng ngay.
- Với Frontend/Next.js 16: bắt buộc tra cứu frontend/node_modules/next/dist/docs/ theo frontend/AGENTS.md và tuân thủ tuyệt đối DESIGN.md (chọn lọc thông minh shadcn/ui, motion, lenis, recharts, cmdk, mapcn; cấm cài thư viện dư thừa/trùng lặp, cấm màu neon hay Bootstrap lệch gu).

2. Tư duy Tự Chủ & Hoàn Thiện Thực Tế:
- Trước mỗi chặng, tự rà soát: "Nếu mai vận hành thật, luồng này cần thêm gì để mượt, an toàn và chuyển đổi cao (tồn kho realtime, merge giỏ, skeleton/empty/error state, responsive mobile 390px, accessibility, 0 dead link/ảnh vỡ)?" -> triển khai gọn, sắc nét, chuẩn DTO.

3. Tuân thủ nghiêm 4 Chốt Dừng An Toàn:
(1) Gặp CAPTCHA ngoài ý muốn / 2FA / đăng nhập tài khoản bên thứ 3 / thanh toán thật / thiếu quyết định nghiệp vụ -> ghi [NEEDS_HUMAN] (3 mục: kẹt ở đâu, lý do, tôi cần làm gì) vào docs/NEEDS_HUMAN.md và dừng ngay;
(2) Sửa cùng 1 lỗi build/test/E2E quá 2 lần vẫn fail -> hoàn tác phần sửa hỏng, ghi [BLOCKED] vào docs/NEEDS_HUMAN.md & HANDOFF.md rồi dừng;
(3) Tuyệt đối không đụng cổng 8080, 3000 hay thư mục D:\SIMMAN\SIMMEN_PREVIEW; AI chỉ bật/tắt server E2E trên Backend :8081 và Frontend :3001;
(4) Thực hiện tuần tự từng chặng [ ] trong ROADMAP.md (ưu tiên [P0] trước [P1], tối đa 8 chặng). Nếu hoàn tất Round hiện tại thì tự chạy Deep-Audit 7 trụ cột trong AGENTS.md (Luxury UI/UX & Motion, API Contract & Type Safety, Performance & CWV, Security & Integrity, Resilience & Edge Cases, E-commerce Conversion & Admin DX, Production Launch Readiness), tự sinh Round nâng cấp kế tiếp tập trung đúng những thứ cần thiết cho sản phẩm thật vào ROADMAP.md rồi làm tiếp trong giới hạn 8 chặng (không tự ý đổi kiến trúc lớn cần tôi duyệt).

4. Cổng kiểm chứng bắt buộc mỗi chặng:
Code -> cd backend && .\mvnw.cmd test 100% PASS (nếu sửa backend) -> cd frontend && npm run lint && npx tsc --noEmit && npm run build 0 lỗi (nếu sửa frontend) -> Browser E2E 2 lớp trên http://localhost:3001 nối API :8081 (Desktop 1440x900 & Mobile 390x844, Light & Dark mode): Kỹ thuật (0 console/hydration/4xx/5xx/overflow/ảnh vỡ/link chết) + Visual Craft (đối chiếu DESIGN.md) -> Tắt sạch :8081 & :3001 -> Reset DB D:\SIMMAN\CSDL_SIMMEN\SIMMEN_DB.sql (nếu có dữ liệu test) -> Cập nhật ROADMAP.md & HANDOFF.md (<80 dòng) -> Commit sạch -> git push origin main (nếu có remote).

Khi xong 8 chặng hoặc sắp hết quota/ngữ cảnh: hoàn tất sạch chặng đang làm (tuyệt đối không để build gãy), tắt sạch :8081 & :3001, commit & push sạch, cập nhật tóm tắt đầy đủ vào HANDOFF.md để sáng mai tôi kiểm tra và bàn giao tiếp.
```

---

## Prompt 3 (Bonus) — Chế Độ Deep-Audit 7 Trụ Cột & Nâng Cấp Pro Độc Lập

Dùng bất cứ lúc nào bạn muốn AI đóng vai Tech Lead + UI/UX Director rà soát toàn bộ dự án để sinh vòng nâng cấp mới:

```text
/goal Thực hiện Deep-Audit toàn diện dự án D:\SIMMAN\simmen-fullstack theo 7 trụ cột trong AGENTS.md và chuẩn thẩm mỹ DESIGN.md (Luxury UI/UX & Motion, API Contract & Type Safety, Performance & CWV, Security & Data Integrity, Resilience & Edge Cases, E-commerce Conversion & Admin DX, Production Launch Readiness).
Kiểm tra code thực tế ở cả backend/ và frontend/, chạy test/build hiện tại, và soi giao diện thật trên làn E2E (:8081 + :3001, Desktop/Mobile, Light/Dark). Không sửa code bừa bãi trong bước audit này; tổng hợp các lỗ hổng thực tế thành một Round nâng cấp mới gồm 4-6 chặng [P0]/[P1] cụ thể trong ROADMAP.md (chỉ chọn những cải tiến thực sự cần thiết cho web bán hàng triển khai thật), cập nhật HANDOFF.md, rồi báo cáo ngắn để tôi duyệt trước khi chạy Ca Sáng/Ca Tối.
```

---

## Quy Trình Kiểm Tra 2 Phút Mỗi Sáng

1. Mở `docs/NEEDS_HUMAN.md`: nếu có `[NEEDS_HUMAN]` hoặc `[BLOCKED]` → xử lý theo 3 dòng hướng dẫn rồi đặt lại `CLEAR`.
2. Đọc `HANDOFF.md` và xem lịch sử commit:
   ```powershell
   git log -n 8 --oneline
   ```
3. *(Từ sau khi hoàn thành chặng `F1-1`)* Khởi chạy hoặc nạp lại bản Preview cho người dùng tại cổng `8080` + `3000`:
   ```powershell
   .\scripts\dev-preview.ps1 -Restart
   ```
4. Mở `http://localhost:3000` để nghiệm thu trực tiếp các màn hình AI vừa báo cáo.
