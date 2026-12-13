"use client";

import { Suspense, type ReactNode } from "react";
import dynamic from "next/dynamic";
import { usePathname } from "next/navigation";
import { AnnouncementBar } from "@/components/layout/announcement-bar";
import { Navbar } from "@/components/layout/navbar";
import { Footer } from "@/components/layout/footer";
import { MobileBottomNav } from "@/components/layout/mobile-bottom-nav";

const CommandSearch = dynamic(
  () =>
    import("@/components/layout/command-search").then(
      (mod) => mod.CommandSearch
    ),
  { ssr: false }
);

const MiniCartDrawer = dynamic(
  () =>
    import("@/components/cart/mini-cart-drawer").then(
      (mod) => mod.MiniCartDrawer
    ),
  { ssr: false }
);

export function StorefrontChrome({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  const isAdminRoute = pathname?.startsWith("/admin");

  if (isAdminRoute) {
    return <>{children}</>;
  }

  return (
    <>
      <a
        href="#main-content"
        className="sr-only focus:not-sr-only focus:fixed focus:top-3 focus:left-3 focus:z-[100] focus:rounded-full focus:bg-[var(--sm-obsidian)] focus:px-4 focus:py-2 focus:text-xs focus:font-medium focus:text-[#faf9f6] focus:shadow-lg focus:outline-none focus:ring-2 focus:ring-[var(--sm-gold)] dark:focus:bg-[var(--sm-gold)] dark:focus:text-[#0b0d11]"
      >
        Chuyển đến nội dung chính
      </a>
      <AnnouncementBar />
      <Suspense
        fallback={
          <header className="sticky top-0 z-40 h-16 border-b border-[var(--sm-border)] bg-[var(--sm-surface)]/85 lg:h-[4.25rem]" />
        }
      >
        <Navbar />
      </Suspense>
      <main id="main-content" tabIndex={-1} className="flex-1 pb-16 outline-none md:pb-0">
        {children}
      </main>
      <Footer />
      <Suspense fallback={null}>
        <MobileBottomNav />
      </Suspense>
      <CommandSearch />
      <MiniCartDrawer />
    </>
  );
}
