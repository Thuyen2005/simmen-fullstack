"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { ChevronRight, Clock, Search, Tag, Trash2 } from "lucide-react";
import {
  Command,
  CommandDialog,
  CommandEmpty,
  CommandGroup,
  CommandInput,
  CommandItem,
  CommandList,
  CommandSeparator,
} from "@/components/ui/command";
import { useStorefront } from "@/components/providers/storefront-provider";
import { SimmenImage } from "@/components/shared/simmen-image";
import { formatVnd } from "@/lib/format";
import type { ApiResponse, ProductSuggestDto } from "@/types/api";

const RECENT_STORAGE_KEY = "sm_recent_searches";
const QUICK_TAGS = ["Áo Polo", "Sơ mi Oxford", "Quần Tây", "Blazer"];

function readRecentSearches(): string[] {
  if (typeof window === "undefined") return [];
  try {
    const raw = window.localStorage.getItem(RECENT_STORAGE_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed)
      ? parsed.filter((s): s is string => typeof s === "string").slice(0, 5)
      : [];
  } catch {
    return [];
  }
}

function saveRecentSearch(term: string): string[] {
  const clean = term.trim();
  if (!clean || typeof window === "undefined") return [];
  const next = [
    clean,
    ...readRecentSearches().filter(
      (item) => item.toLowerCase() !== clean.toLowerCase()
    ),
  ].slice(0, 5);
  try {
    window.localStorage.setItem(RECENT_STORAGE_KEY, JSON.stringify(next));
  } catch {
    // Ignore storage quota errors
  }
  return next;
}

