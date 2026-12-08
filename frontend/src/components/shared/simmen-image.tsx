"use client";

import { useState } from "react";
import Image, { type ImageProps } from "next/image";
import { DEFAULT_PRODUCT_IMAGE, resolveAssetUrl } from "@/lib/format";

interface SimmenImageProps extends Omit<ImageProps, "src" | "unoptimized"> {
  src: string | null | undefined;
  fallbackSrc?: string;
}

export function SimmenImage({
  src,
  alt,
  fallbackSrc = DEFAULT_PRODUCT_IMAGE,
  onError,
  ...props
}: SimmenImageProps) {
  const resolved = resolveAssetUrl(src);
  const [failedFor, setFailedFor] = useState<string | null>(null);
  const activeSrc = failedFor === resolved ? fallbackSrc : resolved;

  return (
    <Image
      {...props}
      src={activeSrc}
      alt={alt}
      unoptimized
      onError={(e) => {
        if (activeSrc !== fallbackSrc) {
          setFailedFor(resolved);
        }
        onError?.(e);
      }}
    />
  );
}
