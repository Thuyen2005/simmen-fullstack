# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Hoàn tất Ca Sáng #3 (3/3 chặng)
- **`F2-2 [P0]` (`0cbfd4f`)**: Hoàn tất Catalog (`/products`) đồng bộ URL (`categoryId`, `q`, `minPrice`, `maxPrice`, `size`, `sort`, `page`), Desktop Sidebar + Mobile `Sheet`, Active Filter Chips (`layoutId`), Skeleton, EmptyState & Quick View; sửa triệt để `StaggerGrid immediate` và `Sheet`/`Dialog` `opacity: 1`.
- **`F2-3 [P0]` (`47f9888`)**: Hoàn tất `/products/[id]` + Review API v1 (`GET /api/v1/products/{id}` lọc sao + Verified Buyer batched query, `POST /api/v1/products/{id}/reviews`), Gallery zoom/Lightbox, Variant Selector, **Smart Size Recommender** (`175cm/70kg → L`), Tabs & Sticky Buy Bar.
- **`F2-4 [P0]`**: Hoàn tất **Slide-over Mini Cart Drawer** & trang `/cart` + route shell `/checkout` — `NumberTicker` delta mượt, Optimistic UI + rollback khi lỗi, thanh tiến độ **Freeship 500.000₫**, `syncNotices`, gợi ý mua thêm đạt Freeship.
- **Kiểm chứng mới nhất**: Backend `130/130 PASS` (`F2-3`); Frontend `lint + tsc + build` **0 error, 0 warning**; E2E 2 lớp `:8081/:3001` Desktop `1440×900` Light/Dark & Mobile `390×844` **0 console error**, giữ đúng giỏ hàng qua `JSESSIONID` sau reload F5, 0 ảnh vỡ, `/checkout` HTTP 200; đã tắt sạch `:8081/:3001`.

## 2. Lưu ý kỹ thuật quan trọng
- Flyway migrations đã dùng `V1` → `V12` → migration kế tiếp bắt buộc đặt `V13__...`.
- Tách làn cổng: Preview `:8080/:3000` (AI không chạm); E2E `:8081/:3001` dùng `NEXT_DIST_DIR=.next-e2e` và đã tắt sạch.

## 3. 3 chặng kế tiếp (Round 2 → Round 3)
1. **`F2-5 [P1]`**: Kho Voucher (`/vouchers`) & Wishlist (`/wishlist`) kèm `/api/v1/vouchers`, `/api/v1/wishlist`.
2. **`F2-6 [P1]`**: Hệ thống Showroom (`mapcn`) & Bộ trang tin cậy (`/about`, `/policies`, `/faq`).
3. **`F3-1 [P0]`**: Backend Checkout, Orders, Payments & Account REST API v1.
