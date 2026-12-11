"use client";

import { useState } from "react";
import Image, { type ImageProps } from "next/image";
import {
  DEFAULT_PRODUCT_IMAGE,
  resolveAssetUrl,
  shouldBypassImageOptimization,
} from "@/lib/format";

interface SimmenImageProps extends Omit<ImageProps, "src"> {
  src: string | null | undefined;
  fallbackSrc?: string;
}

export function SimmenImage({
  src,
  alt,
  fallbackSrc = DEFAULT_PRODUCT_IMAGE,
  unoptimized,
  onError,
  ...props
}: SimmenImageProps) {
  const resolved = resolveAssetUrl(src);
  const [failedFor, setFailedFor] = useState<string | null>(null);
  const activeSrc = failedFor === resolved ? fallbackSrc : resolved;
  const bypassOptimization =
    unoptimized ?? shouldBypassImageOptimization(activeSrc);

  return (
    <Image
      {...props}
      src={activeSrc}
      alt={alt}
      unoptimized={bypassOptimization}
      onError={(e) => {
        if (activeSrc !== fallbackSrc) {
          setFailedFor(resolved);
        }
        onError?.(e);
      }}
    />
  );
}
