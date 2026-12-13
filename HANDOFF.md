# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Đang Chạy Ca Tối (Round 9: `F9-1` Done)
- **`F9-1 [P0]` (Done)**: Đã chuyển 100% frontend (`cart`, `vouchers/validate`, `products/suggest`, `products/{id}/quick-view`, `payments/{orderId}/status`) & `e2e-smoke.mjs` sang chuẩn `/api/v1/**` (`ApiResponse<T>` + `ProblemDetail`), giữ tương thích ngược `/api/**` cũ.
- **`docs/NEEDS_HUMAN.md`**: `CLEAR`.

## 2. Kiểm chứng gần nhất (`F9-1`)
- **Backend**: `cd backend && .\mvnw.cmd test` — **149/149 PASS (`BUILD SUCCESS`)**.
- **Frontend**: `Vitest 25/25 (8 files) + next typegen + lint + tsc + build` — **0 error (39 routes)**.
- **E2E (`:8081/:3001`)**: `npm run test:e2e` **6/6 suite PASS**, Browser Desktop `1440×900` Light & Mobile `390×844` Dark 0 legacy `/api/*` call, 0 console/overflow/broken-image lỗi; đã tắt `:8081/:3001` & reset DB sạch (`SIMMEN_DB.sql`).

## 3. 3 Việc Kế Tiếp (Round 9)
1. **`F9-2 [P1]`**: Chuẩn hóa 14 thẻ `<img>` thô ở Account/Checkout/Track/Admin sang `SimmenImage`.
2. **`F9-3 [P1]`**: Thêm `pendingStockAlertCount` trên `/admin` Dashboard & gửi in-app notification khi restock.
3. **`F9-4 [P1]`**: Bổ sung `manifest.ts`, `opengraph-image.tsx`, paginated `sitemap.ts` & root `README.md`.
