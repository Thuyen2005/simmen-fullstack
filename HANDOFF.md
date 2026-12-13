# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Đang Chạy Ca Tối (Round 9 Done + `F10-1` Done)
- **Round 9 (`F9-1`..`F9-4`)**: Hoàn tất (`51ad110`, `6965606`, `fdd6135`, `5c5b3e1`).
- **`F10-1 [P0]` (Done)**: Cho phép bấm chọn từng size hết hàng trên PDP & Quick View để đăng ký Stock Alert; sửa responsive lọc `/admin/products` trên `390px`, căn giữa dọc `<select>` & thêm `pb-20` cho `AdminProductDrawer`.
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F10-1`)
- **Backend**: `cd backend && .\mvnw.cmd test` — **150/150 PASS** (`SimmenDbConnectionTest` PASS sau reset DB).
- **Frontend**: `Vitest 25/25 (8 files) + next typegen + lint + tsc + build` — **0 error (41 routes)**.
- **E2E (`:8081/:3001`)**: Desktop `1440×900` Light (chọn size `XL` hết hàng trên `/products/5` & Quick View -> hiện form Stock Alert & khóa Mua -> chọn `M` mở lại) & Mobile `390×844` Dark (`/products`, `/admin/products` — `<select>` căn giữa chuẩn, **0 console/overflow/broken-image lỗi**); đã tắt `:8081/:3001` & reset DB sạch.

## 3. Việc Kế Tiếp (Round 10 — 2 chặng cuối Ca Tối)
1. **`F10-2 [P1]`**: Thêm `icon.tsx` (`32×32`), `apple-icon.tsx` (`180×180`), dọn 5 SVG starter trong `public/`, và chuẩn hóa `Organization` JSON-LD `sameAs`.
2. **`F10-3 [P1]`**: Mở rộng `e2e-smoke.mjs` phủ SEO assets & luồng restock notification, tổng kiểm tra toàn hệ thống.
3. **Git Push**: Các commit local sạch chờ người dùng chạy `git push origin main`.
