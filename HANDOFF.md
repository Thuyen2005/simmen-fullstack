# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Round 12 (`F12-1`..`F12-2` Done, Autopilot)
- **Round 11 (`F11-1`..`F11-4`)**: Hoàn tất (`9437a7b`..`95e578f`).
- **`F12-1 [P0]` (`571201c`)**: Global `401 SESSION_EXPIRED`/`ACCOUNT_LOCKED` recovery trong `api-client.ts`, `storefront-provider.tsx` & banner trên `login-form.tsx`.
- **`F12-2 [P0]` (Done)**: Tự động validate & áp mã `?voucher=CODE` trên `/checkout` (an toàn StrictMode) + sửa `flex-wrap`/`min-w-0` hết tràn ngang mobile `390px`.
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F12-2`)
- **Frontend**: `Vitest 28/28 (8 files) + next typegen + lint + tsc + build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: Browser Desktop `1440×900` Light & Mobile `390×844` Dark (`/vouchers` -> `"Dùng ngay"` `CHAOBAN` -> `/checkout?voucher=CHAOBAN` giảm `918.000₫` còn `888.000₫`, `formBox/asideBox` `343px`, `horizontalShift = 0`) — **0 console/hydration/4xx-5xx lỗi**; đã tắt `:8081/:3001`.

## 3. Việc Kế Tiếp (Round 12)
1. **`F12-3 [P1]`**: Lọc CSV theo `q` cho Admin Orders, đưa `/api/v1/orders/track` vào bucket `AUTH` rate limit, mở rộng `<select>` Danh mục ở Product Drawer.
2. **`F12-4 [P1]`**: Mở rộng `e2e-smoke.mjs` & tổng kiểm tra hồi quy Round 12 + reset DB `SIMMEN_DB.sql`.
