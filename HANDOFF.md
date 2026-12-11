# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Đang chạy Ca Tối Round 7 (2/8 chặng)
- **`F7-1 [P0]` (`672035f`)**: `POST /api/internal/revalidate` (check `ADMIN`), `revalidateCatalogCache()` + `next/image` AVIF/WebP (`dangerouslyAllowLocalIP: true`).
- **`F7-2 [P1]` (`[x]` vừa xong)**: Tạo `.github/workflows/ci.yml` (`backend-compile`, `frontend-ci`, `docker-validate`) và `frontend/scripts/e2e-smoke.mjs` + script `npm run test:e2e`.

## 2. Kiểm chứng cuối cùng (`F7-2`)
- **Frontend Gate**: `Vitest 21/21 PASS` + `next typegen && lint && tsc --noEmit && build` (**0 error**).
- **Automated E2E (`npm run test:e2e` -> `:8081/:3001`)**: **5/5 suite PASS** (Health & 8 SSR routes, Catalog/Search, Guest Cart -> Register/Login Merge -> COD Order -> Track -> Cancel, Anonymous Revalidate 401, Admin Auth + Category CRUD + Cache Revalidate).
- **Clean state**: Đã tắt `:8081/:3001`, reset SQL Server sạch (`SIMMEN_DB.sql`).

## 3. Việc kế tiếp
- Tiếp tục **`F7-3 [P1]`** (Caddy TLS Reverse Proxy & Observability) -> **`F7-4 [P1]`**, rồi Deep-Audit 7 trụ cột sinh Round 8 và thực hiện đến mốc 8/8 chặng.
