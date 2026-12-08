# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Đang chạy Ca Tối (5/8 chặng xong)
- **`F2-5 [P1]` (`04bf250`)**: Kho Voucher (`/vouchers`) & Wishlist (`/wishlist`).
- **`F2-6 [P1]` (`1b20f17`)**: Showroom (`mapcn` MapLibre GL) & Bộ trang tin cậy (`/about`, `/policies`, `/faq`).
- **`F3-1 [P0]` (`8f6f425`)**: Flyway `V13__user_addresses.sql` & v1 REST APIs `/api/v1/{orders,payments,account}/**` (`136/136 PASS`).
- **`F3-2 [P0]` (`082cc26`)**: Auth UI Editorial (`/login`, `/register`, `/forgot-password`, `/reset-password`), CAPTCHA, đồng bộ giỏ Guest → User.
- **`F3-3 [P0]`**: Checkout 3 bước (`/checkout`) chọn nhanh sổ địa chỉ, validate Voucher, freeship tự động, chọn `COD`/`VIETQR`/`VNPAY`, khóa double-submit.
- **Kiểm chứng mới nhất**: Frontend `lint + tsc + build` **0 error, 0 warning**; E2E `:8081/:3001` COD + VietQR + Voucher trên Desktop & Mobile Light/Dark **0 console error, 0 overflow**; đã tắt `:8081/:3001` & reset DB sạch.

## 2. Lưu ý kỹ thuật quan trọng
- Flyway migrations đã dùng `V1` → `V13` → migration kế tiếp đặt `V14__...`.
- Sau khi reset DB bằng `SIMMEN_DB.sql`, Flyway tự áp lại `V13__user_addresses.sql` khi Spring Boot khởi động.

## 3. Chặng tiếp theo trong Ca Tối
1. **`F3-4 [P0]`**: Trang Thanh Toán VietQR, VNPay Return & In Biên Lai (`/payment/[orderId]`, `/payment/vnpay-return`).
2. **`F4-1 [P0]`**: Account Shell, Quản Lý Đơn Hàng, In Hóa Đơn & Tra Cứu Đơn.
3. **`F4-2 [P1]`**: Hồ Sơ, Sổ Địa Chỉ & Điểm Thưởng Loyalty.
