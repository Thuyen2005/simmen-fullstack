"use client";

import { useState } from "react";
import { Check, Ruler, Sparkles } from "lucide-react";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { SheenButton } from "@/components/motion/sheen-button";
import {
  recommendMensSize,
  SIZE_GUIDE_ROWS,
  type MensSize,
  type SizeFitPreference,
} from "@/lib/size-recommender";
import { cn } from "@/lib/utils";

interface SmartSizeModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  availableSizes: string[];
  onApplySize: (size: string) => void;
}

const FIT_OPTIONS: Array<{ value: SizeFitPreference; label: string }> = [
  { value: "slim", label: "Ôm gọn (Slim)" },
  { value: "regular", label: "Vừa vặn (Regular)" },
  { value: "relaxed", label: "Thoải mái (Relaxed)" },
];

export function SmartSizeModal({
  open,
  onOpenChange,
  availableSizes,
  onApplySize,
}: SmartSizeModalProps) {
  const [heightCm, setHeightCm] = useState(174);
  const [weightKg, setWeightKg] = useState(68);
  const [fit, setFit] = useState<SizeFitPreference>("regular");

  const rec = recommendMensSize({ heightCm, weightKg, fit });
  const sizeAvailable =
    availableSizes.length === 0 ||
    availableSizes.some((s) => s.toUpperCase() === rec.size);
  const fallbackSize: MensSize =
    sizeAvailable || availableSizes.length === 0
      ? rec.size
      : ((availableSizes[0]?.toUpperCase() as MensSize) || rec.size);

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-h-[90dvh] max-w-xl overflow-x-hidden overflow-y-auto p-5 sm:max-w-xl sm:p-6">
        <DialogHeader className="min-w-0 pr-8">
          <DialogTitle className="font-heading flex items-center gap-2 text-xl">
            <Ruler className="size-5 shrink-0 text-[var(--sm-gold)]" />
            <span>Tư vấn &amp; Bảng thông số Size SIMMEN</span>
          </DialogTitle>
          <DialogDescription>
            Tối ưu chuẩn vóc dáng nam giới Việt — chọn nhanh size phù hợp chỉ
            với chiều cao và cân nặng.
          </DialogDescription>
        </DialogHeader>

        <Tabs defaultValue="recommend" className="mt-2 min-w-0">
          <TabsList className="w-full">
            <TabsTrigger value="recommend" className="flex-1">
              <Sparkles className="size-3.5" />
              <span>Gợi ý thông minh</span>
            </TabsTrigger>
            <TabsTrigger value="guide" className="flex-1">
              <Ruler className="size-3.5" />
              <span>Bảng size chuẩn</span>
            </TabsTrigger>
          </TabsList>

          <TabsContent value="recommend" className="mt-4 space-y-5">
            {/* Height */}
            <div className="space-y-2">
              <div className="flex items-center justify-between text-sm">
                <label htmlFor="sm-height-range" className="font-medium">
                  Chiều cao (cm)
                </label>
                <span className="sm-tabular rounded-full border border-[var(--sm-border)] bg-[var(--sm-surface)] px-3 py-0.5 text-xs font-semibold text-foreground">
                  {heightCm} cm
                </span>
              </div>
              <input
                id="sm-height-range"
                type="range"
                min={155}
                max={195}
                step={1}
                value={heightCm}
                onChange={(e) => setHeightCm(Number(e.target.value))}
                className="h-2 w-full cursor-pointer accent-[var(--sm-gold)]"
              />
              <div className="flex justify-between text-[11px] text-[var(--sm-muted)]">
                <span>155 cm</span>
                <span>175 cm</span>
                <span>195 cm</span>
              </div>
            </div>

            {/* Weight */}
            <div className="space-y-2">
              <div className="flex items-center justify-between text-sm">
                <label htmlFor="sm-weight-range" className="font-medium">
                  Cân nặng (kg)
                </label>
                <span className="sm-tabular rounded-full border border-[var(--sm-border)] bg-[var(--sm-surface)] px-3 py-0.5 text-xs font-semibold text-foreground">
                  {weightKg} kg
                </span>
              </div>
              <input
                id="sm-weight-range"
                type="range"
                min={48}
                max={105}
                step={1}
                value={weightKg}
                onChange={(e) => setWeightKg(Number(e.target.value))}
                className="h-2 w-full cursor-pointer accent-[var(--sm-gold)]"
              />
              <div className="flex justify-between text-[11px] text-[var(--sm-muted)]">
                <span>48 kg</span>
                <span>75 kg</span>
                <span>105 kg</span>
              </div>
            </div>

            {/* Fit preference */}
            <div className="space-y-2">
              <span className="block text-sm font-medium">
                Sở thích phom mặc
              </span>
              <div className="grid grid-cols-3 gap-2">
                {FIT_OPTIONS.map((opt) => {
                  const active = fit === opt.value;
                  return (
                    <button
                      key={opt.value}
                      type="button"
                      onClick={() => setFit(opt.value)}
                      className={cn(
                        "rounded-xl border px-2.5 py-2 text-xs font-medium transition-colors",
                        active
                          ? "border-[var(--sm-gold)] bg-[var(--sm-gold-soft)] text-foreground"
                          : "border-[var(--sm-border)] bg-[var(--sm-surface)] text-[var(--sm-muted)] hover:border-[var(--sm-gold)]/60"
                      )}
                    >
                      {opt.label}
                    </button>
                  );
                })}
              </div>
            </div>

            {/* Output card */}
            <div
              data-testid="smart-size-result"
              className="rounded-2xl border border-[var(--sm-gold)]/45 bg-[var(--sm-gold-soft)] p-4"
            >
              <div className="flex items-center justify-between gap-4">
                <div>
                  <span className="text-[11px] font-semibold tracking-[0.16em] text-[var(--sm-gold)] uppercase">
                    Khuyến nghị từ SIMMEN
                  </span>
                  <p className="font-heading mt-1 text-2xl font-semibold text-foreground">
                    Size {rec.size}
                  </p>
                  <p className="mt-1 text-xs text-[var(--sm-muted)]">
                    {rec.confidenceNote}
                  </p>
                  <p className="mt-1 text-xs text-foreground">{rec.fitNote}</p>
                </div>

                <div className="flex size-16 shrink-0 items-center justify-center rounded-2xl border border-[var(--sm-gold)] bg-[var(--sm-obsidian)] font-heading text-2xl font-bold text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]">
                  {rec.size}
                </div>
              </div>

              <div className="mt-4 flex flex-wrap items-center justify-between gap-3 border-t border-[var(--sm-border)] pt-3">
                <span className="text-xs text-[var(--sm-muted)]">
                  Vòng ngực tham chiếu:{" "}
                  <strong className="text-foreground">{rec.chestCm}</strong>
                </span>
                <SheenButton
                  variant="obsidian"
                  onClick={() => {
                    onApplySize(fallbackSize);
                    onOpenChange(false);
                  }}
                  className="px-4 py-2 text-xs"
                >
                  <Check className="size-3.5" />
                  <span>Áp dụng size {fallbackSize}</span>
                </SheenButton>
              </div>
            </div>
          </TabsContent>

          <TabsContent value="guide" className="mt-4 min-w-0">
            <div className="w-full overflow-x-auto rounded-xl border border-[var(--sm-border)]">
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Size</TableHead>
                    <TableHead>Chiều cao</TableHead>
                    <TableHead>Cân nặng</TableHead>
                    <TableHead>Vòng ngực</TableHead>
                    <TableHead>Vai / Dài áo</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {SIZE_GUIDE_ROWS.map((row) => (
                    <TableRow key={row.size}>
                      <TableCell className="font-semibold">
                        {row.size}
                      </TableCell>
                      <TableCell className="sm-tabular">
                        {row.heightRange}
                      </TableCell>
                      <TableCell className="sm-tabular">
                        {row.weightRange}
                      </TableCell>
                      <TableCell className="sm-tabular">
                        {row.chestCm}
                      </TableCell>
                      <TableCell className="sm-tabular">
                        {row.shoulderCm} / {row.lengthCm}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </div>
            <p className="mt-3 text-xs leading-relaxed text-[var(--sm-muted)]">
              Lưu ý: Số đo sản phẩm hoàn thiện có sai số ±1cm tùy theo độ co
              giãn tự nhiên của từng chất liệu (Cotton Pique, Oxford, Linen hay
              Wool Blend).
            </p>
          </TabsContent>
        </Tabs>
      </DialogContent>
    </Dialog>
  );
}
