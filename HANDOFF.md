# HANDOFF — SIMMEN Fullstack Monorepo

## Trạng thái hiện tại
- **Round 11–18**: Hoàn tất 100% và đã kiểm chứng sạch trên `:8081` & `:3001`.
- **Round 19**:
  - `F19-1 [P0]` (commit `f0afed0`): `data-scroll-behavior="smooth"` trên `<html>` + shared `copyTextToClipboard` cho trang chủ & `/vouchers` (PASS).
  - `F19-2 [P1]` (đã sửa & kiểm chứng): thêm `retryTick` + nút `"Thử xác minh lại"` (`vnpay-return-view.tsx`) và dùng `copyTextToClipboard` trong `payment-view.tsx`; Frontend Gate PASS (`Vitest 31/31`, `0` lỗi lint/tsc, `43/43` routes) + Browser `/payment/vnpay-return`, `/about`, `/policies` PASS (`0` lỗi console/HTTP/overflow/ảnh vỡ).
- **Làn E2E `:8081` & `:3001`**: Đã tắt sạch (`STOPPED`).

## Chặng tiếp theo
1. **`F19-3 [P1]`**: Chạy trọn bộ Backend `mvnw test`, Frontend Gate, Playwright `npm run test:e2e`, Browser spot check, reset `SIMMEN_DB.sql` + `SimmenDbConnectionTest`.
2. **Deep-Audit Round 20**: Rà soát 7 trụ cột trên các phần còn lại của backend & frontend để sinh Round nâng cấp kế tiếp.
