"use client";

import { useEffect, useRef, useState } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useTheme } from "next-themes";
import { motion, useReducedMotion } from "motion/react";
import {
  Bell,
  ChevronDown,
  Heart,
  LayoutDashboard,
  LogOut,
  Menu,
  Moon,
  Package,
  Search,
  ShoppingBag,
  Sparkles,
  Sun,
  TicketPercent,
  User,
} from "lucide-react";
import { NotificationBell } from "@/components/layout/notification-bell";
import {
  Sheet,
  SheetContent,
  SheetHeader,
  SheetTitle,
  SheetTrigger,
} from "@/components/ui/sheet";
import { useStorefront } from "@/components/providers/storefront-provider";
import { SM_SPRING } from "@/components/motion/motion-config";
import { useMounted } from "@/lib/use-mounted";
import { cn } from "@/lib/utils";

const NAV_LINKS = [
  { href: "/", label: "Trang chủ" },
  { href: "/products", label: "Sản phẩm" },
  { href: "/vouchers", label: "Ưu đãi" },
  { href: "/showrooms", label: "Showroom" },
  { href: "/about", label: "Về SIMMEN" },
];

export function Navbar() {
  const pathname = usePathname();
  const mounted = useMounted();
  const { resolvedTheme, setTheme } = useTheme();
  const rawPrefersReduced = useReducedMotion();
  const prefersReduced = mounted ? Boolean(rawPrefersReduced) : false;
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [accountMenuOpen, setAccountMenuOpen] = useState(false);
  const accountMenuRef = useRef<HTMLDivElement>(null);

  const {
    auth,
    cartCount,
    wishlistIds,
    unreadCount,
    logout,
    setSearchOpen,
    setCartDrawerOpen,
  } = useStorefront();

  useEffect(() => {
    if (!accountMenuOpen) return;
    function handleOutsideClick(event: MouseEvent) {
      if (
        accountMenuRef.current &&
        !accountMenuRef.current.contains(event.target as Node)
      ) {
        setAccountMenuOpen(false);
      }
    }
    function handleEscape(event: KeyboardEvent) {
      if (event.key === "Escape") {
        setAccountMenuOpen(false);
      }
    }
    document.addEventListener("mousedown", handleOutsideClick);
    document.addEventListener("keydown", handleEscape);
    return () => {
      document.removeEventListener("mousedown", handleOutsideClick);
      document.removeEventListener("keydown", handleEscape);
    };
  }, [accountMenuOpen]);

  const isActiveLink = (href: string) => {
    if (href === "/") return pathname === "/";
    return pathname === href || pathname.startsWith(`${href}/`);
  };

  const isDark = mounted && resolvedTheme === "dark";
  const showWishlistCount = mounted && wishlistIds.length > 0;
  const showCartCount = mounted && cartCount > 0;
  const isAuthenticated = mounted && Boolean(auth?.authenticated && auth.user);

  return (
    <header
      data-no-print="true"
      className="sticky top-0 z-40 border-b border-[var(--sm-border)] bg-[var(--sm-surface)]/85 backdrop-blur-md transition-colors"
    >
      <div className="mx-auto flex h-16 max-w-7xl items-center justify-between gap-3 px-4 sm:px-6 lg:h-[4.25rem]">
        {/* Left: Mobile Menu + Brand */}
        <div className="flex items-center gap-2.5">
          <Sheet open={mobileMenuOpen} onOpenChange={setMobileMenuOpen}>
            <SheetTrigger
              render={
                <button
                  type="button"
                  aria-label="Mở menu điều hướng"
                  className="inline-flex size-9 items-center justify-center rounded-full text-foreground transition-colors hover:bg-[var(--sm-gold-soft)] md:hidden"
                />
              }
            >
              <Menu className="size-5" strokeWidth={1.6} />
            </SheetTrigger>
            <SheetContent side="left" className="w-72 overflow-y-auto p-0">
              <SheetHeader className="border-b border-[var(--sm-border)] px-6 py-5">
                <SheetTitle className="font-heading text-xl tracking-[0.22em]">
                  SIMMEN
                </SheetTitle>
              </SheetHeader>
              <nav className="flex flex-col gap-1 p-4" aria-label="Menu di động">
                {NAV_LINKS.map((item) => {
                  const active = isActiveLink(item.href);
                  return (
                    <Link
                      key={item.href}
                      href={item.href}
                      onClick={() => setMobileMenuOpen(false)}
                      className={cn(
                        "flex items-center justify-between rounded-xl px-4 py-3 text-sm font-medium transition-colors",
                        active
                          ? "bg-[var(--sm-gold-soft)] text-[var(--sm-gold)]"
                          : "text-foreground hover:bg-muted"
                      )}
                    >
                      <span>{item.label}</span>
                    </Link>
                  );
                })}
                <div className="my-2 h-px bg-[var(--sm-border)]" />
                <Link
                  href="/track-order"
                  onClick={() => setMobileMenuOpen(false)}
                  className="rounded-xl px-4 py-2.5 text-sm text-[var(--sm-muted)] hover:bg-muted hover:text-foreground"
                >
                  Tra cứu đơn hàng
                </Link>
                <Link
                  href="/policies"
                  onClick={() => setMobileMenuOpen(false)}
                  className="rounded-xl px-4 py-2.5 text-sm text-[var(--sm-muted)] hover:bg-muted hover:text-foreground"
                >
                  Chính sách & Đổi trả
                </Link>
                <Link
                  href="/faq"
                  onClick={() => setMobileMenuOpen(false)}
                  className="rounded-xl px-4 py-2.5 text-sm text-[var(--sm-muted)] hover:bg-muted hover:text-foreground"
                >
                  Câu hỏi thường gặp
                </Link>
              </nav>
            </SheetContent>
          </Sheet>

          <Link
            href="/"
            className="font-heading text-xl font-semibold tracking-[0.26em] text-foreground transition-colors hover:text-[var(--sm-gold)] sm:text-2xl"
          >
            SIMMEN
          </Link>
        </div>

        {/* Center: Desktop Nav */}
        <nav
          className="hidden items-center gap-7 md:flex"
          aria-label="Điều hướng chính"
        >
          {NAV_LINKS.map((item) => {
            const active = isActiveLink(item.href);
            return (
              <Link
                key={item.href}
                href={item.href}
                className={cn(
                  "relative py-1.5 text-sm font-medium tracking-wide transition-colors",
                  active
                    ? "text-foreground"
                    : "text-[var(--sm-muted)] hover:text-foreground"
                )}
              >
                {item.label}
                {active ? (
                  prefersReduced ? (
                    <span className="absolute inset-x-0 -bottom-0.5 h-[2px] rounded-full bg-[var(--sm-gold)]" />
                  ) : (
                    <motion.span
                      layoutId="sm-nav-indicator"
                      transition={SM_SPRING}
                      className="absolute inset-x-0 -bottom-0.5 h-[2px] rounded-full bg-[var(--sm-gold)]"
                    />
                  )
                ) : null}
              </Link>
            );
          })}
        </nav>

        {/* Right: Actions */}
        <div className="flex items-center gap-1.5 sm:gap-2">
          <button
            type="button"
            onClick={() => setSearchOpen(true)}
            aria-label="Tìm kiếm nhanh sản phẩm"
            className="inline-flex h-9 items-center gap-2 rounded-full border border-[var(--sm-border)] bg-background/70 px-3 text-xs text-[var(--sm-muted)] transition-colors hover:border-[var(--sm-gold)] hover:text-foreground"
          >
            <Search className="size-4" strokeWidth={1.6} />
            <span className="hidden lg:inline">Tìm sản phẩm...</span>
            <kbd className="hidden rounded border border-[var(--sm-border)] bg-muted px-1.5 py-0.5 text-[10px] font-medium text-[var(--sm-muted)] lg:inline">
              ⌘K
            </kbd>
          </button>

          <button
            type="button"
            onClick={() => setTheme(isDark ? "light" : "dark")}
            aria-label={
              isDark ? "Chuyển sang giao diện sáng" : "Chuyển sang giao diện tối"
            }
            className="inline-flex size-9 items-center justify-center rounded-full text-foreground transition-colors hover:bg-[var(--sm-gold-soft)] hover:text-[var(--sm-gold)]"
          >
            {isDark ? (
              <Sun className="size-[18px]" strokeWidth={1.6} />
            ) : (
              <Moon className="size-[18px]" strokeWidth={1.6} />
            )}
          </button>

          {isAuthenticated ? <NotificationBell /> : null}

          <Link
            href="/wishlist"
            aria-label="Danh sách yêu thích"
            className="relative hidden size-9 items-center justify-center rounded-full text-foreground transition-colors hover:bg-[var(--sm-gold-soft)] hover:text-[var(--sm-gold)] sm:inline-flex"
          >
            <Heart className="size-[18px]" strokeWidth={1.6} />
            {showWishlistCount ? (
              <span className="sm-tabular absolute -top-0.5 -right-0.5 flex min-w-4 items-center justify-center rounded-full bg-[var(--sm-gold)] px-1 text-[10px] font-semibold text-[#0b0d11]">
                {wishlistIds.length}
              </span>
            ) : null}
          </Link>

          <button
            type="button"
            onClick={() => setCartDrawerOpen(true)}
            aria-label="Mở giỏ hàng"
            data-testid="navbar-cart-trigger"
            className="relative inline-flex size-9 items-center justify-center rounded-full text-foreground transition-colors hover:bg-[var(--sm-gold-soft)] hover:text-[var(--sm-gold)]"
          >
            <ShoppingBag className="size-[18px]" strokeWidth={1.6} />
            {showCartCount ? (
              <span
                data-testid="navbar-cart-count"
                className="sm-tabular absolute -top-0.5 -right-0.5 flex min-w-4 items-center justify-center rounded-full bg-[var(--sm-obsidian)] px-1 text-[10px] font-semibold text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
              >
                {cartCount}
              </span>
            ) : null}
          </button>

          {isAuthenticated && auth?.user ? (
            <div ref={accountMenuRef} className="relative hidden sm:block">
              <button
                type="button"
                data-testid="navbar-account-menu"
                aria-expanded={accountMenuOpen}
                aria-haspopup="menu"
                onClick={() => setAccountMenuOpen((prev) => !prev)}
                className="inline-flex h-9 items-center gap-2 rounded-full border border-[var(--sm-border)] bg-background/70 px-3 text-xs font-medium text-foreground transition-colors hover:border-[var(--sm-gold)] hover:text-[var(--sm-gold)]"
              >
                <User className="size-4" strokeWidth={1.6} />
                <span className="max-w-28 truncate">{auth.user.fullName}</span>
                <ChevronDown
                  className={cn(
                    "size-3.5 text-[var(--sm-muted)] transition-transform",
                    accountMenuOpen && "rotate-180"
                  )}
                />
              </button>

              {accountMenuOpen ? (
                <div
                  role="menu"
                  className="absolute right-0 mt-2 w-64 rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-2 shadow-xl"
                >
                  <div className="border-b border-[var(--sm-border)] px-3 py-2.5">
                    <p className="truncate text-sm font-medium text-foreground">
                      {auth.user.fullName}
                    </p>
                    <div className="mt-1 flex items-center justify-between text-xs text-[var(--sm-muted)]">
                      <span>@{auth.user.username}</span>
                      <span className="inline-flex items-center gap-1 rounded-full bg-[var(--sm-gold-soft)] px-2 py-0.5 text-[11px] font-semibold text-[var(--sm-gold)]">
                        <Sparkles className="size-3" />
                        {auth.user.loyaltyTier}
                      </span>
                    </div>
                  </div>
                  <div className="py-1.5">
                    <Link
                      href="/account"
                      role="menuitem"
                      onClick={() => setAccountMenuOpen(false)}
                      className="flex items-center gap-2 rounded-xl px-3 py-2 text-xs font-medium text-foreground transition-colors hover:bg-muted"
                    >
                      <User className="size-3.5 text-[var(--sm-gold)]" />
                      Trung tâm tài khoản
                    </Link>
                    <Link
                      href="/account/orders"
                      role="menuitem"
                      onClick={() => setAccountMenuOpen(false)}
                      className="flex items-center gap-2 rounded-xl px-3 py-2 text-xs font-medium text-foreground transition-colors hover:bg-muted"
                    >
                      <Package className="size-3.5 text-[var(--sm-gold)]" />
                      Đơn hàng của tôi
                    </Link>
                    <Link
                      href="/account/notifications"
                      role="menuitem"
                      onClick={() => setAccountMenuOpen(false)}
                      className="flex items-center justify-between rounded-xl px-3 py-2 text-xs font-medium text-foreground transition-colors hover:bg-muted"
                    >
                      <span className="flex items-center gap-2">
                        <Bell className="size-3.5 text-[var(--sm-gold)]" />
                        Thông báo &amp; Đánh giá
                      </span>
                      {unreadCount > 0 ? (
                        <span className="sm-tabular rounded-full bg-[var(--sm-gold)] px-1.5 py-0.5 text-[10px] font-bold text-[#0b0d11]">
                          {unreadCount}
                        </span>
                      ) : null}
                    </Link>
                    {auth.user.roleName === "ADMIN" ? (
                      <Link
                        href="/admin"
                        role="menuitem"
                        onClick={() => setAccountMenuOpen(false)}
                        className="flex items-center gap-2 rounded-xl px-3 py-2 text-xs font-medium text-[var(--sm-gold)] transition-colors hover:bg-[var(--sm-gold-soft)]"
                      >
                        <LayoutDashboard className="size-3.5" />
                        Admin Studio
                      </Link>
                    ) : null}
                    <Link
                      href="/wishlist"
                      role="menuitem"
                      onClick={() => setAccountMenuOpen(false)}
                      className="flex items-center justify-between rounded-xl px-3 py-2 text-xs font-medium text-foreground transition-colors hover:bg-muted"
                    >
                      <span className="flex items-center gap-2">
                        <Heart className="size-3.5 text-[var(--sm-gold)]" />
                        Sản phẩm yêu thích
                      </span>
                      <span className="sm-tabular text-[var(--sm-muted)]">
                        {wishlistIds.length}
                      </span>
                    </Link>
                    <Link
                      href="/vouchers"
                      role="menuitem"
                      onClick={() => setAccountMenuOpen(false)}
                      className="flex items-center gap-2 rounded-xl px-3 py-2 text-xs font-medium text-foreground transition-colors hover:bg-muted"
                    >
                      <TicketPercent className="size-3.5 text-[var(--sm-gold)]" />
                      Kho ưu đãi SIMMEN
                    </Link>
                    <Link
                      href="/cart"
                      role="menuitem"
                      onClick={() => setAccountMenuOpen(false)}
                      className="flex items-center justify-between rounded-xl px-3 py-2 text-xs font-medium text-foreground transition-colors hover:bg-muted"
                    >
                      <span className="flex items-center gap-2">
                        <ShoppingBag className="size-3.5 text-[var(--sm-gold)]" />
                        Giỏ hàng của bạn
                      </span>
                      <span className="sm-tabular text-[var(--sm-muted)]">
                        {cartCount}
                      </span>
                    </Link>
                  </div>
                  <div className="border-t border-[var(--sm-border)] pt-1.5">
                    <button
                      type="button"
                      role="menuitem"
                      data-testid="navbar-logout"
                      onClick={async () => {
                        setAccountMenuOpen(false);
                        await logout();
                      }}
                      className="flex w-full items-center gap-2 rounded-xl px-3 py-2 text-xs font-medium text-destructive transition-colors hover:bg-destructive/10"
                    >
                      <LogOut className="size-3.5" />
                      Đăng xuất
                    </button>
                  </div>
                </div>
              ) : null}
            </div>
          ) : (
            <Link
              href="/login"
              aria-label="Đăng nhập"
              className="hidden h-9 items-center gap-2 rounded-full border border-[var(--sm-border)] px-3 text-xs font-medium text-foreground transition-colors hover:border-[var(--sm-gold)] hover:text-[var(--sm-gold)] sm:inline-flex"
            >
              <User className="size-4" strokeWidth={1.6} />
              <span>Đăng nhập</span>
            </Link>
          )}
        </div>
      </div>
    </header>
  );
}
