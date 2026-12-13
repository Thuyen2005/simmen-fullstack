# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Đang Chạy Ca Tối (Round 9 Done + `F10-1`..`F10-2` Done)
- **Round 9 (`F9-1`..`F9-4`)**: Hoàn tất (`51ad110`, `6965606`, `fdd6135`, `5c5b3e1`).
- **`F10-1 [P0]` (`b01331d`)**: Mở khóa chọn size hết hàng trên PDP & Quick View để đăng ký Stock Alert; sửa responsive lọc `/admin/products` trên `390px`, căn giữa dọc `<select>` & thêm `pb-20` cho `AdminProductDrawer`.
- **`F10-2 [P1]` (Done)**: Thêm `icon.tsx` (`32×32`) + `apple-icon.tsx` (`180×180`), cập nhật `manifest.ts`, dọn 5 SVG starter thừa trong `public/`, và chuẩn hóa `Organization` JSON-LD `sameAs`.
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F10-2`)
- **Frontend**: `Vitest 26/26 (8 files) + next typegen + lint + tsc + build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: `/icon` (`200`), `/apple-icon` (`200`), `/manifest.webmanifest` (`200`), Browser Desktop `1440×900` Light & Mobile `390×844` Dark — **0 console/hydration/4xx-5xx/broken-image/overflow lỗi**; đã tắt `:8081/:3001`.

## 3. Việc Kế Tiếp (Chặng cuối Ca Tối)
1. **`F10-3 [P1]`**: Mở rộng `e2e-smoke.mjs` phủ SEO assets & luồng restock notification, tổng kiểm tra toàn hệ thống (`mvnw test`, Frontend Gate, `test:e2e`, Browser sweep, reset DB).
2. **Git Push**: Các commit local sạch chờ người dùng chạy `git push origin main`.
