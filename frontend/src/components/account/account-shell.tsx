"use client";

import { Suspense, type ReactNode } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import {
  Bell,
  LogOut,
  MapPin,
  Package,
  ShieldCheck,
  Sparkles,
  User,
} from "lucide-react";
import { useStorefront } from "@/components/providers/storefront-provider";
import { useMounted } from "@/lib/use-mounted";
import { cn } from "@/lib/utils";

const ACCOUNT_NAV = [
  { href: "/account", label: "Tổng quan", icon: User, exact: true },
  { href: "/account/orders", label: "Đơn hàng của tôi", icon: Package },
  { href: "/account/profile", label: "Hồ sơ & Mật khẩu", icon: ShieldCheck },
  { href: "/account/addresses", label: "Sổ địa chỉ", icon: MapPin },
  { href: "/account/loyalty", label: "SIMMEN Points", icon: Sparkles },
  { href: "/account/notifications", label: "Thông báo", icon: Bell },
];

function isNavActive(pathname: string, href: string, exact?: boolean): boolean {
  if (exact) return pathname === href;
  return pathname === href || pathname.startsWith(`${href}/`);
}

function AccountNavSidebar() {
  const pathname = usePathname();
  const mounted = useMounted();
  const { auth, loadingSession, unreadCount, logout } = useStorefront();
  const user = mounted && auth?.authenticated ? auth.user : null;

  if (!mounted || loadingSession || !user) {
    return (
      <div className="space-y-4 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-5 shadow-sm">
        <div className="h-12 animate-pulse rounded-2xl bg-muted" />
        <div className="space-y-2">
          {[1, 2, 3, 4, 5, 6].map((idx) => (
            <div key={idx} className="h-9 animate-pulse rounded-xl bg-muted" />
          ))}
        </div>
      </div>
    );
  }

  return (
    <div className="sticky top-24 space-y-5 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-5 shadow-sm">
      <div className="border-b border-[var(--sm-border)] pb-4">
        <p className="truncate font-heading text-lg font-medium text-foreground">
          {user.fullName}
        </p>
        <div className="mt-1.5 flex items-center justify-between text-xs text-[var(--sm-muted)]">
          <span>@{user.username}</span>
          <span className="inline-flex items-center gap-1 rounded-full bg-[var(--sm-gold-soft)] px-2.5 py-0.5 text-[11px] font-semibold text-[var(--sm-gold)]">
            <Sparkles className="size-3" />
            {user.loyaltyTier}
          </span>
        </div>
      </div>

      <nav aria-label="Menu tài khoản" className="space-y-1">
        {ACCOUNT_NAV.map((item) => {
          const Icon = item.icon;
          const active = isNavActive(pathname, item.href, item.exact);
          return (
            <Link
              key={item.href}
              href={item.href}
              className={cn(
                "flex items-center justify-between rounded-xl px-3.5 py-2.5 text-sm font-medium transition-colors",
                active
                  ? "bg-[var(--sm-gold-soft)] text-[var(--sm-gold)]"
                  : "text-foreground hover:bg-muted"
              )}
            >
              <span className="flex items-center gap-2.5">
                <Icon className="size-4" strokeWidth={1.7} />
                {item.label}
              </span>
              {item.href === "/account/notifications" && unreadCount > 0 ? (
                <span className="sm-tabular rounded-full bg-[var(--sm-gold)] px-1.5 py-0.5 text-[10px] font-bold text-[#0b0d11]">
                  {unreadCount}
                </span>
              ) : null}
            </Link>
          );
        })}
      </nav>

      <div className="border-t border-[var(--sm-border)] pt-3">
        <button
          type="button"
          onClick={() => void logout()}
          className="flex w-full items-center gap-2.5 rounded-xl px-3.5 py-2.5 text-sm font-medium text-destructive transition-colors hover:bg-destructive/10"
        >
          <LogOut className="size-4" strokeWidth={1.7} />
          Đăng xuất
        </button>
      </div>
    </div>
  );
}

function AccountMobileTabs() {
  const pathname = usePathname();
  const mounted = useMounted();
  const { auth, unreadCount } = useStorefront();

  if (!mounted || !auth?.authenticated) {
    return null;
  }

  return (
    <nav
      data-no-print="true"
      aria-label="Điều hướng tài khoản di động"
      className="flex gap-2 overflow-x-auto pb-2 lg:hidden"
    >
      {ACCOUNT_NAV.map((item) => {
        const Icon = item.icon;
        const active = isNavActive(pathname, item.href, item.exact);
        return (
          <Link
            key={item.href}
            href={item.href}
            className={cn(
              "inline-flex shrink-0 items-center gap-1.5 rounded-full border px-3.5 py-2 text-xs font-medium transition-colors",
              active
                ? "border-[var(--sm-gold)] bg-[var(--sm-gold-soft)] text-[var(--sm-gold)]"
                : "border-[var(--sm-border)] bg-[var(--sm-surface)] text-foreground"
            )}
          >
            <Icon className="size-3.5" />
            <span>{item.label}</span>
            {item.href === "/account/notifications" && unreadCount > 0 ? (
              <span className="sm-tabular rounded-full bg-[var(--sm-gold)] px-1.5 text-[10px] font-bold text-[#0b0d11]">
                {unreadCount}
              </span>
            ) : null}
          </Link>
        );
      })}
    </nav>
  );
}

export function AccountShell({ children }: { children: ReactNode }) {
  const mounted = useMounted();
  const { auth, loadingSession } = useStorefront();
  const isAuthenticated = Boolean(auth?.authenticated && auth.user);

  if (mounted && !loadingSession && !isAuthenticated) {
    return (
      <section className="mx-auto max-w-lg px-4 py-14 sm:px-6">
        <div className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-8 text-center shadow-sm">
          <ShieldCheck
            className="mx-auto size-10 text-[var(--sm-gold)]"
            strokeWidth={1.5}
          />
          <h1 className="mt-4 font-heading text-2xl font-medium text-foreground">
            Đăng nhập để quản lý tài khoản
          </h1>
          <p className="mt-2 text-sm leading-relaxed text-[var(--sm-muted)]">
            Theo dõi đơn hàng, in hóa đơn, lưu sổ địa chỉ và đổi điểm thưởng
            SIMMEN Points.
          </p>
          <div className="mt-6 flex flex-wrap justify-center gap-3">
            <Link
              href="/login?next=/account"
              className="inline-flex h-10 items-center justify-center rounded-full bg-[var(--sm-obsidian)] px-6 text-sm font-medium text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
            >
              Đăng nhập ngay
            </Link>
            <Link
              href="/register?next=/account"
              className="inline-flex h-10 items-center justify-center rounded-full border border-[var(--sm-border)] px-6 text-sm font-medium text-foreground hover:border-[var(--sm-gold)]"
            >
              Tạo tài khoản
            </Link>
          </div>
        </div>
      </section>
    );
  }

  return (
    <section className="mx-auto max-w-6xl px-4 py-8 sm:px-6 lg:py-12">
      <div className="grid gap-8 lg:grid-cols-12">
        <aside data-no-print="true" className="hidden lg:col-span-3 lg:block">
          <Suspense
            fallback={
              <div className="h-72 animate-pulse rounded-3xl bg-muted" />
            }
          >
            <AccountNavSidebar />
          </Suspense>
        </aside>

        <div className="min-w-0 space-y-6 lg:col-span-9">
          <Suspense fallback={null}>
            <AccountMobileTabs />
          </Suspense>
          <div>{children}</div>
        </div>
      </div>
    </section>
  );
}
