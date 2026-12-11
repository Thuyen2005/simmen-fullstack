import { describe, expect, it } from "vitest";
import {
  recommendMensSize,
  SIZE_GUIDE_ROWS,
} from "@/lib/size-recommender";

describe("size-recommender.ts", () => {
  it("provides complete Vietnamese size guide rows for M, L, XL, XXL", () => {
    expect(SIZE_GUIDE_ROWS.map((r) => r.size)).toEqual([
      "M",
      "L",
      "XL",
      "XXL",
    ]);
  });

  it("recommends expected sizes across height/weight tiers", () => {
    expect(
      recommendMensSize({ heightCm: 165, weightKg: 57, fit: "regular" }).size
    ).toBe("M");
    expect(
      recommendMensSize({ heightCm: 172, weightKg: 68, fit: "regular" }).size
    ).toBe("L");
    expect(
      recommendMensSize({ heightCm: 178, weightKg: 78, fit: "regular" }).size
    ).toBe("XL");
    expect(
      recommendMensSize({ heightCm: 186, weightKg: 88, fit: "regular" }).size
    ).toBe("XXL");
  });

  it("adjusts near tier boundaries based on fit preference", () => {
    expect(
      recommendMensSize({ heightCm: 166, weightKg: 60, fit: "relaxed" }).size
    ).toBe("L");
    expect(
      recommendMensSize({ heightCm: 165, weightKg: 63, fit: "slim" }).size
    ).toBe("M");
  });

  it("clamps extreme input heights and weights without throwing", () => {
    const low = recommendMensSize({
      heightCm: 120,
      weightKg: 30,
      fit: "regular",
    });
    const high = recommendMensSize({
      heightCm: 240,
      weightKg: 150,
      fit: "relaxed",
    });
    expect(low.size).toBe("M");
    expect(high.size).toBe("XXL");
    expect(low.confidenceNote).toContain("150 cm");
    expect(high.confidenceNote).toContain("200 cm");
  });
});
