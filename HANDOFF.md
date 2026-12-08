# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Đang chạy Ca Sáng #3 (1/3 chặng xong)
- **`F2-2 [P0]`**: Hoàn tất Catalog & Bộ lọc Đa Chiều (`/products`) — đồng bộ URL (`categoryId`, `q`, `minPrice`, `maxPrice`, `size`, `sort`, `page`), Desktop Sidebar + Mobile `Sheet` drawer, `ActiveFilterChips`, phân trang, Skeleton, EmptyState & Quick View. Sửa triệt để `StaggerGrid immediate` và `Sheet`/`Dialog` `opacity: 1`.
- **Kiểm chứng mới nhất**: Frontend `lint + tsc + build` **0 error, 0 warning**; E2E 2 lớp `:8081/:3001` Desktop `1440×900` Light/Dark & Mobile `390×844` **0 console error**, 12/12 ảnh OK, 0 tràn ngang, lọc/xóa chip/Quick View/Mobile Sheet PASS; đã tắt sạch `:8081/:3001`.

## 2. Lưu ý kỹ thuật quan trọng
- Flyway migrations đã dùng `V1` → `V12` → migration kế tiếp bắt buộc đặt `V13__...`.
- Tách làn cổng: Preview `:8080/:3000` (AI không chạm); E2E `:8081/:3001` dùng `NEXT_DIST_DIR=.next-e2e` và đã tắt sạch.

## 3. Chặng kế tiếp
1. **`F2-3 [P0]`**: Trang Chi Tiết Sản Phẩm (`/products/[id]`) + Review API v1.
2. **`F2-4 [P0]`**: Slide-over Mini Cart Drawer & Trang Giỏ Hàng (`/cart`).
3. **`F2-5 [P1]`**: Kho Voucher (`/vouchers`) & Wishlist (`/wishlist`).
