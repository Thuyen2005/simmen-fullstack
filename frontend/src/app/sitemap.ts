import type { MetadataRoute } from "next";
import { connection } from "next/server";
import { SITE_URL, toAbsoluteUrl } from "@/lib/seo";
import type { ApiResponse, ProductCatalogResponse } from "@/types/api";

const STATIC_ROUTES: {
  path: string;
  changeFrequency: MetadataRoute.Sitemap[number]["changeFrequency"];
  priority: number;
}[] = [
  { path: "/", changeFrequency: "daily", priority: 1.0 },
  { path: "/products", changeFrequency: "daily", priority: 0.9 },
  { path: "/vouchers", changeFrequency: "weekly", priority: 0.7 },
  { path: "/showrooms", changeFrequency: "monthly", priority: 0.7 },
  { path: "/about", changeFrequency: "monthly", priority: 0.6 },
  { path: "/policies", changeFrequency: "monthly", priority: 0.5 },
  { path: "/faq", changeFrequency: "monthly", priority: 0.5 },
  { path: "/track-order", changeFrequency: "monthly", priority: 0.5 },
];

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  await connection();
  const now = new Date();
  const entries: MetadataRoute.Sitemap = STATIC_ROUTES.map((route) => ({
    url: route.path === "/" ? SITE_URL : toAbsoluteUrl(route.path),
    lastModified: now,
    changeFrequency: route.changeFrequency,
    priority: route.priority,
  }));

  const backendUrl = (
    process.env.BACKEND_INTERNAL_URL || "http://localhost:8080"
  ).replace(/\/+$/, "");

  try {
    const res = await fetch(
      `${backendUrl}/api/v1/products?page=1&pageSize=100`,
      {
        method: "GET",
        headers: { Accept: "application/json" },
        cache: "no-store",
        signal: AbortSignal.timeout(3000),
      }
    );
    if (res.ok) {
      const payload =
        (await res.json()) as ApiResponse<ProductCatalogResponse>;
      const items = payload?.data?.products?.items ?? [];
      for (const p of items) {
        const modified = p.createdAt ? new Date(p.createdAt) : now;
        entries.push({
          url: toAbsoluteUrl(`/products/${p.productId}`),
          lastModified: Number.isNaN(modified.getTime()) ? now : modified,
          changeFrequency: "weekly",
          priority: 0.8,
        });
      }
    }
  } catch {
    // Graceful fallback when backend is offline
  }

  return entries;
}
