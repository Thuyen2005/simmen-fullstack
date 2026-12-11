import { describe, expect, it } from "vitest";
import { sanitizeNextPath } from "@/lib/safe-redirect";

describe("safe-redirect.ts", () => {
  it("allows safe internal relative paths", () => {
    expect(sanitizeNextPath("/account/orders")).toBe("/account/orders");
    expect(sanitizeNextPath("/products?categoryId=1")).toBe(
      "/products?categoryId=1"
    );
  });

  it("blocks external URLs, protocol-relative paths, backslashes, and CRLF", () => {
    expect(sanitizeNextPath("https://evil.com")).toBe("/");
    expect(sanitizeNextPath("//evil.com")).toBe("/");
    expect(sanitizeNextPath("/\\evil.com")).toBe("/");
    expect(sanitizeNextPath("/ok\r\nHeader: bad", "/login")).toBe("/login");
    expect(sanitizeNextPath(null, "/products")).toBe("/products");
  });
});
