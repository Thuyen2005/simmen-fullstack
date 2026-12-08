# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Đang chạy Ca Tối (3/8 chặng xong)
- **`F2-5 [P1]` (`04bf250`)**: Kho Voucher (`/vouchers`) & Wishlist (`/wishlist`) + fix hydration guard (`Navbar`/`MobileBottomNav`).
- **`F2-6 [P1]` (`1b20f17`)**: Showroom (`mapcn` MapLibre GL) & Bộ trang tin cậy (`/about`, `/policies`, `/faq`).
- **`F3-1 [P0]`**: Flyway `V13__user_addresses.sql`, `UserAddressService`, v1 REST APIs `/api/v1/orders/**` (checkout, lịch sử, chi tiết + timeline, hủy hoàn kho, reorder, public track masking PII), `/api/v1/payments/**` (VietQR/VNPay info, sandbox-confirm, vnpay-verify), `/api/v1/account/**` (profile, đổi mật khẩu, sổ địa chỉ CRUD, loyalty, notifications).
- **Kiểm chứng mới nhất**: Backend `.\mvnw.cmd test` **136/136 PASS** (`0` failures, `0` errors).

## 2. Lưu ý kỹ thuật quan trọng
- Flyway migrations đã dùng `V1` → `V13` → migration kế tiếp đặt `V14__...`.
- Tách làn cổng: Preview `:8080/:3000` (AI không chạm); E2E `:8081/:3001` dùng `NEXT_DIST_DIR=.next-e2e`.

## 3. Chặng tiếp theo trong Ca Tối
1. **`F3-2 [P0]`**: Auth UI Editorial (`/login`, `/register`, `/forgot-password`, `/reset-password`).
2. **`F3-3 [P0]`**: Checkout 3 Bước (`/checkout`).
3. **`F3-4 [P0]`**: Trang Thanh Toán VietQR, VNPay Return & In Biên Lai.
