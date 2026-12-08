# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại (Ca Sáng #2 — 2/3 chặng)
- **`F1-4 [P0]` (`d142dca`)**: SIMMEN Luxury Design System v3, Motion Primitives, `Navbar` + `⌘K` Search + `MobileBottomNav` + `Footer`, 12 route shells HTTP 200.
- **`F1-5 [P1]`**: Bổ sung `ProductService.scheduleRollbackImageCleanup` (dọn file upload mồ côi khi rollback `@Transactional`), `V12__performance_and_covering_indexes.sql` (4 composite/covering/filtered index cho `Orders`, `OrderDetails`, `Notifications`), `LoyaltyService` UUID fallback, và `LoginAttemptTracker.evictIfNeeded` synchronized.
- **Kiểm chứng `F1-5`**: `cd backend; .\mvnw.cmd test` **129/129 PASS** (kèm 4 test mới trong `F15HardeningTest`).

## 2. Lưu ý kỹ thuật quan trọng
- Flyway migrations đã dùng `V1` → `V12` → migration kế tiếp bắt buộc đặt `V13__...`.
- Tách làn cổng: Preview `:8080/:3000`; AI E2E `:8081/:3001` (`NEXT_DIST_DIR=.next-e2e`).

## 3. Chặng tiếp theo
1. **`F2-1 [P0]`**: Trang chủ Editorial Luxury (`/`) với Hero Carousel 3 slide, Editorial Marquee, Visual Category Bento Grid & `ProductCard` Quick Add Size.
2. **`F2-2 [P0]`**: Catalog & Bộ lọc Đa Chiều (`/products`).
3. **`F2-3 [P0]`**: Trang Chi Tiết Sản Phẩm & Smart Size Recommender (`/products/[id]`).
