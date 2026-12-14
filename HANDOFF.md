# HANDOFF — SIMMEN Fullstack Monorepo

## Trạng thái hiện tại
- **Round 11–20**: Hoàn tất 100% và đã kiểm chứng sạch trên `:8081` & `:3001`.
- **Round 21**:
  - `F21-1 [P0]` (đã sửa & kiểm chứng): Chuẩn hóa `copyTextToClipboard` & text đổi điểm động ở `LoyaltyView`; thêm `retryTick` + nút `"Thử lại"` ở `OrderDetailView`. Frontend `Vitest 31/31 + build` (`43` routes) PASS + Browser `/account/loyalty`, `/account/orders`, `/account/orders/999999` Desktop Light & Mobile Dark **0 lỗi**.
- **Làn E2E `:8081` & `:3001`**: Đã tắt sạch (`STOPPED`).

## Chặng tiếp theo
1. **`F21-2 [P1]`**: Kích hoạt `triggerCatalogRevalidate(productId)` khi duyệt/xóa đánh giá & polish busy state (`disabled={busyId !== null}` + spinner `Loader2`) ở `AdminReviewsView`.
2. **`F21-3 [P1]`**: Chạy trọn bộ Backend `mvnw test`, Frontend Gate, Playwright `npm run test:e2e`, Browser spot-check, reset `SIMMEN_DB.sql` + `SimmenDbConnectionTest`.
