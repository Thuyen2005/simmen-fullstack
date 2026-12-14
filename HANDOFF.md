# HANDOFF — SIMMEN Fullstack Monorepo

## Trạng thái hiện tại
- **Round 11–24**: Hoàn tất 100% (`F24-1`..`F24-2`, vòng đánh bóng cuối cùng).
- **Tổng kết Round 24 (`F24-1`, `F24-2`)**:
  - **UI & A11y (`F24-1`)**: Đồng bộ toàn bộ 5 chữ `→` và 13 `<ArrowRight />` điều hướng trên 15 file Frontend sang `<ChevronRight strokeWidth={1.6} />` (`>`), giữ nguyên phím `ArrowRight` ở `product-gallery.tsx`; bọc `mounted` cho `showCaptcha` ở `login-form.tsx`; xếp hàng nút `Ẩn đi`/`Xóa` xuống dưới card trên mobile `390px` ở `admin-reviews-view.tsx`.
  - **Email & Backend (`F24-2`)**: Sửa `orderUrl` trong `EmailService.java` (`/orders/{id}` → `/account/orders/{id}`) kèm assertion trong `PasswordResetAndEmailTest.java`.
  - **Kiểm chứng**:
    - Backend: `mvnw test` **153/153 PASS**; `SimmenDbConnectionTest` **2/2 PASS** sau khi reset `SIMMEN_DB.sql`.
    - Frontend: `Vitest` **31/31 PASS** (9 files), `next typegen`, `eslint`, `tsc --noEmit`, `next build` (`43/43` routes) **0 error**.
    - E2E & Browser (`http://localhost:3001` → `:8081`): Playwright `npm run test:e2e` **7/7 PASS**; Browser Desktop `1440×900` Light & Mobile `390×844` Dark (`/`, `/vouchers`, `/policies`, `/about`, `/login`, `/admin/reviews`) **0 lỗi console/hydration/HTTP >= 400/broken visible images/overflow/ký tự `→`**.
- **Làn E2E `:8081` & `:3001`**: Đã tắt sạch (`STOPPED`).

## Lệnh khởi chạy xem trực tiếp (Preview cho người dùng)
- Preview chạy script dự án: `powershell -ExecutionPolicy Bypass -File scripts\dev-preview.ps1` (hoặc bật thủ công Backend `:8080` và Frontend `:3000`).
