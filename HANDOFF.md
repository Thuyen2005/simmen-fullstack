# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Round 12 (`F12-1` Done, Autopilot)
- **Round 11 (`F11-1`..`F11-4`)**: Hoàn tất (`9437a7b`..`95e578f`).
- **`F12-1 [P0]` (Done)**: Thêm `onSessionInvalidated` + `clearCsrfCache()` khi `401` ở `api-client.ts`, listener dọn auth + dedupe toast + redirect `/login?error=expired|locked` trong `storefront-provider.tsx` & banner trên `login-form.tsx`.
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F12-1`)
- **Frontend**: `Vitest 28/28 (8 files) + next typegen + lint + tsc + build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: Browser Desktop `1440×900` Light (`/login?error=expired`, `/login?error=locked`) & Mobile `390×844` Dark (`/login?error=locked`) — **0 console/hydration/4xx-5xx/overflow lỗi**; đã tắt `:8081/:3001`.

## 3. Việc Kế Tiếp (Round 12)
1. **`F12-2 [P0]`**: Tự động validate & áp mã voucher từ `/checkout?voucher=CODE`.
2. **`F12-3 [P1]`**: Lọc CSV theo `q` cho Admin Orders, đưa `/api/v1/orders/track` vào bucket `AUTH` rate limit, mở rộng `<select>` Danh mục ở Product Drawer.
3. **`F12-4 [P1]`**: Mở rộng `e2e-smoke.mjs` & tổng kiểm tra hồi quy Round 12.
