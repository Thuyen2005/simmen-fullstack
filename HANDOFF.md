# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Hoàn tất Ca Sáng (3/3 chặng)
- **`F1-1 [P0]` (`befee6d`)**: Gộp sạch `frontend/` vào monorepo root, cấu hình `next.config.ts` proxy + images, tạo `scripts/dev-preview.ps1` (`:8080/:3000`) & `scripts/e2e-servers.ps1` (`:8081/:3001`).
- **`F1-2 [P0]` (`e45bb0f`)**: Hạ tầng REST API v1 (`ApiResponse`, `PageResponse`, `V1ApiExceptionHandler` ProblemDetail), CORS, `SecurityConfig` + `RateLimitFilter`, và `V1AuthController` (`/api/v1/auth/**`).
- **`F1-3 [P0]`**: Bổ sung `V1CatalogController` (`/api/v1/home`, `/api/v1/categories`, `/api/v1/products`, `/api/v1/products/{id}`), 10 Catalog DTOs, `ProductRepository.findCoverImagesByCategory()`, `ReviewService.getRatingBreakdown()`.
- **Kiểm chứng mới nhất**: Backend `.\mvnw.cmd test` **125/125 PASS** (`0` fail, `0` skipped); Frontend `lint + tsc + build` **0 error**; Browser E2E `:8081/:3001` Desktop `1440×900` & Mobile `390×844` Light/Dark **0 console/hydration error**, proxy `/api/v1/**` & `/images_simmen/**` 200 OK.

## 2. Lưu ý kỹ thuật quan trọng
- Flyway migrations đã dùng `V1` → `V11` → migration kế tiếp ở `F1-5` bắt buộc đặt `V12__...`.
- Khi bắt đầu `F1-4` (Frontend Design System & Global Shell): **bắt buộc** đọc `DESIGN.md` và tra cứu `frontend/node_modules/next/dist/docs/`.
- Tách làn cổng: Preview `:8080/:3000` (AI không chạm); E2E `:8081/:3001` đã tắt sạch.

## 3. 3 chặng kế tiếp (Round 1 → Round 2)
1. **`F1-4 [P0]`**: SIMMEN Luxury Design System v3, Motion Primitives (`Reveal`, `StaggerGrid`, `SheenButton`, `NumberTicker`, `PageTransition`) & Global Shell (`Navbar`, `⌘K` Command Search, `MobileBottomNav`, `Footer`).
2. **`F1-5 [P1]`**: Backend Hardening (dọn file upload mồ côi khi rollback, Flyway `V12` indexes, `LoyaltyService` SecureRandom, tối ưu `LoginAttemptTracker.evictIfNeeded`).
3. **`F2-1 [P0]`**: Trang chủ Editorial Luxury (`/`) với Hero Carousel, Marquee, Visual Category Bento Grid, và `ProductCard` Quick Add Size.
