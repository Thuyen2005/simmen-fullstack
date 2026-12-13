# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Round 15 (`F15-1`..`F15-2` Done, Autopilot)
- **Round 14 (`F14-1`..`F14-4`)**: Hoàn tất (`35cfa09`..`46d147e`).
- **`F15-1 [P0]` (`0e96932`)**: `loadedProductId` + `retryTick` chống nháy sản phẩm cũ & nút `"Thử lại"`, `max-h-[90dvh] overflow-y-auto` trên `quick-view-dialog.tsx`.
- **`F15-2 [P1]` (Done)**: Sửa `TabsList` wrapping PDP (`343×92px`), `SmartSizeModal` scroll & bảng size `min-w-0`/`overflow-x-auto` (`375×519px`), và canonical `?categoryId=` Breadcrumb JSON-LD (`products/[id]/page.tsx`).
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F15-2`)
- **Frontend**: `Vitest 28/28 (8 files) + next typegen + lint + tsc + build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: Browser `/products/5` Desktop Light & Mobile `390×844` Dark (`TabsList`, `SmartSizeModal`, JSON-LD) — **0 overlap, 0 overflow, 0 lỗi**; đã tắt `:8081/:3001`.

## 3. Việc Kế Tiếp (Round 15)
1. **`F15-3 [P1]`**: Tổng kiểm tra hồi quy Round 15 (`mvnw test`, Frontend Gate, `npm run test:e2e`, Browser spot check, reset DB).
