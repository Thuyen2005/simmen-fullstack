# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Đang chạy Ca Tối (7/8 chặng xong)
- **`F2-5 [P1]` (`04bf250`)**: Kho Voucher (`/vouchers`) & Wishlist (`/wishlist`).
- **`F2-6 [P1]` (`1b20f17`)**: Showroom (`mapcn`) & Bộ trang tin cậy (`/about`, `/policies`, `/faq`).
- **`F3-1 [P0]` (`8f6f425`)**: Flyway `V13__user_addresses.sql` & v1 REST APIs `/api/v1/{orders,payments,account}/**` (`136/136 PASS`).
- **`F3-2 [P0]` (`082cc26`)**: Auth UI Editorial (`/login`, `/register`, `/forgot-password`, `/reset-password`).
- **`F3-3 [P0]` (`4f079c4`)**: Checkout 3 bước (`/checkout`).
- **`F3-4 [P0]` (`01e67fa`)**: Thanh toán VietQR động, VNPay Return & In Biên Lai.
- **`F4-1 [P0]`**: Account Shell (`/account/**`), Tổng quan, Đơn hàng + lọc/phân trang, Chi tiết đơn (Timeline, Hủy đơn Dialog, Mua lại, In Hóa Đơn), Tra cứu đơn công khai `/track-order`.
- **Kiểm chứng mới nhất**: Frontend `next typegen + lint + tsc + build` **0 error, 0 warning**; E2E `:8081/:3001` **0 console error, 0 overflow**; đã tắt `:8081/:3001` & reset DB sạch.

## 2. Lưu ý kỹ thuật quan trọng
- Flyway migrations đã dùng `V1` → `V13` → migration kế tiếp đặt `V14__...`.
- `AccountShell` tách `<Suspense>` riêng cho `AccountNavSidebar`/`AccountMobileTabs` để không ẩn `{children}` khi prerender Next.js 16.

## 3. Chặng tiếp theo trong Ca Tối
1. **`F4-2 [P1]`**: Hồ Sơ, Sổ Địa Chỉ & Điểm Thưởng Loyalty (`/account/profile`, `/account/addresses`, `/account/loyalty`).
2. **`F4-3 [P1]`**: Trung Tâm Thông Báo (`/account/notifications`) & Verified Reviews.
3. **`F5-1 [P0]`**: Backend Admin REST API v1 (`/api/v1/admin/**`).
