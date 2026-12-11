# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại
1. **`F6-1 [P0]` (`eb4c44a`)**: SEO động (`metadataBase`, `generateMetadata`, JSON-LD, `robots.ts`, `sitemap.ts`) & bộ trang lỗi thương hiệu.
2. **`F6-2 [P1]`**: Thiết lập Vitest (`vitest@3.2.7`, `npm test`, 6 files / 20 unit tests PASS) cho `format`, `size-recommender`, `catalog-query`, `safe-redirect`, `seo`, `api-client`; quét Playwright 13 route công khai & 45 internal link (0 dead link, 0 broken image, 0 missing alt, 0 unlabeled button, 0 overflow Light/Dark Desktop & Mobile).

## 2. Kiểm chứng cuối cùng
- **Backend**: `140/140 PASS` (`cd backend && .\mvnw.cmd test`).
- **Frontend**: `npm test; npx next typegen; npm run lint; npx tsc --noEmit; npm run build` — **20/20 unit tests PASS, 0 error/warning, 37 routes**.
- **E2E**: Sweep trên `:8081/:3001` hoàn tất sạch và đã tắt server (`-Action stop`).

## 3. Việc kế tiếp
1. **`F6-3 [P1]`**: Tối ưu hiệu năng (`use cache`, `cacheLife`, `revalidateTag`, dynamic import, image priority), `GET /api/health` & Security Headers.
2. **`F6-4 [P1]`**: `frontend/Dockerfile` standalone, root `docker-compose.yml`, `.env.example`, `docs/DEPLOY_FULLSTACK.md` & Deep-Audit Round 6.
