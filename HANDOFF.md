# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Đang chạy Ca Tối (4/8 chặng xong)
- **`F2-5 [P1]` (`04bf250`)**: Kho Voucher (`/vouchers`) & Wishlist (`/wishlist`).
- **`F2-6 [P1]` (`1b20f17`)**: Showroom (`mapcn` MapLibre GL) & Bộ trang tin cậy (`/about`, `/policies`, `/faq`).
- **`F3-1 [P0]` (`8f6f425`)**: Flyway `V13__user_addresses.sql` & v1 REST APIs `/api/v1/{orders,payments,account}/**` (`136/136 PASS`).
- **`F3-2 [P0]`**: Auth UI Editorial (`/login`, `/register`, `/forgot-password`, `/reset-password`), `sanitizeNextPath`, `onAuthSuccess`/`logout` đồng bộ giỏ Guest → User, dropdown tài khoản `Navbar`, hỗ trợ CAPTCHA động.
- **Kiểm chứng mới nhất**: Frontend `lint + tsc + build` **0 error, 0 warning**; E2E `:8081/:3001` Desktop & Mobile Light/Dark **0 console error, 0 overflow, 0 broken image**; đã tắt sạch `:8081/:3001`.

## 2. Lưu ý kỹ thuật quan trọng
- Flyway migrations đã dùng `V1` → `V13` → migration kế tiếp đặt `V14__...`.
- Tách làn cổng: Preview `:8080/:3000` (AI không chạm); E2E `:8081/:3001` dùng `NEXT_DIST_DIR=.next-e2e`.

## 3. Chặng tiếp theo trong Ca Tối
1. **`F3-3 [P0]`**: Checkout 3 Bước (`/checkout`).
2. **`F3-4 [P0]`**: Trang Thanh Toán VietQR, VNPay Return & In Biên Lai (`/payment/[orderId]`).
3. **`F4-1 [P0]`**: Account Shell, Quản Lý Đơn Hàng, In Hóa Đơn & Tra Cứu Đơn.
