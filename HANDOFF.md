# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Đang chạy Ca Tối Round 7 (3/8 chặng)
- **`F7-1 [P0]` (`672035f`)**: `POST /api/internal/revalidate` (check `ADMIN`), `revalidateCatalogCache()` + `next/image` AVIF/WebP (`dangerouslyAllowLocalIP: true`).
- **`F7-2 [P1]` (`3eadd6c`)**: `.github/workflows/ci.yml` (`backend-compile`, `frontend-ci`, `docker-validate`) và `npm run test:e2e`.
- **`F7-3 [P1]` (`[x]` vừa xong)**: `deploy/Caddyfile`, `caddy` (`profiles: ["prod-tls"]`) trong `docker-compose.yml`, `RequestCorrelationFilter` (`X-Request-Id` + MDC logging `application-prod.properties`), và `/api/health` readiness (`latencyMs`, `uptimeSeconds`, `?strict=true`).

## 2. Kiểm chứng cuối cùng (`F7-3`)
- **Backend Gate**: `.\mvnw.cmd test` — **143/143 PASS (`BUILD SUCCESS`)**.
- **Frontend Gate**: `Vitest 21/21 PASS` + `next typegen && lint && tsc --noEmit && build` (**0 error, 39 routes**).
- **Live `:8081/:3001`**: `/api/health?strict=true` & `/actuator/health` echo `X-Request-Id`, đo `latencyMs`; đã tắt sạch server & reset DB (`SIMMEN_DB.sql`).

## 3. Việc kế tiếp
- Thực hiện **`F7-4 [P1]`** (Recently Viewed Strip, Stock Notify API/UI & Unified Print Invoice), sau đó Deep-Audit 7 trụ cột sinh Round 8 và làm tiếp đến mốc 8/8 chặng.
