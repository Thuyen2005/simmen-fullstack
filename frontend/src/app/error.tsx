"use client";

import { useEffect } from "react";
import { RotateCcw } from "lucide-react";
import { ErrorView } from "@/components/shared/error-view";

export default function RootErrorPage({
  error,
  retry,
  reset,
}: {
  error: Error & { digest?: string };
  retry?: () => void;
  reset?: () => void;
}) {
  useEffect(() => {
    console.error("SIMMEN route error boundary:", error);
  }, [error]);

  const handleRetry = () => {
    if (typeof retry === "function") {
      retry();
    } else if (typeof reset === "function") {
      reset();
    } else {
      window.location.reload();
    }
  };

  return (
    <ErrorView
      code="500"
      eyebrow="SIMMEN STUDIO • SỰ CỐ TẠM THỜI"
      title="Đã có sự cố xảy ra khi tải trang"
      description="Hệ thống vừa ghi nhận một gián đoạn bất ngờ. Bạn vui lòng thử tải lại trang hoặc quay về trang chủ SIMMEN."
      digest={error?.digest}
      customPrimaryAction={
        <button
          type="button"
          onClick={handleRetry}
          className="inline-flex h-10 items-center justify-center gap-2 rounded-full bg-[var(--sm-obsidian)] px-6 text-sm font-medium text-[#faf9f6] transition-opacity hover:opacity-90 dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
        >
          <RotateCcw className="size-4" />
          Thử lại
        </button>
      }
      actions={[{ label: "Về trang chủ", href: "/", variant: "outline" }]}
    />
  );
}
