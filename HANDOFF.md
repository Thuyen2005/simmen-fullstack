# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Tổng Kết Ca Tối (8/8 chặng — Hoàn Tất Round 7 & Round 8)
- **`F7-1 [P0]` (`672035f`)**: `POST /api/internal/revalidate` (check `ADMIN`), `revalidateCatalogCache()` + `next/image` AVIF/WebP (`dangerouslyAllowLocalIP: true`).
- **`F7-2 [P1]` (`3eadd6c`)**: `.github/workflows/ci.yml` (`backend-compile`, `frontend-ci`, `docker-validate`) & `frontend/scripts/e2e-smoke.mjs` (`npm run test:e2e`).
- **`F7-3 [P1]` (`04adb19`)**: `deploy/Caddyfile`, `caddy` (`prod-tls`) trong `docker-compose.yml`, `RequestCorrelationFilter` (`X-Request-Id` + MDC), `/api/health?strict=true`.
- **`F7-4 [P1]` (`36554ff`)**: `V15__stock_alerts.sql`, `POST /api/v1/products/{id}/stock-alerts`, `RecentlyViewedStrip` (`useSyncExternalStore`), `PrintInvoiceHeader` 4 trang, sửa `/cart` hydration & `use cache`.
- **`F8-1 [P0]` (`9b3a37f`)**: Next 16 `"use cache"` trên `/vouchers` & `/products/[id]` + `wishlist-view.tsx` `useMounted()` + `next/dynamic`.
- **`F8-2 [P1]` (`a1b6181`)**: `V1AdminStockAlertController`, `EmailService.sendStockAlertNotification()`, `AdminStockAlertsPanel` trên `/admin/products`.
- **`F8-3 [P1]` (`ee27fa4`)**: Error `Thử lại` trên `/account/orders`, `voucherLockRef` ở `/checkout`, `cache-tags.ts` + Vitest.
- **`F8-4 [P1]` (`[x]` vừa xong)**: Mở rộng `e2e-smoke.mjs` 6/6 suite + kiểm chứng toàn diện Backend/Frontend/Playwright.

## 2. Trạng Thái Sạch & Kiểm Chứng Cuối Cùng
- **Backend**: `cd backend && .\mvnw.cmd test` — **146/146 PASS (`BUILD SUCCESS`)**, Flyway `V1`–`V15` đồng bộ.
- **Frontend**: `Vitest 25/25 (8 files) + next typegen + eslint + tsc --noEmit + next build` — **0 error (39 routes)**.
- **Automated E2E (`npm run test:e2e`)**: **6/6 suite PASS** trên `:8081/:3001`.
- **Môi trường**: Đã tắt sạch `:8081/:3001`, reset SQL Server sạch (`SIMMEN_DB.sql`), không đụng cổng `8080`/`3000`.

## 3. Gợi Ý Kiểm Tra Buổi Sáng (`http://localhost:3000`)
1. Chạy Preview: `.\scripts\dev-preview.ps1 -Action start` rồi mở `/`, `/products/5` (dải "Thiết kế vừa xem" + nút nhận báo có size), `/vouchers`, `/cart`, `/wishlist`, `/admin/products` (khối "Yêu cầu chờ báo có hàng").
2. Kiểm tra `docs/DEPLOY_FULLSTACK.md` nếu muốn chạy thử `docker compose --profile prod-tls`.
3. Chạy Deep-Audit 7 trụ cột nếu muốn mở **Round 9** (hoặc kiểm thử mail SMTP thật qua Mailhog `--profile dev`).
