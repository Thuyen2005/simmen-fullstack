# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Đang chạy Ca Tối Round 7 (1/8 chặng)
- **`F7-1 [P0]` (`[x]` vừa xong)**: Thêm `POST /api/internal/revalidate` (check `Sec-Fetch-Site`, header `X-Requested-With: SIMMEN-Admin`, xác thực `ADMIN` qua `/api/v1/auth/me`), `revalidateCatalogCache(productId)` dùng `revalidateTag(..., { expire: 0 })` + `revalidatePath`, nối `triggerCatalogRevalidate()` cho Admin Products/Categories/Vouchers, và bật `next/image` AVIF/WebP + `dangerouslyAllowLocalIP: true` qua `shouldBypassImageOptimization()`.

## 2. Kiểm chứng cuối cùng (`F7-1`)
- **Frontend**: `Vitest 21/21 PASS` + `next typegen && lint && tsc --noEmit && build` (**0 error, 39 routes**).
- **E2E `:8081/:3001`**: Desktop `1440×900` Light `/` & Mobile `390×844` Dark `/products?q=Oxford` **0 console error, 0 overflow, 0 broken image**, `/_next/image` tối ưu ảnh, sửa SP #5 ở Admin cập nhật tức thì trên `/products`.
- **Clean state**: Đã tắt `:8081/:3001`, reset SQL Server sạch (`SIMMEN_DB.sql`).

## 3. Việc kế tiếp
- Tiếp tục **`F7-2 [P1]`** -> **`F7-3 [P1]`** -> **`F7-4 [P1]`**, sau đó Deep-Audit 7 trụ cột sinh Round 8 và thực hiện tiếp trong giới hạn 8 chặng Ca Tối.
