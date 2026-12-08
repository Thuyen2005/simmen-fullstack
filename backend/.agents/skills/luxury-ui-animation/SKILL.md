---
name: luxury-ui-animation
description: SIMMEN Luxury Menswear Design System v2.0 & Motion Architecture for Spring Boot + Thymeleaf + Bootstrap 5.3. Use on every Storefront, Admin, and CSS/JS change.
---

# SIMMEN Design System v2.0 & Motion Standards

## 1. Unified Palette & Contrast Tokens (`--sm-*`)
- **Obsidian Dark**: `#0f1115` (`--sm-obsidian`)
- **Charcoal Slate**: `#1c2029` (`--sm-charcoal`)
- **Champagne Gold**: `#b8924a` (`--sm-gold`), light `#d4b475`, soft surface `#f6efe2` (`--sm-gold-soft`)
- **Warm Ivory**: `#faf9f6` (`--sm-ivory`) / subtle border `#e7e3da` (`--sm-border`)
- **Price Ink**: `#111318` (`--sm-price`) — NEVER use Bootstrap `text-danger` for product prices.
- **Gold Text**: `.sm-gold-text` (`var(--sm-gold)`) — NEVER use Bootstrap `text-warning` (`#ffc107`) on light surfaces or badges.

## 2. Typography & Hierarchy
- **Editorial Headings**: `'Playfair Display', Georgia, serif` (`.simmen-heading`, hero `h1`, section `h2`, `.simmen-brand`).
- **Vietnamese UI Body**: `'Be Vietnam Pro', 'Segoe UI', Roboto, sans-serif` on all UI controls, labels, prices, and tables.
- **Card Grid Uniformity**: Always apply `.sm-line-clamp-2` (`min-height: 2.75rem`) on product card titles so grid rows align uniformly across breakpoints.

## 3. Interactive Storefront UX Standards
- **Zero Full-Page Reload on Routine Cart Actions**: Use `SimmenUI` + `/api/cart/**` with CSRF headers (`<meta name="_csrf">`) to update the slide-over Mini Cart Drawer (`#smCartDrawer`), Freeship progress bar (`500.000đ`), and badges live.
- **Zero Browser `window.confirm()`**: Use `data-confirm="..."` wired to `#smConfirmModal`.
- **Safe DOM Updates**: Always render dynamic search/review/cart text via `textContent` (never unescaped `innerHTML` with user-controlled strings).
- **Motion & Accessibility**:
  - GPU-composited transitions (`transform`, `opacity`) with `cubic-bezier(0.22, 1, 0.36, 1)`.
  - Guard `.reveal-up` behind `html.js-motion-ready` + `800ms` failsafe reveal timer.
  - Honor `@media (prefers-reduced-motion: reduce)` and `:focus-visible` gold outlines.
