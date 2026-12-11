# HANDOFF — SIMMEN Fullstack (`simmen-fullstack`)

## 1. Trạng thái hiện tại — Ca Sáng Hoàn Tất 3/3 Chặng
1. **`F5-3 [P0]` (`63a1e3e`)**: Admin Sản phẩm, Biến thể, Thư viện ảnh & Danh mục (`/admin/products`, `/admin/categories`).
2. **`F5-4 [P1]` (`249e4db`)**: Admin Đơn hàng (`/admin/orders` + CSV + In phiếu giao hàng), Khách hàng (`/admin/users`), Mã giảm giá (`/admin/vouchers`) & Kiểm duyệt đánh giá (`/admin/reviews`).
3. **`F6-1 [P0]`**: SEO động (`metadataBase`, `generateMetadata` trên `/products/[id]`, OG/Twitter/canonical), JSON-LD (`Organization`, `WebSite`, `Product`, `BreadcrumbList`), `robots.ts`, `sitemap.ts` động & bộ trang lỗi thương hiệu (`not-found.tsx`, `forbidden.tsx`, `error.tsx`, `global-error.tsx`).

## 2. Kiểm chứng cuối cùng
- **Backend**: `140/140 PASS` (không đổi backend trong Ca Sáng).
- **Frontend**: `npx next typegen && npm run lint && npx tsc --noEmit && npm run build` **0 error, 0 warning** (37 routes).
- **E2E**: Kiểm chứng `/robots.txt`, `/sitemap.xml`, JSON-LD + meta trên `/`, `/products`, `/products/1`, và trang 404 thương hiệu trên `:8081/:3001` Desktop `1440×900` Light/Dark & Mobile `390×844` (**0 overflow, 0 broken image**), đã tắt sạch `:8081/:3001`.

## 3. Việc kế tiếp (3 chặng còn lại của Round 6)
1. **`F6-2 [P1]`**: Frontend Test Suite, Dead-Link Sweep & Accessibility Audit.
2. **`F6-3 [P1]`**: Tối ưu hiệu năng, Caching & Security Headers.
3. **`F6-4 [P1]`**: Docker Compose Fullstack & Tài liệu triển khai.
