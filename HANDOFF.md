# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Round 18 (`F18-1` Done, Autopilot)
- **Round 17 (`F17-1`..`F17-3`)**: Hoàn tất (`454fc9a`, `6b9e3ad`, `540b04f`).
- **`F18-1 [P0]` (Done)**: Thêm `/payment` vào `onSessionInvalidated` (`storefront-provider.tsx`) & thay `--sm-surface-elevated` bằng `bg-muted` (`showrooms-view.tsx`).
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F18-1`)
- **Frontend**: `Vitest 28/28 (8 files) + next typegen + lint + tsc + build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: Browser `/showrooms` Desktop Light & Mobile `390×844` Dark — **0 overflow, 0 lỗi**; đã tắt `:8081/:3001`.

## 3. Việc Kế Tiếp (Round 18)
1. **`F18-2 [P1]`**: Auto-expand FAQ đầu tiên khi đổi filter (`faq-view.tsx`) & thanh tiến độ `0%` khi voucher hết lượt (`voucher-center-view.tsx`).
2. **`F18-3 [P1]`**: Tổng kiểm tra hồi quy Round 18 & reset DB sạch.
