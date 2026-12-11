# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại
1. **`F6-1 [P0]` (`eb4c44a`)**: SEO động (`metadataBase`, `generateMetadata`, JSON-LD, `robots.ts`, `sitemap.ts`) & bộ trang lỗi thương hiệu.
2. **`F6-2 [P1]` (`3d5ffb9`)**: Vitest (`vitest@3.2.7`, 6 files / 20 unit tests PASS), sweep Playwright 13 route & 45 internal link (0 dead link, 0 broken image, 0 overflow).
3. **`F6-3 [P1]`**: Next.js 16 `"use cache"` / `cacheLife` / `cacheTag` (`cached-catalog.ts`), `next/dynamic` (`CommandSearch`, `MiniCartDrawer`, `ShowroomMapPanel`, `AdminDashboardLoader`, `ProductQuickViewDialog`), `GET /api/health`, Security Headers + CSP.

## 2. Kiểm chứng cuối cùng
- **Frontend**: `npm test` (20/20 PASS) + `npx next typegen && npm run lint && npx tsc --noEmit && npm run build` (**0 error, 0 warning, 38 routes**).
- **E2E (`:8081/:3001`)**: `GET /api/health` = `200` (`backend: "UP"`), xác minh đủ 5 Security Headers, Playwright `/`, `/products`, `/showrooms` (MapLibre + lọc Hà Nội) & `/admin` (Recharts `recharts-wrapper=2`) trên Desktop `1440×900` Light & Mobile `390×844` Dark — **0 console/CSP/hydration error, 0 overflow**, đã tắt sạch `:8081/:3001`.

## 3. Việc kế tiếp
1. **`F6-4 [P1]`**: `frontend/Dockerfile` standalone (`DOCKER_BUILD=1`), root `docker-compose.yml`, `.env.example`, `docs/DEPLOY_FULLSTACK.md` & Deep-Audit 7 trụ cột Round 6.
