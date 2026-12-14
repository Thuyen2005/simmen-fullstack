# HANDOFF — SIMMEN Fullstack Monorepo

## Trạng thái hiện tại
- **Round 11–20**: Hoàn tất 100% (`F20-1`..`F20-3`) và đã kiểm chứng sạch trên `:8081` & `:3001`.
- **Tổng kết Round 20 (`F20-3`)**:
  - Vá hydration mismatch cho `unreadCount` & `useReducedMotion()` bằng `useMounted()` trong `notifications-view.tsx`.
  - Backend: `mvnw test` **153/153 PASS** (`SimmenDbConnectionTest` **2/2 PASS** sau khi reset `SIMMEN_DB.sql`).
  - Frontend: `Vitest` **31/31 PASS** (9 files), `next typegen`, `eslint`, `tsc --noEmit`, `next build` (`43/43` routes) **0 error**.
  - E2E & Browser: Playwright `npm run test:e2e` **7/7 PASS** + Browser re-audit `/account/notifications`, `/admin/products`, `/account/addresses`, `/admin/vouchers` **0 lỗi console/hydration/HTTP/overflow**.
- **Làn E2E `:8081` & `:3001`**: Đã tắt sạch (`STOPPED`).

## Chặng tiếp theo (Round 21)
1. **`F21-1 [P0]`**: Áp dụng `copyTextToClipboard` & text đổi điểm động ở `LoyaltyView`, thêm retry state ở `OrderDetailView`.
2. **`F21-2 [P1]`**: Kích hoạt `triggerCatalogRevalidate` khi duyệt/xóa review & polish busy spinner ở `AdminReviewsView`.
3. **`F21-3 [P1]`**: Regression sweep toàn bộ Backend, Frontend, Playwright E2E, Browser spot-check & reset DB.
