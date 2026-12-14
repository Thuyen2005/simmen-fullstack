# HANDOFF — SIMMEN Fullstack Monorepo

## Trạng thái hiện tại
- **Round 11–20**: Hoàn tất 100% và đã kiểm chứng sạch trên `:8081` & `:3001`.
- **Round 21**:
  - `F21-1 [P0]` (commit `bb3e962`): `copyTextToClipboard` & text đổi điểm động ở `LoyaltyView`; `retryTick` + `"Thử lại"` ở `OrderDetailView` (PASS).
  - `F21-2 [P1]` (đã sửa & kiểm chứng): `triggerCatalogRevalidate(productId)` khi duyệt/xóa đánh giá + busy spinner ở `AdminReviewsView`. Frontend `Vitest 31/31 + build` (`43` routes) PASS + Browser `/admin/reviews` Desktop Light & Mobile Dark **0 lỗi**.
- **Làn E2E `:8081` & `:3001`**: Đã tắt sạch (`STOPPED`).

## Chặng tiếp theo
1. **`F21-3 [P1]`**: Chạy trọn bộ Backend `mvnw test`, Frontend Gate, Playwright `npm run test:e2e`, Browser spot-check, reset `SIMMEN_DB.sql` + `SimmenDbConnectionTest`.
2. **Round 22 (`F22-1`..`F22-3`)**: Bọc `useMounted()` chống hydration race trên `AccountOverviewView`, `TrackOrderView` và 6 màn Admin Studio views + regression sweep.
