"use client";

import { Suspense, type ReactNode } from "react";
import { usePathname } from "next/navigation";
import { AnnouncementBar } from "@/components/layout/announcement-bar";
import { Navbar } from "@/components/layout/navbar";
import { Footer } from "@/components/layout/footer";
import { MobileBottomNav } from "@/components/layout/mobile-bottom-nav";
import { CommandSearch } from "@/components/layout/command-search";
import { MiniCartDrawer } from "@/components/cart/mini-cart-drawer";

export function StorefrontChrome({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  const isAdminRoute = pathname?.startsWith("/admin");

  if (isAdminRoute) {
    return <>{children}</>;
  }

  return (
    <>
      <AnnouncementBar />
      <Suspense
        fallback={
          <header className="sticky top-0 z-40 h-16 border-b border-[var(--sm-border)] bg-[var(--sm-surface)]/85 lg:h-[4.25rem]" />
        }
      >
        <Navbar />
      </Suspense>
      <main className="flex-1 pb-16 md:pb-0">{children}</main>
      <Footer />
      <Suspense fallback={null}>
        <MobileBottomNav />
      </Suspense>
      <CommandSearch />
      <MiniCartDrawer />
    </>
  );
}
