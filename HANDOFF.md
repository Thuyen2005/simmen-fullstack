# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Hoàn Tất Round 7 (4/8 chặng Ca Tối)
1. **`F7-1 [P0]` (`672035f`)**: `POST /api/internal/revalidate` (check `ADMIN`), `revalidateCatalogCache()` + `next/image` AVIF/WebP (`dangerouslyAllowLocalIP: true`).
2. **`F7-2 [P1]` (`3eadd6c`)**: `.github/workflows/ci.yml` & `frontend/scripts/e2e-smoke.mjs` (`npm run test:e2e`, 5/5 suite PASS).
3. **`F7-3 [P1]` (`04adb19`)**: `deploy/Caddyfile`, `caddy` (`prod-tls`), `RequestCorrelationFilter` (`X-Request-Id`), `/api/health` readiness.
4. **`F7-4 [P1]` (`[x]` vừa xong)**: `V15__stock_alerts.sql` + `POST /api/v1/products/{id}/stock-alerts`, `RecentlyViewedStrip` (`useSyncExternalStore`), `PrintInvoiceHeader` thống nhất 4 trang, và sửa triệt để `/cart` hydration + `getCachedProductCatalog`.

## 2. Kiểm chứng cuối cùng (`F7-4`)
- **Backend**: `.\mvnw.cmd test` — **145/145 PASS (`BUILD SUCCESS`)**.
- **Frontend**: `Vitest 23/23 PASS` + `next typegen && lint && tsc --noEmit && build` (**0 error, 39 routes**).
- **E2E**: Đã kiểm chứng Desktop Light & Mobile `390×844` Dark trên `:8081/:3001` (0 console/hydration/overflow/image error), tắt sạch server & reset DB (`SIMMEN_DB.sql`).

## 3. Việc kế tiếp
- Chạy Deep-Audit 7 trụ cột, sinh **Round 8 (`F8-1`..`F8-4`)** và thực hiện tiếp các chặng còn lại trong giới hạn 8 chặng Ca Tối.
