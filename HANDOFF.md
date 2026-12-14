# HANDOFF — SIMMEN Fullstack Monorepo

## Trạng thái hiện tại
- **Round 11–19**: Hoàn tất 100% (`F19-1`..`F19-3`) và đã kiểm chứng sạch trên `:8081` & `:3001`.
- **Tổng kết Round 19 (`F19-3`)**:
  - Backend: `mvnw test` **153/153 PASS** (`SimmenDbConnectionTest` **2/2 PASS** sau khi reset `SIMMEN_DB.sql`).
  - Frontend: `Vitest` **31/31 PASS** (9 files), `next typegen`, `eslint`, `tsc --noEmit`, `next build` (`43/43` routes) **0 error**.
  - E2E & Browser: Playwright `npm run test:e2e` **7/7 PASS** + Browser Desktop `1440×900` Light & Mobile `390×844` Dark **0 lỗi**.
- **Làn E2E `:8081` & `:3001`**: Đã tắt sạch (`STOPPED`).

## Chặng tiếp theo (Round 20)
1. **`F20-1 [P0]`**: Đồng bộ `variantDrafts`, validation giá riêng biến thể, đồng bộ ảnh chính khi xóa gallery & disable/aria-label nút xóa trong `AdminProductDrawer`.
2. **`F20-2 [P1]`**: Chống double-click `handleSetDefault` ở `AddressesView`, bỏ gọi trùng GET khi `markAllRead` ở `NotificationsView`, và validate `maxDiscount`/`minOrderAmount` ở `AdminVouchersView`.
3. **`F20-3 [P1]`**: Regression sweep toàn bộ Backend, Frontend, Playwright E2E, Browser spot-check & reset DB.
