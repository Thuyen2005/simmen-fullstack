# HANDOFF — SIMMEN Fullstack Monorepo

## Trạng thái hiện tại
- **Round 11–19**: Hoàn tất 100% và đã kiểm chứng sạch trên `:8081` & `:3001`.
- **Round 20**:
  - `F20-1 [P0]` (commit `861082e`): Đồng bộ `variantDrafts`, validation giá riêng biến thể, đồng bộ ảnh chính khi xóa gallery & a11y nút xóa trong `AdminProductDrawer` (PASS).
  - `F20-2 [P1]` (đã sửa & kiểm chứng): Guard `settingDefaultId` (`AddressesView`), dedupe GET `handleMarkAllRead` (`NotificationsView`), và validate `maxDiscount`/`minOrderAmount` (`AdminVouchersView`). Frontend `Vitest 31/31 + build` (`43` routes) PASS + Browser `/account/addresses`, `/account/notifications`, `/admin/vouchers` Desktop Light & Mobile Dark **0 lỗi**.
- **Làn E2E `:8081` & `:3001`**: Đã tắt sạch (`STOPPED`).

## Chặng tiếp theo
1. **`F20-3 [P1]`**: Chạy trọn bộ Backend `mvnw test`, Frontend Gate, Playwright `npm run test:e2e`, Browser spot check, reset `SIMMEN_DB.sql` + `SimmenDbConnectionTest`.
2. **Round 21**: Bắt đầu `F21-1` (Loyalty shared clipboard & OrderDetail retry), `F21-2` (AdminReviews revalidation + busy spinner), `F21-3` (Regression sweep).
