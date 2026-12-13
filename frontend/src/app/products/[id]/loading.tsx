export default function ProductDetailLoading() {
  return (
    <div
      aria-busy="true"
      aria-label="Đang tải thông tin sản phẩm"
      className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:py-12"
    >
      <div className="mb-6 flex items-center gap-2">
        <div className="h-3 w-16 animate-pulse rounded bg-muted/70" />
        <div className="h-3 w-20 animate-pulse rounded bg-muted/70" />
        <div className="h-3 w-40 animate-pulse rounded bg-muted/70" />
      </div>

      <div className="grid gap-10 lg:grid-cols-12 lg:gap-12">
        <div className="space-y-4 lg:col-span-6">
          <div className="aspect-[4/5] w-full animate-pulse rounded-2xl border border-[var(--sm-border)] bg-muted/70" />
          <div className="grid grid-cols-4 gap-3">
            {Array.from({ length: 4 }).map((_, idx) => (
              <div
                key={idx}
                className="aspect-[4/5] animate-pulse rounded-xl border border-[var(--sm-border)] bg-muted/70"
              />
            ))}
          </div>
        </div>

        <div className="space-y-6 lg:col-span-6">
          <div className="space-y-3 border-b border-[var(--sm-border)] pb-6">
            <div className="h-3 w-28 animate-pulse rounded bg-muted/70" />
            <div className="h-9 w-4/5 animate-pulse rounded bg-muted/70" />
            <div className="h-7 w-36 animate-pulse rounded bg-muted/70" />
          </div>

          <div className="space-y-3">
            <div className="h-4 w-24 animate-pulse rounded bg-muted/70" />
            <div className="flex gap-2">
              {Array.from({ length: 4 }).map((_, idx) => (
                <div
                  key={idx}
                  className="h-10 w-14 animate-pulse rounded-xl border border-[var(--sm-border)] bg-muted/70"
                />
              ))}
            </div>
          </div>

          <div className="flex gap-3 pt-2">
            <div className="h-11 w-28 animate-pulse rounded-full bg-muted/70" />
            <div className="h-11 flex-1 animate-pulse rounded-full bg-muted/70" />
            <div className="size-11 animate-pulse rounded-full bg-muted/70" />
          </div>

          <div className="h-11 w-full animate-pulse rounded-full border border-[var(--sm-border)] bg-muted/70" />
        </div>
      </div>
    </div>
  );
}
