import { Suspense } from "react";
import type { Metadata } from "next";
import { Be_Vietnam_Pro, Playfair_Display } from "next/font/google";
import "./globals.css";
import { AppProviders } from "@/components/providers/app-providers";
import { StorefrontChrome } from "@/components/layout/storefront-chrome";
import { SITE_URL, toAbsoluteUrl } from "@/lib/seo";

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
  metadataBase: new URL(SITE_URL),
  title: {
    default: "SIMMEN — Thời Trang Nam Cao Cấp & Phong Cách Tối Giản",
    template: "%s | SIMMEN Menswear",
  },
  description:
    "Khám phá bộ sưu tập áo Polo, Sơ mi Oxford, Quần Tây Sidetab và Blazer chuẩn phom dáng nam giới Việt tại SIMMEN.",
  keywords: [
    "SIMMEN",
    "thời trang nam",
    "menswear",
    "áo polo nam",
    "sơ mi oxford",
    "quần tây sidetab",
    "blazer nam",
  ],
  authors: [{ name: "SIMMEN Menswear" }],
  creator: "SIMMEN Menswear",
  alternates: {
    canonical: "/",
  },
  openGraph: {
    type: "website",
    locale: "vi_VN",
    siteName: "SIMMEN Menswear",
    title: "SIMMEN — Thời Trang Nam Cao Cấp & Phong Cách Tối Giản",
    description:
      "Quiet Luxury Menswear Việt — May đo tinh chuẩn, chất liệu chọn lọc, giao hàng toàn quốc.",
    url: SITE_URL,
    images: [
      {
        url: toAbsoluteUrl("/images_simmen/banner_1.jpg"),
        width: 1200,
        height: 630,
        alt: "SIMMEN Quiet Luxury Menswear",
      },
    ],
  },
  twitter: {
    card: "summary_large_image",
    title: "SIMMEN — Thời Trang Nam Cao Cấp & Phong Cách Tối Giản",
    description:
      "Khám phá bộ sưu tập Polo, Sơ mi Oxford, Quần Tây Sidetab và Blazer chuẩn phom dáng nam giới Việt tại SIMMEN.",
    images: [toAbsoluteUrl("/images_simmen/banner_1.jpg")],
  },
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
