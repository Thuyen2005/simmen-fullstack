"use client";

import { useState, type ReactNode } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useTheme } from "next-themes";
import {
  ArrowUpRight,
  ChevronRight,
  FolderTree,
  LayoutDashboard,
  LogOut,
  Menu,
  MessageSquareText,
  Moon,
  Package,
  PanelLeftClose,
  PanelLeftOpen,
  ShieldAlert,
  ShieldCheck,
  ShoppingBag,
  Sun,
  TicketPercent,
  Users,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import {
  Sheet,
  SheetContent,
  SheetHeader,
  SheetTitle,
  SheetTrigger,
} from "@/components/ui/sheet";
import { useStorefront } from "@/components/providers/storefront-provider";
import { useMounted } from "@/lib/use-mounted";
import { cn } from "@/lib/utils";

const ADMIN_NAV = [
  { href: "/admin", label: "Tổng quan", icon: LayoutDashboard, exact: true },
  { href: "/admin/products", label: "Sản phẩm", icon: Package },
  { href: "/admin/categories", label: "Danh mục", icon: FolderTree },
  { href: "/admin/orders", label: "Đơn hàng", icon: ShoppingBag },
  { href: "/admin/users", label: "Khách hàng", icon: Users },
  { href: "/admin/vouchers", label: "Mã giảm giá", icon: TicketPercent },
  { href: "/admin/reviews", label: "Đánh giá", icon: MessageSquareText },
];

const ROUTE_TITLES: Record<string, string> = {
  "/admin": "Dashboard Tổng quan",
  "/admin/products": "Quản lý Sản phẩm & Biến thể",
  "/admin/categories": "Quản lý Danh mục",
  "/admin/orders": "Quản lý Đơn hàng",
  "/admin/users": "Quản lý Khách hàng",
  "/admin/vouchers": "Quản lý Mã giảm giá",
  "/admin/reviews": "Kiểm duyệt Đánh giá",
};

function isNavActive(pathname: string, href: string, exact?: boolean): boolean {
  if (exact) return pathname === href;
  return pathname === href || pathname.startsWith(`${href}/`);
}

export function AdminShell({ children }: { children: ReactNode }) {
  const pathname = usePathname() || "/admin";
  const mounted = useMounted();
  const { resolvedTheme, setTheme } = useTheme();
  const { auth, loadingSession, logout } = useStorefront();

  const [collapsed, setCollapsed] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);

  const isDark = mounted && resolvedTheme === "dark";
  const isAuthenticated = Boolean(auth?.authenticated && auth.user);
  const isAdmin = Boolean(isAuthenticated && auth?.user?.roleName === "ADMIN");

  if (mounted && !loadingSession && !isAuthenticated) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-background px-4 py-12">
        <div className="w-full max-w-md rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-8 text-center shadow-sm">
          <ShieldCheck
            className="mx-auto size-11 text-[var(--sm-gold)]"
            strokeWidth={1.5}
          />
          <p className="mt-4 text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
            SIMMEN Admin Studio
          </p>
          <h1 className="mt-1 font-heading text-2xl font-medium text-foreground">
            Đăng nhập tài khoản Quản trị
          </h1>
          <p className="mt-2 text-sm leading-relaxed text-[var(--sm-muted)]">
            Khu vực vận hành nội bộ dành cho quản trị viên SIMMEN. Vui lòng đăng
            nhập để tiếp tục.
          </p>
          <div className="mt-6 flex flex-wrap justify-center gap-3">
            <Link
              href={`/login?next=${encodeURIComponent(pathname)}`}
              className="inline-flex h-10 items-center justify-center rounded-full bg-[var(--sm-obsidian)] px-6 text-sm font-medium text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
            >
              Đăng nhập Quản trị
            </Link>
            <Link
              href="/"
              className="inline-flex h-10 items-center justify-center rounded-full border border-[var(--sm-border)] px-5 text-sm font-medium text-foreground hover:border-[var(--sm-gold)]"
            >
              Về Storefront
            </Link>
          </div>
        </div>
      </div>
    );
  }

  if (mounted && !loadingSession && !isAdmin) {
    return (
      <div
        data-testid="admin-forbidden"
        className="flex min-h-screen items-center justify-center bg-background px-4 py-12"
      >
        <div className="w-full max-w-md rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-8 text-center shadow-sm">
          <ShieldAlert
            className="mx-auto size-11 text-[var(--sm-crimson)]"
            strokeWidth={1.5}
          />
          <p className="mt-4 text-xs font-semibold tracking-[0.22em] text-[var(--sm-crimson)] uppercase">
            403 • Không đủ quyền truy cập
          </p>
          <h1 className="mt-1 font-heading text-2xl font-medium text-foreground">
            Khu vực dành riêng cho Quản trị viên
          </h1>
          <p className="mt-2 text-sm leading-relaxed text-[var(--sm-muted)]">
            Tài khoản <span className="font-medium text-foreground">@{auth?.user?.username}</span>{" "}
            không có quyền truy cập SIMMEN Admin Studio.
          </p>
          <div className="mt-6 flex flex-wrap justify-center gap-3">
            <Link
              href="/"
              className="inline-flex h-10 items-center justify-center rounded-full bg-[var(--sm-obsidian)] px-6 text-sm font-medium text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
            >
              Quay về trang chủ
            </Link>
            <Link
              href="/account"
              className="inline-flex h-10 items-center justify-center rounded-full border border-[var(--sm-border)] px-5 text-sm font-medium text-foreground hover:border-[var(--sm-gold)]"
            >
              Tài khoản của tôi
            </Link>
          </div>
        </div>
      </div>
    );
  }

  const currentTitle = ROUTE_TITLES[pathname] || "SIMMEN Admin Studio";

  return (
    <div className="flex min-h-screen bg-background text-foreground">
      {/* Desktop Sidebar */}
      <aside
        data-no-print="true"
        className={cn(
          "hidden shrink-0 flex-col border-r border-[var(--sm-border)] bg-[var(--sm-surface)] transition-[width] duration-200 lg:flex",
          collapsed ? "w-20" : "w-64"
        )}
      >
        <div className="flex h-16 items-center justify-between border-b border-[var(--sm-border)] px-4">
          <Link
            href="/admin"
            className={cn(
              "font-heading font-semibold tracking-[0.22em] text-foreground transition-colors hover:text-[var(--sm-gold)]",
              collapsed ? "mx-auto text-base" : "text-lg"
            )}
          >
            {collapsed ? "SM" : "SIMMEN"}
          </Link>
          {!collapsed ? (
            <button
              type="button"
              onClick={() => setCollapsed(true)}
              aria-label="Thu gọn thanh bên"
              className="inline-flex size-8 items-center justify-center rounded-lg text-[var(--sm-muted)] hover:bg-muted hover:text-foreground"
            >
              <PanelLeftClose className="size-4" strokeWidth={1.6} />
            </button>
          ) : null}
        </div>

        <nav aria-label="Điều hướng Admin" className="flex-1 space-y-1 p-3">
          {ADMIN_NAV.map((item) => {
            const Icon = item.icon;
            const active = isNavActive(pathname, item.href, item.exact);
            return (
              <Link
                key={item.href}
                href={item.href}
                title={collapsed ? item.label : undefined}
                className={cn(
                  "flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition-colors",
                  collapsed && "justify-center px-2",
                  active
                    ? "bg-[var(--sm-gold-soft)] text-[var(--sm-gold)]"
                    : "text-[var(--sm-muted)] hover:bg-muted hover:text-foreground"
                )}
              >
                <Icon className="size-4 shrink-0" strokeWidth={1.6} />
                {!collapsed ? <span>{item.label}</span> : null}
              </Link>
            );
          })}
        </nav>

        <div className="border-t border-[var(--sm-border)] p-3">
          {collapsed ? (
            <button
              type="button"
              onClick={() => setCollapsed(false)}
              aria-label="Mở rộng thanh bên"
              className="mx-auto flex size-9 items-center justify-center rounded-xl text-[var(--sm-muted)] hover:bg-muted hover:text-foreground"
            >
              <PanelLeftOpen className="size-4" strokeWidth={1.6} />
            </button>
          ) : (
            <div className="space-y-2">
              <Link
                href="/"
                className="flex items-center justify-between rounded-xl border border-[var(--sm-border)] px-3 py-2 text-xs font-medium text-foreground transition-colors hover:border-[var(--sm-gold)] hover:text-[var(--sm-gold)]"
              >
                <span>Xem Storefront</span>
                <ArrowUpRight className="size-3.5" />
              </Link>
              <button
                type="button"
                onClick={() => void logout()}
                className="flex w-full items-center gap-2 rounded-xl px-3 py-2 text-xs font-medium text-destructive transition-colors hover:bg-destructive/10"
              >
                <LogOut className="size-3.5" />
                <span>Đăng xuất</span>
              </button>
            </div>
          )}
        </div>
      </aside>

      {/* Main Content Area */}
      <div className="flex min-w-0 flex-1 flex-col">
        {/* Top Bar */}
        <header
          data-no-print="true"
          className="sticky top-0 z-30 flex h-16 items-center justify-between gap-3 border-b border-[var(--sm-border)] bg-[var(--sm-surface)]/90 px-4 backdrop-blur-md sm:px-6"
        >
          <div className="flex min-w-0 items-center gap-3">
            <Sheet open={mobileOpen} onOpenChange={setMobileOpen}>
              <SheetTrigger
                render={
                  <button
                    type="button"
                    aria-label="Mở menu quản trị"
                    className="inline-flex size-9 items-center justify-center rounded-full border border-[var(--sm-border)] text-foreground hover:border-[var(--sm-gold)] lg:hidden"
                  />
                }
              >
                <Menu className="size-4" strokeWidth={1.6} />
              </SheetTrigger>
              <SheetContent side="left" className="w-72 p-0">
                <SheetHeader className="border-b border-[var(--sm-border)] px-5 py-4">
                  <SheetTitle className="font-heading text-lg tracking-[0.2em]">
                    SIMMEN STUDIO
                  </SheetTitle>
                </SheetHeader>
                <nav aria-label="Menu Admin di động" className="space-y-1 p-4">
                  {ADMIN_NAV.map((item) => {
                    const Icon = item.icon;
                    const active = isNavActive(pathname, item.href, item.exact);
                    return (
                      <Link
                        key={item.href}
                        href={item.href}
                        onClick={() => setMobileOpen(false)}
                        className={cn(
                          "flex items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-medium transition-colors",
                          active
                            ? "bg-[var(--sm-gold-soft)] text-[var(--sm-gold)]"
                            : "text-foreground hover:bg-muted"
                        )}
                      >
                        <Icon className="size-4" strokeWidth={1.6} />
                        <span>{item.label}</span>
                      </Link>
                    );
                  })}
                  <div className="my-3 h-px bg-[var(--sm-border)]" />
                  <Link
                    href="/"
                    onClick={() => setMobileOpen(false)}
                    className="flex items-center justify-between rounded-xl px-3.5 py-2.5 text-sm text-[var(--sm-muted)] hover:bg-muted hover:text-foreground"
                  >
                    <span>Xem Storefront</span>
                    <ArrowUpRight className="size-4" />
                  </Link>
                  <button
                    type="button"
                    onClick={() => {
                      setMobileOpen(false);
                      void logout();
                    }}
                    className="flex w-full items-center gap-2.5 rounded-xl px-3.5 py-2.5 text-sm font-medium text-destructive hover:bg-destructive/10"
                  >
                    <LogOut className="size-4" />
                    <span>Đăng xuất</span>
                  </button>
                </nav>
              </SheetContent>
            </Sheet>

            {/* Breadcrumb */}
            <nav aria-label="Breadcrumb" className="flex min-w-0 items-center gap-1.5 text-xs">
              <Link
                href="/admin"
                className="hidden font-semibold tracking-wider text-[var(--sm-gold)] uppercase sm:inline"
              >
                Admin Studio
              </Link>
              <ChevronRight className="hidden size-3.5 text-[var(--sm-muted)] sm:inline" />
              <span className="truncate font-medium text-foreground sm:text-sm">
                {currentTitle}
              </span>
            </nav>
          </div>

          <div className="flex shrink-0 items-center gap-2">
            <Button
              type="button"
              variant="ghost"
              size="icon-sm"
              aria-label={
                isDark ? "Chuyển sang giao diện sáng" : "Chuyển sang giao diện tối"
              }
              onClick={() => setTheme(isDark ? "light" : "dark")}
              className="rounded-full"
            >
              {isDark ? (
                <Sun className="size-4" strokeWidth={1.6} />
              ) : (
                <Moon className="size-4" strokeWidth={1.6} />
              )}
            </Button>

            <Link
              href="/"
              className="hidden h-8 items-center gap-1 rounded-full border border-[var(--sm-border)] px-3 text-xs font-medium text-foreground transition-colors hover:border-[var(--sm-gold)] sm:inline-flex"
            >
              <span>Storefront</span>
              <ArrowUpRight className="size-3.5" />
            </Link>

            <div className="inline-flex h-8 items-center gap-2 rounded-full border border-[var(--sm-gold)]/40 bg-[var(--sm-gold-soft)] px-3 text-xs font-semibold text-[var(--sm-gold)]">
              <span className="max-w-28 truncate">
                {mounted && auth?.user?.fullName ? auth.user.fullName : "Admin"}
              </span>
            </div>
          </div>
        </header>

        <main id="main-content" tabIndex={-1} className="min-w-0 flex-1 p-4 outline-none sm:p-6 lg:p-8">
          {children}
        </main>
      </div>
    </div>
  );
}
