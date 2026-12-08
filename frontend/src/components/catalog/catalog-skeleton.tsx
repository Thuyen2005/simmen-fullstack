export function CatalogSkeleton() {
  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:py-14">
      <div className="mb-10 space-y-3 border-b border-[var(--sm-border)] pb-8">
        <div className="h-3 w-32 animate-pulse rounded bg-muted" />
        <div className="h-10 w-72 max-w-full animate-pulse rounded-lg bg-muted" />
        <div className="h-4 w-96 max-w-full animate-pulse rounded bg-muted" />
      </div>

      <div className="flex flex-col gap-8 lg:flex-row">
        <aside className="hidden w-64 shrink-0 space-y-6 lg:block">
          {Array.from({ length: 4 }).map((_, idx) => (
            <div
              key={idx}
              className="space-y-3 rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-4"
            >
              <div className="h-4 w-28 animate-pulse rounded bg-muted" />
              <div className="space-y-2">
                <div className="h-8 w-full animate-pulse rounded-lg bg-muted" />
                <div className="h-8 w-4/5 animate-pulse rounded-lg bg-muted" />
                <div className="h-8 w-3/5 animate-pulse rounded-lg bg-muted" />
              </div>
            </div>
          ))}
        </aside>

        <div className="flex-1 space-y-6">
          <div className="flex items-center justify-between gap-4">
            <div className="h-9 w-40 animate-pulse rounded-full bg-muted" />
            <div className="h-9 w-44 animate-pulse rounded-full bg-muted" />
          </div>

          <div className="grid grid-cols-2 gap-x-4 gap-y-8 sm:grid-cols-3 sm:gap-x-6">
            {Array.from({ length: 6 }).map((_, idx) => (
              <div key={idx} className="space-y-3">
                <div className="aspect-[4/5] w-full animate-pulse rounded-2xl border border-[var(--sm-border)] bg-muted" />
                <div className="h-3 w-20 animate-pulse rounded bg-muted" />
                <div className="h-4 w-4/5 animate-pulse rounded bg-muted" />
                <div className="h-4 w-24 animate-pulse rounded bg-muted" />
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
