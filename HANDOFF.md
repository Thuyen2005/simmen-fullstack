# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Round 19 (`F19-1` Done, Autopilot)
- **Round 18 (`F18-1`..`F18-3`)**: Hoàn tất (`5ae738e`, `33aaece`, `7e03916`).
- **`F19-1 [P0]` (Done)**: Thêm `data-scroll-behavior="smooth"` (`layout.tsx`), helper `copyTextToClipboard` (`src/lib/clipboard.ts` + 3 tests) cho `voucher-strip.tsx` & `voucher-center-view.tsx`.
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F19-1`)
- **Frontend**: `Vitest 31/31 (9 files) + next typegen + lint + tsc + build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: Browser `/` & `/vouchers` Desktop Light & Mobile `390×844` Dark (`<html data-scroll-behavior="smooth">`, copy voucher) — **0 lỗi**; đã tắt `:8081/:3001`.

## 3. Việc Kế Tiếp (Round 19)
1. **`F19-2 [P1]`**: Nút `"Thử xác minh lại"` ở `vnpay-return-view.tsx` & dùng `copyTextToClipboard` ở `payment-view.tsx`.
2. **`F19-3 [P1]`**: Tổng kiểm tra hồi quy Round 19 & reset DB sạch.
