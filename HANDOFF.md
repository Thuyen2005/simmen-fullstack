# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Đang chạy Ca Tối Round 8 (5/8 chặng)
- **Round 7 (`F7-1`..`F7-4`)**: Hoàn tất (`36554ff`).
- **`F8-1 [P0]` (`[x]` vừa xong)**: Mở rộng Next 16 `"use cache"` sang `/vouchers` & `/products/[id]` (`getCachedPublicVouchers`, `getCachedProductDetail`, tag `productCacheTag()`), thêm `useMounted()` + `next/dynamic` trên `wishlist-view.tsx`.

## 2. Kiểm chứng cuối cùng (`F8-1`)
- **Frontend Gate**: `Vitest 23/23 PASS` + `next typegen && lint && tsc --noEmit && build` (**0 error, 39 routes**).
- **E2E `:8081/:3001`**: Desktop Light (`/vouchers`, `/`) & Mobile `390×844` Dark (`/wishlist`, `/products/5`) đạt **0 console/hydration/overflow lỗi**; đã tắt sạch `:8081/:3001`.

## 3. Việc kế tiếp
- Tiếp tục **`F8-2 [P1]`** (Admin Stock Alerts Dashboard & Restock Dispatch Loop) -> **`F8-3 [P1]`** -> **`F8-4 [P1]`** (đạt mốc 8/8 chặng Ca Tối).
