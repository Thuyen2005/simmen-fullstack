interface PrintInvoiceHeaderProps {
  subtitle: string;
  primaryMeta: string;
  secondaryMeta?: string | null;
  className?: string;
}

export function PrintInvoiceHeader({
  subtitle,
  primaryMeta,
  secondaryMeta,
  className,
}: PrintInvoiceHeaderProps) {
  return (
    <div
      data-print-letterhead="true"
      className={`sm-print-only border-b border-zinc-300 pb-4 text-black ${className ?? ""}`}
    >
      <div className="flex items-baseline justify-between gap-4">
        <div>
          <p className="font-heading text-xl font-bold tracking-[0.22em]">
            SIMMEN MENSWEAR
          </p>
          <p className="text-xs text-zinc-600">{subtitle}</p>
        </div>
        <div className="text-right text-xs text-zinc-600">
          <p className="font-semibold text-zinc-900">{primaryMeta}</p>
          {secondaryMeta ? <p>{secondaryMeta}</p> : null}
        </div>
      </div>
    </div>
  );
}
