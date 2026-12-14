# HANDOFF — SIMMEN Fullstack Monorepo

## Trạng thái hiện tại
- **Round 11–21**: Hoàn tất 100% (`F21-1`..`F21-3`) và đã kiểm chứng sạch trên `:8081` & `:3001`.
- **Tổng kết Round 21 (`F21-3`)**:
  - Backend: `mvnw test` **153/153 PASS** (`SimmenDbConnectionTest` **2/2 PASS** sau khi reset `SIMMEN_DB.sql`).
  - Frontend: `Vitest` **31/31 PASS** (9 files), `next typegen`, `eslint`, `tsc --noEmit`, `next build` (`43/43` routes) **0 error**.
  - E2E & Browser: Playwright `npm run test:e2e` **7/7 PASS** + Browser spot-check `/`, `/account/loyalty`, `/account/orders`, `/admin/reviews` **0 lỗi console/hydration/HTTP/broken images/overflow**.
- **Làn E2E `:8081` & `:3001`**: Đã tắt sạch (`STOPPED`).

## Chặng tiếp theo (Round 22)
1. **`F22-1 [P0]`**: Chặn hydration mismatch auth trên `AccountOverviewView` (`useMounted()`) & `TrackOrderView` (`useMounted()` cho auto-fill & link `/account/orders`).
2. **`F22-2 [P1]`**: Bọc `useMounted()` cho `isAdmin` trên 6 màn Admin Studio views (`Products`, `Categories`, `Orders`, `Users`, `Vouchers`, `Reviews`).
3. **`F22-3 [P1]`**: Regression sweep toàn bộ Backend, Frontend, Playwright E2E, Browser spot-check & reset DB.
