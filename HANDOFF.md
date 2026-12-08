# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại
- **Đã xong chặng 1 (`F1-1 [P0]`)**: Gộp sạch `frontend/` vào monorepo root (xóa nested `.git`), cấu hình `next.config.ts` (`rewrites` proxy `/api/**`, `/images_simmen/**`, `/uploads/**`, `/captcha/**` sang `BACKEND_INTERNAL_URL` + `images.localPatterns`/`remotePatterns`), tạo `frontend/.env.example`, `scripts/dev-preview.ps1` (`:8080/:3000`) & `scripts/e2e-servers.ps1` (`:8081/:3001`).
- **Kiểm chứng `F1-1`**: Backend `.\mvnw.cmd test` **119/119 PASS**; Frontend `lint + tsc + build` **0 error**; Browser E2E `:8081/:3001` Desktop `1440×900` & Mobile `390×844` Light/Dark **0 console/hydration error**, proxy API & ảnh 200 OK.
- **Tài liệu chuẩn**: `AGENTS.md`, `DESIGN.md`, `ROADMAP.md`, `docs/NEEDS_HUMAN.md` (`CLEAR`), `docs/PROMPTS_DAY_NIGHT.md`.

## 2. Lưu ý kỹ thuật quan trọng
- Flyway migrations đã dùng `V1` → `V11` → mọi migration mới bắt buộc đánh số từ `V12__...`.
- Giữ nguyên `vn.simmen.controller.api.ApiExceptionHandler` cho `/api/**` cũ; REST API v1 mới đặt tại `vn.simmen.api.v1`.
- Tách làn cổng: Preview người dùng `:8080/:3000`; AI E2E chỉ dùng `:8081/:3001` và tắt sạch.

## 3. Chặng tiếp theo (Round 1)
1. **`F1-2 [P0]`**: Backend REST API v1 Core, CORS, CSRF & Auth JSON (`/api/v1/auth/**`, chuẩn `ApiResponse` / `PageResponse` / `ProblemDetail`).
2. **`F1-3 [P0]`**: Backend Catalog & Product REST API v1 (`/api/v1/home`, `/api/v1/categories`, `/api/v1/products/**`) + integration tests.
3. **`F1-4 [P0]`**: SIMMEN Luxury Design System v3, Motion Primitives & Global Shell (`Next.js 16`).
