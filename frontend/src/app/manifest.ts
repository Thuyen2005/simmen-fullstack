import type { MetadataRoute } from "next";

export default function manifest(): MetadataRoute.Manifest {
  return {
    name: "SIMMEN — Quiet Luxury Menswear Việt",
    short_name: "SIMMEN",
    description:
      "Thời trang nam thiết kế tối giản chuẩn phom dáng nam giới Việt — Áo Polo, Sơ mi Oxford, Quần Tây Sidetab và Blazer.",
    start_url: "/",
    display: "standalone",
    background_color: "#0b0d11",
    theme_color: "#b8924a",
    icons: [
      {
        src: "/favicon.ico",
        sizes: "any",
        type: "image/x-icon",
      },
      {
        src: "/icon",
        sizes: "32x32",
        type: "image/png",
      },
      {
        src: "/apple-icon",
        sizes: "180x180",
        type: "image/png",
      },
    ],
  };
}
