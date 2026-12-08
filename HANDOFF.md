# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Đang chạy Ca Tối (2/8 chặng xong)
- **`F2-5 [P1]` (`04bf250`)**: Kho Voucher (`/vouchers`) & Wishlist (`/wishlist`) kèm `V1VoucherWishlistController` & fix `useMounted` hydration guard (`Navbar`/`MobileBottomNav`).
- **`F2-6 [P1]`**: Hệ thống Showroom (`mapcn` MapLibre GL Light/Dark, 4 boutique Huế/Hà Nội/TP.HCM/Đà Nẵng) & Bộ trang tin cậy (`/about`, `/policies`, `/faq`). Loại bỏ 100% dead link Header/Footer.
- **Kiểm chứng mới nhất**: Backend `132/132 PASS`; Frontend `lint + tsc + build` **0 error, 0 warning**; E2E `:8081/:3001` cả 4 trang Desktop/Mobile Light/Dark **0 console error, 0 dead link**; đã tắt sạch `:8081/:3001`.

## 2. Lưu ý kỹ thuật quan trọng
- Flyway migrations đã dùng `V1` → `V12` → migration kế tiếp bắt buộc đặt `V13__...`.
- Tách làn cổng: Preview `:8080/:3000` (AI không chạm); E2E `:8081/:3001` dùng `NEXT_DIST_DIR=.next-e2e` và đã tắt sạch.

## 3. Chặng tiếp theo trong Ca Tối
1. **`F3-1 [P0]`**: Backend Checkout, Orders, Payments & Account REST API v1 + Flyway `V13__user_addresses.sql`.
2. **`F3-2 [P0]`**: Auth UI Editorial (`/login`, `/register`, `/forgot-password`, `/reset-password`).
3. **`F3-3 [P0]`**: Checkout 3 Bước (`/checkout`).
