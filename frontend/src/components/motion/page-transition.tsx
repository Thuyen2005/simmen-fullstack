"use client";

import type { ReactNode } from "react";
import { motion, useReducedMotion } from "motion/react";
import { SM_EASE } from "./motion-config";

export function PageTransition({
  children,
  className,
}: {
  children: ReactNode;
  className?: string;
}) {
  const prefersReduced = useReducedMotion();

  if (prefersReduced) {
    return <div className={className}>{children}</div>;
  }

  return (
    <motion.div
      initial={{ opacity: 0, y: 8 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.38, ease: SM_EASE }}
      className={className}
    >
      {children}
    </motion.div>
  );
}
