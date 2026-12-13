import { describe, expect, it } from "vitest";
import {
  DEFAULT_PRODUCT_IMAGE,
  FREESHIP_THRESHOLD,
  formatVnd,
  resolveAssetUrl,
  resolveNotificationHref,
  shouldBypassImageOptimization,
} from "@/lib/format";

describe("format.ts", () => {
  it("defines standard 500k freeship threshold", () => {
    expect(FREESHIP_THRESHOLD).toBe(500_000);
  });

  it("formats VND currencies and handles edge values safely", () => {
    expect(formatVnd(590000)).toBe("590.000₫");
    expect(formatVnd(0)).toBe("0₫");
    expect(formatVnd(null)).toBe("0₫");
    expect(formatVnd(undefined)).toBe("0₫");
    expect(formatVnd(Number.NaN)).toBe("0₫");
  });

  it("resolves product image URLs and falls back safely", () => {
    expect(resolveAssetUrl(null)).toBe(DEFAULT_PRODUCT_IMAGE);
    expect(resolveAssetUrl("   ")).toBe(DEFAULT_PRODUCT_IMAGE);
    expect(resolveAssetUrl("images_simmen/sp01.jpg")).toBe(
      "/images_simmen/sp01.jpg"
    );
    expect(resolveAssetUrl("/uploads/a.png")).toBe("/uploads/a.png");
    expect(resolveAssetUrl("https://img.vietqr.io/sample.png")).toBe(
      "https://img.vietqr.io/sample.png"
    );
    expect(resolveAssetUrl("blob:http://localhost:3000/abc-123")).toBe(
      "blob:http://localhost:3000/abc-123"
    );
  });

  it("maps legacy notification URLs and blocks open redirects", () => {
    expect(resolveNotificationHref("/orders/42")).toBe("/account/orders/42");
    expect(resolveNotificationHref("/orders")).toBe("/account/orders");
    expect(resolveNotificationHref("/profile", "LOYALTY")).toBe(
      "/account/loyalty"
    );
    expect(resolveNotificationHref("/profile", "SYSTEM")).toBe(
      "/account/profile"
    );
    expect(resolveNotificationHref("https://evil.com")).toBeNull();
    expect(resolveNotificationHref("//evil.com/phish")).toBeNull();
  });

  it("enables Next image optimization only for whitelisted asset patterns", () => {
    expect(shouldBypassImageOptimization("/images_simmen/sp01.jpg")).toBe(false);
    expect(shouldBypassImageOptimization("uploads/gallery-1.webp")).toBe(false);
    expect(shouldBypassImageOptimization("https://images.pexels.com/photos/1.jpeg")).toBe(false);
    expect(shouldBypassImageOptimization("https://img.vietqr.io/image/a.png")).toBe(false);
    expect(shouldBypassImageOptimization("data:image/png;base64,AAA")).toBe(true);
    expect(shouldBypassImageOptimization("blob:http://localhost:3000/abc-123")).toBe(true);
    expect(shouldBypassImageOptimization("/images_simmen/logo.svg")).toBe(true);
    expect(shouldBypassImageOptimization("https://untrusted.example.com/a.jpg")).toBe(true);
  });
});
