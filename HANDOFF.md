# HANDOFF — SIMMEN Fullstack Monorepo

## Trạng thái hiện tại
- **Round 11–19**: Hoàn tất 100% và đã kiểm chứng sạch trên `:8081` & `:3001`.
- **Round 20**:
  - `F20-1 [P0]` (đã sửa & kiểm chứng): Tách `buildVariantDrafts`, clamp stock & validate `priceOverride > 0`, đồng bộ `detail.image` sau `handleDeleteImage`, guard dialog xóa biến thể & thêm `aria-label` cho nút xóa trong `AdminProductDrawer`. Frontend `Vitest 31/31 + build` (`43` routes) PASS + Browser `/admin/products` (`Desktop Light & Mobile Dark`) PASS **0 lỗi**.
- **Làn E2E `:8081` & `:3001`**: Đã tắt sạch (`STOPPED`).

## Chặng tiếp theo
1. **`F20-2 [P1]`**: Chặn double-click `handleSetDefault` ở `AddressesView`, bỏ gọi trùng GET trong `handleMarkAllRead` ở `NotificationsView`, và validate `maxDiscount`/`minOrderAmount` ở `AdminVouchersView`.
2. **`F20-3 [P1]`**: Regression sweep toàn bộ Backend, Frontend, Playwright E2E, Browser spot-check & reset DB.
