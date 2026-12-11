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
