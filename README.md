# SIMMEN Fullstack — Quiet Luxury Menswear E-Commerce

Monorepo thương mại điện tử thời trang nam **SIMMEN** sử dụng kiến trúc tách biệt **Spring Boot 4.2 (Java 21)** + **Next.js 16.5 (App Router, Turbopack)** + **Microsoft SQL Server**.

## 1. Kiến trúc hệ thống

| Thành phần | Công nghệ chính | Thư mục |
|---|---|---|
| **Backend API** | Spring Boot `4.2.0`, Java `21`, Spring Security (Session + CSRF + Rate Limit), Spring Data JPA, Flyway (`V1`–`V15`), SQL Server JDBC | `backend/` |
| **Frontend Web** | Next.js `16.5.1` (`cacheComponents`, `"use cache"`, Turbopack), React `19.3.1`, TypeScript `5`, Tailwind CSS `4.3.3`, shadcn/ui, `motion`, `lenis`, `recharts`, `cmdk`, `mapcn` | `frontend/` |
| **Database** | Microsoft SQL Server `SIMMEN` + script khởi tạo dữ liệu mẫu `SIMMEN_DB.sql` | `backend/src/main/resources/db/migration/` |
| **Deploy & CI** | Docker Compose, multi-stage `frontend/Dockerfile`, Caddy TLS (`deploy/Caddyfile`), GitHub Actions | `.github/workflows/ci.yml`, `docs/DEPLOY_FULLSTACK.md` |

## 2. Yêu cầu môi trường (Local)

- **Java JDK 21** (Maven Wrapper `backend/mvnw.cmd` đã kèm sẵn)
- **Node.js 22+** & npm
- **Microsoft SQL Server** (`localhost:1433`, database `SIMMEN`)
- File cấu hình mật khẩu cục bộ `backend/.env.properties` (không commit vào Git; tham chiếu `.env.example`)

## 3. Khởi chạy phát triển (Dual-Lane Ports)

Để tách biệt môi trường xem của người dùng và làn kiểm thử tự động:

- **Làn Preview (`:8080` Backend + `:3000` Frontend)**:
  ```powershell
  powershell -ExecutionPolicy Bypass -File scripts/dev-preview.ps1 -Action start
  ```
- **Làn E2E (`:8081` Backend + `:3001` Frontend)**:
  ```powershell
  powershell -ExecutionPolicy Bypass -File scripts/e2e-servers.ps1 -Action start
  ```

## 4. Kiểm thử & Quality Gates

- **Backend (JUnit 5 + Spring MockMvc — 150 tests)**:
  ```powershell
  cd backend
  .\mvnw.cmd test
  ```
- **Frontend (Vitest + Next Typegen + ESLint + TypeScript + Production Build)**:
  ```powershell
  cd frontend
  npm test
  npx next typegen
  npm run lint
  npx tsc --noEmit
  npm run build
  ```
- **E2E Smoke Suite (chạy trên làn `:3001 -> :8081`)**:
  ```powershell
  $env:E2E_BASE_URL = "http://localhost:3001"
  cd frontend
  npm run test:e2e
  ```

## 5. Các nhóm route & tính năng chính

- **Storefront**: `/` (Editorial Lookbook), `/products` (Bộ lọc đa chiều & Quick View), `/products/[id]` (Biến thể màu/size, Smart Size Recommender, Stock Alert, Verified Reviews), `/cart`, `/vouchers`, `/wishlist`, `/showrooms` (`mapcn`), `/about`, `/policies`, `/faq`, `/track-order`.
- **Auth & Checkout**: `/login`, `/register`, `/forgot-password`, `/reset-password`, `/checkout` (3 bước, merge giỏ Guest → User), `/payment/[orderId]` (VietQR động + polling + In hóa đơn `@media print`), `/payment/vnpay-return`.
- **Account Hub**: `/account`, `/account/orders`, `/account/orders/[id]`, `/account/profile`, `/account/addresses`, `/account/loyalty`, `/account/notifications`.
- **Admin Studio (`ROLE_ADMIN`)**: `/admin` (Doanh thu Recharts, Low-stock Alerts, Pending Stock Alerts KPI, Export CSV), `/admin/products` (Biến thể + Gallery + Restock Notify), `/admin/categories`, `/admin/orders` (Packing Slip `@media print`), `/admin/users`, `/admin/vouchers`, `/admin/reviews`.

## 6. Triển khai Production (Docker Compose + Caddy TLS)

Xem hướng dẫn chi tiết tại [docs/DEPLOY_FULLSTACK.md](docs/DEPLOY_FULLSTACK.md).
