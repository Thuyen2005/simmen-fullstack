# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Round 15 (`F15-1` Done, Autopilot)
- **Round 14 (`F14-1`..`F14-4`)**: Hoàn tất (`35cfa09`..`46d147e`).
- **`F15-1 [P0]` (Done)**: Thêm `loadedProductId` + `retryTick` chống nháy sản phẩm cũ & nút `"Thử lại"`, `max-h-[90dvh] overflow-y-auto` & ảnh mobile `aspect-[4/3]` trên `quick-view-dialog.tsx`.
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F15-1`)
- **Frontend**: `Vitest 28/28 (8 files) + next typegen + lint + tsc + build` — **0 error (43 routes)**.
- **E2E (`:8081/:3001`)**: Browser Quick View 2 sản phẩm liên tiếp (Desktop Light `1440×900` & `768×640` Dark `436px`) + Mobile `390×844` Dark `/products` — **0 overflow, 0 lỗi**; đã tắt `:8081/:3001`.

## 3. Việc Kế Tiếp (Round 15)
1. **`F15-2 [P1]`**: Sửa `TabsList` wrapping trên PDP (`product-tabs`), scroll `SmartSizeModal` & canonical `?categoryId=` JSON-LD (`products/[id]/page.tsx`).
2. **`F15-3 [P1]`**: Tổng kiểm tra hồi quy Round 15 & reset DB sạch.
