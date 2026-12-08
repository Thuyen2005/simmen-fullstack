# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Hoàn tất Ca Sáng #2 (3/3 chặng)
- **`F1-4 [P0]` (`d142dca`)**: SIMMEN Luxury Design System v3 (`globals.css` Light/Dark WCAG AA, `Playfair Display` + `Be Vietnam Pro`), Motion Primitives, `api-client`/`server-api`, `Navbar`, `⌘K` Command Search, `MobileBottomNav`, `Footer`, 12 route shells HTTP 200.
- **`F1-5 [P1]` (`d95f360`)**: Backend Hardening (`ProductService.scheduleRollbackImageCleanup`, Flyway `V12__performance_and_covering_indexes.sql` 4 indexes, `LoyaltyService` UUID fallback, `LoginAttemptTracker` synchronized eviction). `.\mvnw.cmd test` **129/129 PASS**.
- **`F2-1 [P0]`**: Trang chủ Editorial Luxury (`/`) — `HeroCarousel` 3 slide, `EditorialMarquee`, `CategoryBento`, `ProductCard` tích hợp Quick Add Size & `ProductQuickViewDialog`, `VoucherStrip`, `BrandStorySection` & Trust Strip.
- **Kiểm chứng mới nhất**: Backend `129/129 PASS`; Frontend `lint + tsc + build` **0 error**; E2E 2 lớp `:8081/:3001` Desktop `1440×900` Light/Dark & Mobile `390×844` **0 console error**, 24/24 ảnh OK, Quick Add Size tăng badge `1`, Quick View load variants OK, Visual Craft đạt chuẩn `DESIGN.md`.

## 2. Lưu ý kỹ thuật quan trọng
- Flyway migrations đã dùng `V1` → `V12` → migration kế tiếp bắt buộc đặt `V13__...`.
- Tách làn cổng: Preview `:8080/:3000` (AI không chạm); E2E `:8081/:3001` dùng `NEXT_DIST_DIR=.next-e2e` (đã thêm vào `eslint.config.mjs` `globalIgnores`) và đã tắt sạch.

## 3. 3 chặng kế tiếp (Round 2)
1. **`F2-2 [P0]`**: Catalog & Bộ lọc Đa Chiều (`/products`) đồng bộ URL (`categoryId`, `q`, `minPrice`, `maxPrice`, `size`, `sort`, `page`), Sidebar + Mobile Sheet, Active Filter Chips.
2. **`F2-3 [P0]`**: Trang Chi Tiết Sản Phẩm (`/products/[id]`) — Gallery zoom/lightbox, Variant selector, Smart Size Recommender, Tabs + Đánh giá thật, Sticky Buy Bar.
3. **`F2-4 [P0]`**: Slide-over Mini Cart Drawer & Trang Giỏ Hàng (`/cart`) với thanh tiến độ Freeship `500.000₫`.
