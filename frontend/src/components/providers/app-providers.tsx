"use client";

import type { ReactNode } from "react";
import { Toaster } from "@/components/ui/sonner";
import { ThemeProvider } from "./theme-provider";
import { LenisProvider } from "./lenis-provider";
import { StorefrontProvider } from "./storefront-provider";

export function AppProviders({ children }: { children: ReactNode }) {
  return (
    <ThemeProvider>
      <LenisProvider>
        <StorefrontProvider>
          {children}
          <Toaster position="bottom-right" richColors closeButton />
        </StorefrontProvider>
      </LenisProvider>
    </ThemeProvider>
  );
}
