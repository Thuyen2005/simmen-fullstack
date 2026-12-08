export function HomeSkeleton() {
  return (
    <div className="animate-pulse">
      <div className="mx-auto max-w-7xl px-4 pt-6 pb-8 sm:px-6 lg:pt-8 lg:pb-12">
        <div className="h-[460px] rounded-3xl bg-muted/70" />
      </div>
      <div className="h-12 border-y border-[var(--sm-border)] bg-muted/40" />
      <div className="mx-auto max-w-7xl px-4 py-14 sm:px-6">
        <div className="mb-8 h-8 w-64 rounded-lg bg-muted/70" />
        <div className="grid grid-cols-2 gap-4 lg:grid-cols-12">
          <div className="col-span-2 aspect-[16/10] rounded-2xl bg-muted/70 lg:col-span-6" />
          <div className="col-span-2 aspect-[16/10] rounded-2xl bg-muted/70 lg:col-span-6" />
        </div>
      </div>
      <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6">
        <div className="mb-8 h-8 w-56 rounded-lg bg-muted/70" />
        <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
          {Array.from({ length: 4 }).map((_, i) => (
            <div key={i} className="space-y-3">
              <div className="aspect-[4/5] rounded-2xl bg-muted/70" />
              <div className="h-4 w-3/4 rounded bg-muted/70" />
              <div className="h-4 w-1/3 rounded bg-muted/70" />
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
