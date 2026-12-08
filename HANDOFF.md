# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Đang chạy Ca Tối (1/8 chặng xong)
- **`F2-5 [P1]`**: Hoàn tất Kho Voucher (`/vouchers`) & Wishlist (`/wishlist`) — thêm `V1VoucherWishlistController`, đồng bộ `StorefrontProvider`, trang `/vouchers` (sao chép 1 click + Freeship 500k), trang `/wishlist` (lưới `ProductCard` đồng bộ tim tức thì). Khắc phục triệt để hydration mismatch `useMounted` trên `Navbar` & `MobileBottomNav`.
- **Kiểm chứng mới nhất**: Backend `132/132 PASS`; Frontend `lint + tsc + build` **0 error, 0 warning**; E2E `:8081/:3001` Desktop/Mobile Light/Dark **0 console/hydration error**; đã tắt sạch `:8081/:3001`.

## 2. Lưu ý kỹ thuật quan trọng
- Flyway migrations đã dùng `V1` → `V12` → migration kế tiếp bắt buộc đặt `V13__...`.
- Tách làn cổng: Preview `:8080/:3000` (AI không chạm); E2E `:8081/:3001` dùng `NEXT_DIST_DIR=.next-e2e` và đã tắt sạch.

## 3. Chặng tiếp theo trong Ca Tối
1. **`F2-6 [P1]`**: Hệ thống Showroom (`mapcn`) & Bộ trang tin cậy (`/showrooms`, `/about`, `/policies`, `/faq`).
2. **`F3-1 [P0]`**: Backend Checkout, Orders, Payments & Account REST API v1 + Flyway `V13__user_addresses.sql`.
3. **`F3-2 [P0]`**: Auth UI Editorial (`/login`, `/register`, `/forgot-password`, `/reset-password`).
