# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Đang chạy Ca Sáng #3 (2/3 chặng xong)
- **`F2-2 [P0]` (`0cbfd4f`)**: Hoàn tất Catalog (`/products`) URL-synced multi-filter, Desktop Sidebar + Mobile `Sheet`, Active Chips, Quick View, sửa triệt để `StaggerGrid immediate` & `Sheet`/`Dialog` `opacity: 1`.
- **`F2-3 [P0]`**: Hoàn tất `/products/[id]` + Review API v1 — lọc sao & Verified Buyer batched query trên `GET /api/v1/products/{id}`, `POST /api/v1/products/{id}/reviews` (rate limit `AUTH` + Bean Validation), Gallery zoom/Lightbox, Variant Selector, **Smart Size Recommender** (vóc dáng nam Việt), Tabs, Sticky Buy Bar.
- **Kiểm chứng mới nhất**: Backend `130/130 PASS`; Frontend `lint + tsc + build` **0 error, 0 warning**; E2E 2 lớp `:8081/:3001` Desktop `1440×900` Light/Dark & Mobile `390×844` **0 console error**, Lightbox/Smart Size (`175cm/70kg → L`)/StickyBuyBar/404 EmptyState PASS; đã tắt sạch `:8081/:3001`.

## 2. Lưu ý kỹ thuật quan trọng
- Flyway migrations đã dùng `V1` → `V12` → migration kế tiếp bắt buộc đặt `V13__...`.
- Tách làn cổng: Preview `:8080/:3000` (AI không chạm); E2E `:8081/:3001` dùng `NEXT_DIST_DIR=.next-e2e` và đã tắt sạch.

## 3. Chặng kế tiếp
1. **`F2-4 [P0]`**: Slide-over Mini Cart Drawer & Trang Giỏ Hàng (`/cart`) với thanh tiến độ Freeship `500.000₫`.
2. **`F2-5 [P1]`**: Kho Voucher (`/vouchers`) & Wishlist (`/wishlist`).
3. **`F2-6 [P1]`**: Hệ thống Showroom (`mapcn`) & Bộ trang tin cậy (`/about`, `/policies`, `/faq`).
