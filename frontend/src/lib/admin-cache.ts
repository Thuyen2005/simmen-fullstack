export async function triggerCatalogRevalidate(
  productId?: number
): Promise<void> {
  try {
    await fetch("/api/internal/revalidate", {
      method: "POST",
      credentials: "include",
      headers: {
        "Content-Type": "application/json",
        "X-Requested-With": "SIMMEN-Admin",
      },
      body: JSON.stringify(productId ? { productId } : {}),
    });
  } catch {
    // Non-blocking cache invalidation
  }
}
