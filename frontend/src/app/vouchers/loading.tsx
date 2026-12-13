export default function VouchersLoading() {
  return (
    <div
      aria-busy="true"
      aria-label="Đang tải kho ưu đãi"
      className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:py-14"
    >
      <div className="mb-10 space-y-3 border-b border-[var(--sm-border)] pb-8">
        <div className="h-3 w-36 animate-pulse rounded bg-muted/70" />
        <div className="h-9 w-80 max-w-full animate-pulse rounded bg-muted/70" />
        <div className="h-4 w-full max-w-2xl animate-pulse rounded bg-muted/70" />
      </div>

      <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
        {Array.from({ length: 6 }).map((_, idx) => (
          <div
            key={idx}
            className="h-48 animate-pulse rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6"
          >
            <div className="h-4 w-28 rounded bg-muted/70" />
            <div className="mt-4 h-7 w-40 rounded bg-muted/70" />
            <div className="mt-6 h-9 w-full rounded-full bg-muted/70" />
          </div>
        ))}
      </div>
    </div>
  );
}
