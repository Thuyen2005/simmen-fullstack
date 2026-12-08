export type MensSize = "M" | "L" | "XL" | "XXL";
export type SizeFitPreference = "slim" | "regular" | "relaxed";

export interface SizeRecommendationInput {
  heightCm: number;
  weightKg: number;
  fit: SizeFitPreference;
}

export interface SizeRecommendationResult {
  size: MensSize;
  chestCm: string;
  fitNote: string;
  confidenceNote: string;
}

export interface SizeGuideRow {
  size: MensSize;
  heightRange: string;
  weightRange: string;
  chestCm: string;
  shoulderCm: string;
  lengthCm: string;
}

export const SIZE_GUIDE_ROWS: SizeGuideRow[] = [
  {
    size: "M",
    heightRange: "1m60 – 1m68",
    weightRange: "52 – 62 kg",
    chestCm: "94 – 98 cm",
    shoulderCm: "43 cm",
    lengthCm: "68 cm",
  },
  {
    size: "L",
    heightRange: "1m68 – 1m75",
    weightRange: "62 – 72 kg",
    chestCm: "98 – 103 cm",
    shoulderCm: "45 cm",
    lengthCm: "70 cm",
  },
  {
    size: "XL",
    heightRange: "1m75 – 1m82",
    weightRange: "72 – 82 kg",
    chestCm: "103 – 108 cm",
    shoulderCm: "47 cm",
    lengthCm: "72 cm",
  },
  {
    size: "XXL",
    heightRange: "1m82 – 1m90",
    weightRange: "82 – 96 kg",
    chestCm: "108 – 114 cm",
    shoulderCm: "49 cm",
    lengthCm: "74 cm",
  },
];

const SIZES: MensSize[] = ["M", "L", "XL", "XXL"];

export function recommendMensSize({
  heightCm,
  weightKg,
  fit,
}: SizeRecommendationInput): SizeRecommendationResult {
  const safeHeight = Math.min(200, Math.max(150, heightCm));
  const safeWeight = Math.min(120, Math.max(45, weightKg));

  let heightIdx = 0;
  if (safeHeight > 182) heightIdx = 3;
  else if (safeHeight > 175) heightIdx = 2;
  else if (safeHeight > 168) heightIdx = 1;

  let weightIdx = 0;
  if (safeWeight > 82) weightIdx = 3;
  else if (safeWeight > 72) weightIdx = 2;
  else if (safeWeight > 62) weightIdx = 1;

  let index = Math.max(heightIdx, weightIdx);

  // Subtle adjustment for wearer fit preference near tier boundaries
  if (fit === "relaxed" && safeWeight >= 60 && index < 3) {
    const boundaryWeights = [60, 70, 80, 999];
    if (safeWeight >= boundaryWeights[index] - 2) {
      index = Math.min(3, index + 1);
    }
  } else if (fit === "slim" && index > 0 && heightIdx === weightIdx - 1) {
    const bmi = safeWeight / Math.pow(safeHeight / 100, 2);
    if (bmi < 23.5) {
      index = Math.max(0, index - 1);
    }
  }

  const chosen = SIZES[index];
  const row = SIZE_GUIDE_ROWS[index];

  const fitNote =
    fit === "slim"
      ? "Phom ôm gọn vai và eo, tôn dáng thanh lịch khi sơ vin."
      : fit === "relaxed"
        ? "Phom thoáng nhẹ phần ngực và vai, thoải mái cử động cả ngày."
        : "Phom cân đối chuẩn may đo nam Việt, dễ mặc đi làm lẫn dạo phố.";

  return {
    size: chosen,
    chestCm: row.chestCm,
    fitNote,
    confidenceNote: `Phù hợp thông số ${safeHeight} cm · ${safeWeight} kg (${row.heightRange}, ${row.weightRange}).`,
  };
}
