"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { Home, LayoutGrid, Search, ShoppingBag, User } from "lucide-react";
import { useStorefront } from "@/components/providers/storefront-provider";
import { useMounted } from "@/lib/use-mounted";
import { cn } from "@/lib/utils";

export function MobileBottomNav() {
  const pathname = usePathname();
  const mounted = useMounted();
  const { auth, cartCount, setSearchOpen } = useStorefront();
  const showCartCount = mounted && cartCount > 0;
  const isAuthenticated = mounted && Boolean(auth?.authenticated);

  const isActive = (href: string) =>
    href === "/" ? pathname === "/" : pathname.startsWith(href);

  return (
    <nav
      data-no-print="true"
      aria-label="Thanh điều hướng nhanh di động"
      className="fixed inset-x-0 bottom-0 z-40 grid h-16 grid-cols-5 border-t border-[var(--sm-border)] bg-[var(--sm-surface)]/95 backdrop-blur-md md:hidden"
    >
      <Link
        href="/"
        className={cn(
          "flex flex-col items-center justify-center gap-1 text-[11px] font-medium",
          isActive("/") ? "text-[var(--sm-gold)]" : "text-[var(--sm-muted)]"
        )}
      >
        <Home className="size-4" strokeWidth={1.7} />
        <span>Trang chủ</span>
      </Link>

      <Link
        href="/products"
        className={cn(
          "flex flex-col items-center justify-center gap-1 text-[11px] font-medium",
          isActive("/products")
            ? "text-[var(--sm-gold)]"
            : "text-[var(--sm-muted)]"
        )}
      >
        <LayoutGrid className="size-4" strokeWidth={1.7} />
        <span>Sản phẩm</span>
      </Link>

      <button
        type="button"
        onClick={() => setSearchOpen(true)}
        className="flex flex-col items-center justify-center gap-1 text-[11px] font-medium text-[var(--sm-muted)]"
      >
        <Search className="size-4" strokeWidth={1.7} />
        <span>Tìm kiếm</span>
      </button>

      <Link
        href="/cart"
        className={cn(
          "relative flex flex-col items-center justify-center gap-1 text-[11px] font-medium",
          isActive("/cart")
            ? "text-[var(--sm-gold)]"
            : "text-[var(--sm-muted)]"
        )}
      >
        <div className="relative">
          <ShoppingBag className="size-4" strokeWidth={1.7} />
          {showCartCount ? (
            <span className="sm-tabular absolute -top-1.5 -right-2.5 flex min-w-4 items-center justify-center rounded-full bg-[var(--sm-gold)] px-1 text-[9px] font-bold text-[#0b0d11]">
              {cartCount}
            </span>
          ) : null}
        </div>
        <span>Giỏ hàng</span>
      </Link>

      <Link
        href={isAuthenticated ? "/account" : "/login"}
        className={cn(
          "flex flex-col items-center justify-center gap-1 text-[11px] font-medium",
          isActive("/account") || isActive("/login")
            ? "text-[var(--sm-gold)]"
            : "text-[var(--sm-muted)]"
        )}
      >
        <User className="size-4" strokeWidth={1.7} />
        <span>{isAuthenticated ? "Hồ sơ" : "Tài khoản"}</span>
      </Link>
    </nav>
  );
}
