import { Suspense } from "react";
import type { Metadata } from "next";
import { Be_Vietnam_Pro, Playfair_Display } from "next/font/google";
import "./globals.css";
import { AppProviders } from "@/components/providers/app-providers";
import { StorefrontChrome } from "@/components/layout/storefront-chrome";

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
          <Suspense fallback={<main className="flex-1">{children}</main>}>
            <StorefrontChrome>{children}</StorefrontChrome>
          </Suspense>
        </AppProviders>
      </body>
    </html>
  );
}
