# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại (Ca Sáng #2 — 1/3 chặng)
- **`F1-4 [P0]` (vừa xong)**: Hoàn tất SIMMEN Luxury Design System v3 (`globals.css`, `Playfair Display` + `Be Vietnam Pro`, Light/Dark WCAG AA), Motion Primitives (`Reveal`, `StaggerGrid`, `SheenButton`/`SheenLink`, `NumberTicker`, `PageTransition`, `EditorialMarquee`), `api-client.ts` (auto CSRF) + `server-api.ts`, `StorefrontProvider`, `Navbar` + `⌘K` Command Search + `MobileBottomNav` + `Footer`, và 12 route shells HTTP 200. Cô lập `.next-e2e` cho `:3001` chạy song song an toàn với Preview `:3000`.
- **Kiểm chứng `F1-4`**: Frontend `lint + tsc + build` **0 error** (0 warnings); E2E `:8081/:3001` Desktop `1440×900` & Mobile `390×844` Light/Dark **0 console/hydration error**, 26 links (0 dead link), `⌘K` live suggest 5/5 ảnh OK.

## 2. Lưu ý kỹ thuật quan trọng
- Flyway migrations đã dùng `V1` → `V11` → migration kế tiếp ở `F1-5` bắt buộc đặt `V12__...`.
- Tách làn cổng: Preview `:8080/:3000` (AI không chạm); E2E `:8081/:3001` dùng `NEXT_DIST_DIR=.next-e2e` và đã tắt sạch.

## 3. Chặng tiếp theo (Ca Sáng #2)
1. **`F1-5 [P1]`**: Backend Hardening (dọn file upload mồ côi khi rollback `@Transactional`, Flyway `V12` covering indexes, `LoyaltyService` `SecureRandom`/`UUID`, tối ưu `LoginAttemptTracker.evictIfNeeded`).
2. **`F2-1 [P0]`**: Trang chủ Editorial Luxury (`/`) thay thế welcome shell bằng Hero Carousel 3 slide, Editorial Marquee, Visual Category Bento Grid & `ProductCard` Quick Add Size.
3. **`F2-2 [P0]`**: Catalog & Bộ lọc Đa Chiều (`/products`).
