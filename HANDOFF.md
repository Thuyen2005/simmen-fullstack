# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Đang chạy Ca Tối (6/8 chặng xong)
- **`F2-5 [P1]` (`04bf250`)**: Kho Voucher (`/vouchers`) & Wishlist (`/wishlist`).
- **`F2-6 [P1]` (`1b20f17`)**: Showroom (`mapcn`) & Bộ trang tin cậy (`/about`, `/policies`, `/faq`).
- **`F3-1 [P0]` (`8f6f425`)**: Flyway `V13__user_addresses.sql` & v1 REST APIs `/api/v1/{orders,payments,account}/**` (`136/136 PASS`).
- **`F3-2 [P0]` (`082cc26`)**: Auth UI Editorial (`/login`, `/register`, `/forgot-password`, `/reset-password`).
- **`F3-3 [P0]` (`4f079c4`)**: Checkout 3 bước (`/checkout`) + chuyển hướng thanh toán online.
- **`F3-4 [P0]`**: Trang `/payment/[orderId]` (VietQR động, copy 1-click, đếm ngược, auto-poll 4s, Sandbox Confirm, biên lai in `@media print`) & `/payment/vnpay-return`.
- **Kiểm chứng mới nhất**: Frontend `lint + tsc + build` **0 error, 0 warning**; E2E `:8081/:3001` VietQR + Sandbox Confirm + `/payment/vnpay-return` **0 console error, 0 overflow**; đã tắt `:8081/:3001` & reset DB sạch.

## 2. Lưu ý kỹ thuật quan trọng
- Flyway migrations đã dùng `V1` → `V13` → migration kế tiếp đặt `V14__...`.
- Sau khi reset DB bằng `SIMMEN_DB.sql`, Flyway tự áp lại `V13__user_addresses.sql` khi Spring Boot khởi động.

## 3. Chặng tiếp theo trong Ca Tối
1. **`F4-1 [P0]`**: Account Shell (`/account/**`), Quản Lý Đơn Hàng, In Hóa Đơn & Tra Cứu Đơn (`/track-order`).
2. **`F4-2 [P1]`**: Hồ Sơ, Sổ Địa Chỉ & Điểm Thưởng Loyalty.
3. **`F4-3 [P1]`**: Trung Tâm Thông Báo (`/account/notifications`) & Verified Reviews.
