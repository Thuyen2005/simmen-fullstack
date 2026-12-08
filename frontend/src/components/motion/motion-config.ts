export const SM_EASE = [0.22, 1, 0.36, 1] as const;

export const SM_SPRING = {
  type: "spring",
  stiffness: 380,
  damping: 30,
} as const;

export const SM_TRANSITION = {
  duration: 0.55,
  ease: SM_EASE,
} as const;
