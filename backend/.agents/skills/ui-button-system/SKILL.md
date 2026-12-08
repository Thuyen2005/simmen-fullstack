---
name: ui-button-system
description: Hệ thống chuẩn thiết kế nút bấm (Button), nút trở về (Back/Breadcrumb) và icon vector SVG cho dự án web SIMMEN. Bắt buộc kích hoạt mỗi khi tạo mới, sửa đổi hoặc rà soát giao diện HTML/CSS có chứa button, thẻ a dạng nút, điều hướng quay lại hoặc nút hành động trong trang khách và trang Admin.
---

# Quy chuẩn Button & Icon cho SIMMEN

## Luật cấm tuyệt đối (Hard Bans)
1. CẤM dùng ký tự mũi tên thô (`->`, `<-`, `-->`, `<--`, `>>`, `<<`, `→`, `←`, `‹`, `›`, `&rarr;`, `&larr;`, `&raquo;`, `&laquo;`) hoặc emoji bên trong bất kỳ nút bấm, nút phân trang hay link điều hướng nào.
2. CẤM tạo nút "Quay lại / Trở về" bằng khối hộp màu đặc nặng nề hoặc viền dày gây tranh chấp thị giác với nút hành động chính.
3. CẤM viết inline style cho nút bấm; mọi nút phải dùng đúng hệ thống class định nghĩa trong `src/main/resources/static/assets/css/simmen.css`.
4. CẤM đặt 2 nút Primary cạnh nhau trong cùng một khu vực hành động (trừ thanh cố định di động đặc biệt).
5. CẤM dùng `[data-theme="light"]` làm selector ghi đè trong `simmen.css` — dự án này dùng `:root` làm Light Mode mặc định và `:root[data-theme="dark"]` làm Dark Mode, đồng bộ với token `--sm-flame`, `--sm-surface`, `--sm-border`, `--sm-text`.

## Quy chuẩn Icon (Lucide SVG Style)
- Mọi icon trong nút bắt buộc là thẻ `<svg>` inline chuẩn Lucide (`viewBox="0 0 24 24"`, `width="16"` hoặc `"18"`, `height="16"` hoặc `"18"`, `fill="none"`, `stroke="currentColor"`, `stroke-width="1.75"`, `stroke-linecap="round"`, `stroke-linejoin="round"`, `aria-hidden="true"`).
- Không kéo dãn icon: luôn đặt `flex-shrink: 0` trên thẻ `svg`.
- Không vi phạm CSP (không dùng `onclick`/inline JS).

## Hình học & Micro-interaction chuẩn
- Căn giữa quang học: `display: inline-flex; align-items: center; justify-content: center; gap: 8px; line-height: 1; white-space: nowrap;`.
- Chiều cao cố định: `34px`–`36px` (`.btn-sm`), `40px` (chuẩn), `44px`–`46px` (`.btn-lg`). Bo góc đồng nhất `8px` / `10px` / `12px`, `font-weight: 500` hoặc `600`.
- Cảm giác bấm: đổi sắc độ nhẹ khi `:hover`, lún nhẹ `transform: scale(0.98)` khi `:active:not(:disabled)`, vòng sáng bàn phím `:focus-visible` bằng `--sm-flame` focus ring, và giảm opacity + `cursor: not-allowed` khi `:disabled` / `[aria-disabled="true"]`.

## Phân cấp 6 loại nút bắt buộc
1. **Primary (`.btn .btn-primary` / `.btn-primary-simmen`):** Hành động đích duy nhất trong vùng (Mua ngay, Đặt hàng, Lưu thay đổi). Nền cam nhấn SIMMEN (`var(--sm-flame)` / `#ff5a1f`), chữ trắng độ tương phản cao, hiệu ứng hover mượt.
2. **Secondary (`.btn .btn-secondary`):** Hành động phụ (Thêm vào giỏ, Lọc sản phẩm, Xuất báo cáo). Nền bề mặt trung tính, viền mảnh `1px` sắc nét.
3. **Ghost (`.btn .btn-ghost`):** Hành động nhẹ (Hủy, Xem thêm, Đóng). Nền trong suốt, chỉ hiện nền mờ tinh tế khi rê chuột.
4. **Danger (`.btn .btn-danger`):** Hành động cảnh báo (Xóa, Hủy đơn). Nền đỏ dịu ở trạng thái thường, chuyển đỏ đậm chữ trắng khi hover.
5. **Back / Điều hướng quay lại (`.btn-back`):** Kiểu Ghost gọn nhẹ (`height: 36px`) kèm icon `chevron-left` SVG (`<path d="m15 18-6-6 6-6"/>`) bên trái chữ; khi rê chuột icon trượt nhẹ sang trái `transform: translateX(-2px)`. Trên trang chi tiết sản phẩm ưu tiên Breadcrumb gọn thay vì nút Back to.
6. **Icon-only (`.btn .btn-icon`):** Nút vuông `36px x 36px` hoặc `38px x 38px` / `40px x 40px` (xóa dòng bảng Admin, stepper số lượng, đóng modal, đổi Dark/Light mode), bắt buộc có `aria-label`.

## Mẫu HTML nút "Trở về" chuẩn
```html
<a href="/products" class="btn-back">
  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75"
       stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
    <path d="m15 18-6-6 6-6"/>
  </svg>
  <span>Quay lại sản phẩm</span>
</a>
```

## Checklist tự kiểm tra trước khi kết thúc
- [ ] Đã grep toàn bộ `src/main/resources/templates/**/*.html`, xác nhận còn 0 ký tự mũi tên thô (`->`, `<-`, `→`, `←`, `>>`, `<<`, `&rarr;`, `&larr;`, `&raquo;`, `&laquo;`) trong nút bấm, phân trang và nút quay lại.
- [ ] Mọi nút có chiều cao đồng nhất, chữ không rớt 2 dòng (`white-space: nowrap`), khoảng cách icon-chữ `8px`, `svg { flex-shrink: 0 }`.
- [ ] Đã kiểm tra trực quan trên trình duyệt thực tế ở cả **Light Mode (`:root`)** và **Dark Mode (`:root[data-theme="dark"]`)** (Trang chủ, Chi tiết sản phẩm, Giỏ hàng, Thanh toán, Admin), không có nút nào bị chìm màu chữ hoặc đè style Bootstrap cũ.
