# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Đã chốt Ca Tối (8/8 chặng hoàn tất)
1. **`F2-5 [P1]` (`04bf250`)**: Kho Voucher (`/vouchers`) & Wishlist (`/wishlist`).
2. **`F2-6 [P1]` (`1b20f17`)**: Showroom (`mapcn`) & Bộ trang tin cậy (`/about`, `/policies`, `/faq`).
3. **`F3-1 [P0]` (`8f6f425`)**: Flyway `V13__user_addresses.sql` & v1 REST APIs `/api/v1/{orders,payments,account}/**`.
4. **`F3-2 [P0]` (`082cc26`)**: Auth UI Editorial (`/login`, `/register`, `/forgot-password`, `/reset-password`).
5. **`F3-3 [P0]` (`4f079c4`)**: Checkout 3 bước (`/checkout`).
6. **`F3-4 [P0]` (`01e67fa`)**: Thanh toán VietQR động, VNPay Return & In Biên Lai (`/payment/[orderId]`, `/payment/vnpay-return`).
7. **`F4-1 [P0]` (`e1949ae`)**: Account Shell (`/account/**`), Đơn hàng, Chi tiết đơn (Timeline, Hủy, Mua lại, In hóa đơn) & Tra cứu đơn (`/track-order`).
8. **`F4-2 [P1]`**: Hồ sơ cá nhân & đổi mật khẩu (`/account/profile`), Sổ địa chỉ CRUD (`/account/addresses`), Điểm thưởng & đổi Voucher Loyalty (`/account/loyalty`) kèm fix `min-w-0` Mobile `390px`.

## 2. Kiểm chứng cuối cùng
- **Backend**: `.\mvnw.cmd test` **136/136 PASS** (`0` failures, `0` errors).
- **Frontend**: `npx next typegen && npm run lint && npx tsc --noEmit && npm run build` **0 error, 0 warning** (28 routes).
- **E2E & DB**: Đã kiểm chứng trên `:8081/:3001` Desktop `1440×900` & Mobile `390×844` Light/Dark (**0 console error, 0 overflow**), đã tắt sạch `:8081/:3001` và reset DB sạch bằng `SIMMEN_DB.sql`.

## 3. 3 Việc kế tiếp
1. **`F4-3 [P1]`**: Trung Tâm Thông Báo (`/account/notifications` + Bell Dropdown Navbar) & Verified Reviews.
2. **`F5-1 [P0]`**: Backend Admin REST API v1 (`/api/v1/admin/**`).
3. **`F5-2 [P0]`**: Admin Studio Layout, Dashboard KPI & Biểu đồ Recharts (`/admin`).
