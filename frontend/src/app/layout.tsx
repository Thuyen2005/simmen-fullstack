import { Suspense } from "react";
import type { Metadata } from "next";
import { Be_Vietnam_Pro, Playfair_Display } from "next/font/google";
import "./globals.css";
import { AppProviders } from "@/components/providers/app-providers";
import { AnnouncementBar } from "@/components/layout/announcement-bar";
import { Navbar } from "@/components/layout/navbar";
import { Footer } from "@/components/layout/footer";
import { MobileBottomNav } from "@/components/layout/mobile-bottom-nav";
import { CommandSearch } from "@/components/layout/command-search";
import { MiniCartDrawer } from "@/components/cart/mini-cart-drawer";

const playfair = Playfair_Display({
  subsets: ["latin", "vietnamese"],
  weight: ["500", "600", "700"],
  style: ["normal", "italic"],
  variable: "--font-playfair",
  display: "swap",
});

const beVietnamPro = Be_Vietnam_Pro({
  subsets: ["latin", "vietnamese"],
  weight: ["400", "500", "600", "700"],
  variable: "--font-be-vietnam",
  display: "swap",
});

export const metadata: Metadata = {
  title: {
    default: "SIMMEN — Thời Trang Nam Cao Cấp & Phong Cách Tối Giản",
    template: "%s | SIMMEN Menswear",
  },
  description:
    "Khám phá bộ sưu tập áo Polo, Sơ mi Oxford, Quần Tây Sidetab và Blazer chuẩn phom dáng nam giới Việt tại SIMMEN.",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html
      lang="vi"
      suppressHydrationWarning
      className={`${playfair.variable} ${beVietnamPro.variable} h-full antialiased`}
    >
      <body className="flex min-h-full flex-col bg-background text-foreground">
        <AppProviders>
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
        </AppProviders>
      </body>
    </html>
  );
}