export function CommandSearch() {
  const router = useRouter();
  const { searchOpen, setSearchOpen } = useStorefront();
  const [query, setQuery] = useState("");
  const [results, setResults] = useState<ProductSuggestDto[]>([]);
  const [loading, setLoading] = useState(false);
  const [settledQuery, setSettledQuery] = useState("");
  const [searchError, setSearchError] = useState<string | null>(null);
  const [recentSearches, setRecentSearches] = useState<string[]>([]);

  const clearRecentSearches = () => {
    if (typeof window !== "undefined") {
      try {
        window.localStorage.removeItem(RECENT_STORAGE_KEY);
      } catch {
        // Ignore storage errors
      }
    }
    setRecentSearches([]);
  };

  useEffect(() => {
    const handleKeyDown = (e: KeyboardEvent) => {
      if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === "k") {
        e.preventDefault();
        setSearchOpen(!searchOpen);
      }
    };
    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, [searchOpen, setSearchOpen]);

  useEffect(() => {
    if (!searchOpen) return;
    const frame = requestAnimationFrame(() => {
      setRecentSearches(readRecentSearches());
    });
    return () => cancelAnimationFrame(frame);
  }, [searchOpen]);

  useEffect(() => {
    const trimmed = query.trim();
    if (!trimmed) {
      return;
    }

    const controller = new AbortController();
    const timer = setTimeout(async () => {
      setLoading(true);
      setSearchError(null);
      try {
        const res = await fetch(
          `/api/v1/products/suggest?q=${encodeURIComponent(trimmed)}`,
          { signal: controller.signal }
        );
        if (res.ok) {
          const json = (await res.json()) as ApiResponse<ProductSuggestDto[]>;
          setResults(Array.isArray(json.data) ? json.data : []);
          setSearchError(null);
        } else {
          setResults([]);
          setSearchError(
            res.status === 429
              ? "Bạn tìm kiếm hơi nhanh, vui lòng thử lại sau vài giây."
              : "Không thể tải gợi ý sản phẩm lúc này."
          );
        }
        setSettledQuery(trimmed);
      } catch (err) {
        if ((err as Error).name !== "AbortError") {
          setResults([]);
          setSearchError("Mất kết nối máy chủ khi tìm kiếm.");
          setSettledQuery(trimmed);
        }
      } finally {
        setLoading(false);
      }
    }, 220);

    return () => {
      clearTimeout(timer);
      controller.abort();
    };
  }, [query]);

  const navigateToSearch = (term: string) => {
    const clean = term.trim();
    if (clean) {
      setRecentSearches(saveRecentSearch(clean));
    }
    setSearchOpen(false);
    router.push(
      clean ? `/products?q=${encodeURIComponent(clean)}` : "/products"
    );
  };

  const navigateToProduct = (productId: number, name: string) => {
    saveRecentSearch(name);
    setSearchOpen(false);
    router.push(`/products/${productId}`);
  };

  const hasQuery = query.trim().length > 0;
  const isSearching = hasQuery && (loading || query.trim() !== settledQuery);
  const visibleResults = hasQuery ? results : [];

  return (
    <CommandDialog
      open={searchOpen}
      onOpenChange={(open) => {
        setSearchOpen(open);
        if (!open) {
          setQuery("");
          setResults([]);
          setSettledQuery("");
          setSearchError(null);
        }
      }}
      title="Tìm kiếm sản phẩm SIMMEN"
      description="Nhập tên áo polo, sơ mi, quần tây hoặc blazer để tìm nhanh"
      className="max-w-xl"
    >
      <Command shouldFilter={false}>
        <CommandInput
          value={query}
          onValueChange={(val) => {
            setQuery(val);
            if (!val.trim()) {
              setResults([]);
              setLoading(false);
              setSettledQuery("");
              setSearchError(null);
            }
          }}
          placeholder="Tìm áo Polo, Sơ mi Oxford, Quần tây Sidetab..."
        />
        <CommandList className="max-h-96">
          {!hasQuery ? (
            <>
              {recentSearches.length > 0 ? (
                <div className="p-1">
                  <div className="flex items-center justify-between px-2 py-1.5 text-xs font-medium text-muted-foreground">
                    <span>Tìm kiếm gần đây</span>
                    <button
                      type="button"
                      onClick={clearRecentSearches}
                      data-testid="search-clear-history"
                      className="inline-flex items-center gap-1 rounded px-1.5 py-0.5 text-[11px] font-medium text-[var(--sm-muted)] transition-colors hover:text-[var(--sm-gold)]"
                    >
                      <Trash2 className="size-3" />
                      Xóa lịch sử
                    </button>
                  </div>
                  <CommandGroup>
                    {recentSearches.map((term) => (
                      <CommandItem
                        key={term}
                        value={`recent-${term}`}
                        onSelect={() => navigateToSearch(term)}
                      >
                        <Clock className="size-4 text-[var(--sm-muted)]" />
                        <span>{term}</span>
                      </CommandItem>
                    ))}
                  </CommandGroup>
                </div>
              ) : null}
              <CommandGroup heading="Gợi ý nổi bật">
                {QUICK_TAGS.map((tag) => (
                  <CommandItem
                    key={tag}
                    value={`tag-${tag}`}
                    onSelect={() => navigateToSearch(tag)}
                  >
                    <Tag className="size-4 text-[var(--sm-gold)]" />
                    <span>{tag}</span>
                  </CommandItem>
                ))}
              </CommandGroup>
            </>
          ) : isSearching ? (
            <div className="py-8 text-center text-sm text-[var(--sm-muted)]">
              Đang tìm kiếm tinh hoa SIMMEN...
            </div>
          ) : searchError ? (
            <div
              role="alert"
              className="px-4 py-8 text-center text-sm text-destructive"
            >
              {searchError}
            </div>
          ) : visibleResults.length === 0 ? (
            <CommandEmpty>
              Không tìm thấy sản phẩm khớp với &ldquo;{query.trim()}&rdquo;.
            </CommandEmpty>
          ) : (
            <CommandGroup heading="Sản phẩm gợi ý">
              {visibleResults.map((item) => (
                <CommandItem
                  key={item.productId}
                  value={`prod-${item.productId}`}
                  onSelect={() =>
                    navigateToProduct(item.productId, item.productName)
                  }
                  className="flex items-center gap-3 py-2"
                >
                  <div className="relative size-11 shrink-0 overflow-hidden rounded-md border border-[var(--sm-border)] bg-muted">
                    <SimmenImage
                      src={item.image}
                      alt={item.productName}
                      fill
                      sizes="44px"
                      className="object-cover"
                    />
                  </div>
                  <div className="min-w-0 flex-1">
                    <p className="truncate text-sm font-medium text-foreground">
                      {item.productName}
                    </p>
                    <p className="truncate text-xs text-[var(--sm-muted)]">
                      {item.categoryName}
                    </p>
                  </div>
                  <span className="sm-price text-sm font-semibold">
                    {formatVnd(item.price)}
                  </span>
                </CommandItem>
              ))}
            </CommandGroup>
          )}

          {hasQuery ? (
            <>
              <CommandSeparator />
              <CommandGroup>
                <CommandItem
                  value={`view-all-${query}`}
                  onSelect={() => navigateToSearch(query)}
                  className="justify-between text-[var(--sm-gold)]"
                >
                  <span className="inline-flex items-center gap-2 font-medium">
                    <Search className="size-4" />
                    Xem tất cả kết quả cho &ldquo;{query.trim()}&rdquo;
                  </span>
                  <ChevronRight className="size-4" strokeWidth={1.6} />
                </CommandItem>
              </CommandGroup>
            </>
          ) : null}
        </CommandList>
      </Command>
    </CommandDialog>
  );
}
