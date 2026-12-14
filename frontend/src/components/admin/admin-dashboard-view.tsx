"use client";

import { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import { motion, useReducedMotion } from "motion/react";
import {
  AlertCircle,
  AlertTriangle,
  ChevronRight,
  BellRing,
  Download,
  Package,
  RefreshCw,
  ShoppingBag,
  TrendingUp,
  Users,
} from "lucide-react";
import {
  Area,
  AreaChart,
  CartesianGrid,
  Cell,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { Button } from "@/components/ui/button";
import { NumberTicker } from "@/components/motion/number-ticker";
import { SM_SPRING } from "@/components/motion/motion-config";
import { useStorefront } from "@/components/providers/storefront-provider";
import { SimmenImage } from "@/components/shared/simmen-image";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { formatVnd } from "@/lib/format";
import { useMounted } from "@/lib/use-mounted";
import { cn } from "@/lib/utils";
import type { AdminDashboardDto, AdminRange } from "@/types/admin";
import type { ApiResponse } from "@/types/api";

const RANGE_OPTIONS: { value: AdminRange; label: string }[] = [
  { value: "7d", label: "7 ngày" },
  { value: "30d", label: "30 ngày" },
  { value: "12m", label: "12 tháng" },
];

const ORDER_STATUS_COLORS = [
  "var(--sm-gold)",
  "#5b7a9d",
  "#2f7d57",
  "var(--sm-crimson)",
];

function formatCompactVnd(value: number): string {
  if (value >= 1_000_000) {
    return `${(value / 1_000_000).toFixed(1).replace(/\.0$/, "")}M`;
  }
  if (value >= 1_000) {
    return `${Math.round(value / 1_000)}K`;
  }
  return String(value);
}

function formatOrderTime(raw: string): string {
  try {
    return new Intl.DateTimeFormat("vi-VN", {
      day: "2-digit",
      month: "2-digit",
      hour: "2-digit",
      minute: "2-digit",
    }).format(new Date(raw));
  } catch {
    return raw;
  }
}

export function AdminDashboardView() {
  const mounted = useMounted();
  const prefersReduced = useReducedMotion();
  const { auth } = useStorefront();
  const isAdmin = Boolean(auth?.authenticated && auth.user?.roleName === "ADMIN");

  const [range, setRange] = useState<AdminRange>("30d");
  const [data, setData] = useState<AdminDashboardDto | null>(null);
  const [loadedRange, setLoadedRange] = useState<AdminRange | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const loading = !mounted || !isAdmin || loadedRange !== range;

  const reloadDashboard = useCallback(async (targetRange: AdminRange) => {
    setErrorMsg(null);
    try {
      const res = await apiFetch<ApiResponse<AdminDashboardDto>>(
        `/api/v1/admin/dashboard?range=${targetRange}`,
        { method: "GET", cache: "no-store" }
      );
      setData(res.data);
    } catch (err) {
      setErrorMsg(
        err instanceof ApiClientError
          ? err.message
          : "Không thể tải dữ liệu thống kê quản trị."
      );
    } finally {
      setLoadedRange(targetRange);
    }
  }, []);

  useEffect(() => {
    if (!isAdmin) return;
    let active = true;
    async function load() {
      try {
        const res = await apiFetch<ApiResponse<AdminDashboardDto>>(
          `/api/v1/admin/dashboard?range=${range}`,
          { method: "GET", cache: "no-store" }
        );
        if (!active) return;
        setData(res.data);
        setErrorMsg(null);
      } catch (err) {
        if (!active) return;
        setErrorMsg(
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải dữ liệu thống kê quản trị."
        );
      } finally {
        if (active) setLoadedRange(range);
      }
    }
    void load();
    return () => {
      active = false;
    };
  }, [isAdmin, range]);

  if (loading && !data) {
    return (
      <div className="space-y-6">
        <div className="h-24 animate-pulse rounded-3xl bg-muted" />
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          {[1, 2, 3, 4].map((i) => (
            <div key={i} className="h-32 animate-pulse rounded-3xl bg-muted" />
          ))}
        </div>
        <div className="grid gap-6 lg:grid-cols-12">
          <div className="h-80 animate-pulse rounded-3xl bg-muted lg:col-span-8" />
          <div className="h-80 animate-pulse rounded-3xl bg-muted lg:col-span-4" />
        </div>
      </div>
    );
  }

  if (errorMsg && !data) {
    return (
      <div className="rounded-3xl border border-destructive/30 bg-destructive/5 p-8 text-center">
        <AlertCircle className="mx-auto size-10 text-destructive" />
        <h1 className="mt-3 font-heading text-xl font-medium text-foreground">
          Không thể tải Dashboard
        </h1>
        <p className="mt-1 text-sm text-[var(--sm-muted)]">{errorMsg}</p>
        <Button
          type="button"
          variant="outline"
          size="sm"
          onClick={() => void reloadDashboard(range)}
          className="mt-4 rounded-full"
        >
          <RefreshCw className="size-3.5" />
          Thử lại
        </Button>
      </div>
    );
  }

  if (!data) return null;

  const statusDistribution = [
    { name: "Chờ xác nhận", value: data.pendingOrders },
    { name: "Đang giao", value: data.shippingOrders },
    { name: "Hoàn tất", value: data.completedOrders },
    { name: "Đã hủy", value: data.cancelledOrders },
  ];

  return (
    <div className="space-y-6">
      {/* Header & Range Switcher */}
      <div className="flex flex-wrap items-end justify-between gap-4 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm">
        <div>
          <p className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
            Business Intelligence
          </p>
          <h1 className="mt-1 font-heading text-2xl font-medium text-foreground sm:text-3xl">
            Tổng quan vận hành SIMMEN
          </h1>
          <p className="mt-1 text-sm text-[var(--sm-muted)]">
            Doanh thu kỳ chọn:{" "}
            <span className="sm-price font-semibold">
              {formatVnd(data.periodRevenue)}
            </span>{" "}
            ({data.periodCompletedOrders} đơn hoàn tất)
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <div className="inline-flex rounded-full border border-[var(--sm-border)] bg-background/70 p-1">
            {RANGE_OPTIONS.map((opt) => {
              const active = range === opt.value;
              return (
                <button
                  key={opt.value}
                  type="button"
                  data-testid={`admin-range-${opt.value}`}
                  onClick={() => setRange(opt.value)}
                  className={cn(
                    "relative rounded-full px-3.5 py-1.5 text-xs font-medium transition-colors",
                    active
                      ? "text-[#faf9f6] dark:text-[#0b0d11]"
                      : "text-[var(--sm-muted)] hover:text-foreground"
                  )}
                >
                  {active ? (
                    prefersReduced ? (
                      <span className="absolute inset-0 rounded-full bg-[var(--sm-obsidian)] dark:bg-[var(--sm-gold)]" />
                    ) : (
                      <motion.span
                        layoutId="sm-admin-range"
                        transition={SM_SPRING}
                        className="absolute inset-0 rounded-full bg-[var(--sm-obsidian)] dark:bg-[var(--sm-gold)]"
                      />
                    )
                  ) : null}
                  <span className="relative z-10">{opt.label}</span>
                </button>
              );
            })}
          </div>

          <a
            href="/api/v1/admin/orders/export.csv"
            data-testid="admin-export-csv"
            className="inline-flex h-9 items-center gap-1.5 rounded-full border border-[var(--sm-border)] bg-background px-4 text-xs font-medium text-foreground transition-colors hover:border-[var(--sm-gold)] hover:text-[var(--sm-gold)]"
          >
            <Download className="size-3.5 text-[var(--sm-gold)]" />
            <span>Xuất CSV</span>
          </a>
        </div>
      </div>

      {/* KPI Cards */}
      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <div className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-5 shadow-sm">
          <div className="flex items-center justify-between text-xs text-[var(--sm-muted)]">
            <span>Doanh thu hoàn tất</span>
            <TrendingUp className="size-4 text-[var(--sm-gold)]" />
          </div>
          <p className="sm-price mt-3 font-heading text-2xl font-semibold sm:text-3xl">
            <NumberTicker value={data.totalCompletedRevenue} suffix="₫" />
          </p>
          <p className="mt-1 text-xs text-[var(--sm-muted)]">
            {data.completedOrders} đơn đã giao thành công
          </p>
        </div>

        <Link
          href="/admin/orders"
          className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-5 shadow-sm transition-colors hover:border-[var(--sm-gold)]"
        >
          <div className="flex items-center justify-between text-xs text-[var(--sm-muted)]">
            <span>Tổng đơn hàng</span>
            <ShoppingBag className="size-4 text-[var(--sm-gold)]" />
          </div>
          <p className="sm-tabular mt-3 font-heading text-2xl font-semibold text-foreground sm:text-3xl">
            <NumberTicker value={data.totalOrders} />
          </p>
          <p className="mt-1 text-xs text-[var(--sm-muted)]">
            {data.pendingOrders} chờ xác nhận • {data.shippingOrders} đang giao
          </p>
        </Link>

        <Link
          href="/admin/products?lowStock=true"
          className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-5 shadow-sm transition-colors hover:border-[var(--sm-gold)]"
        >
          <div className="flex items-center justify-between text-xs text-[var(--sm-muted)]">
            <span>Cảnh báo tồn kho (≤10)</span>
            <AlertTriangle className="size-4 text-[var(--sm-crimson)]" />
          </div>
          <p className="sm-tabular mt-3 font-heading text-2xl font-semibold text-foreground sm:text-3xl">
            <NumberTicker value={data.lowStockCount} />
          </p>
          <p className="mt-1 text-xs text-[var(--sm-muted)]">
            Trên tổng {data.totalProducts} sản phẩm
          </p>
        </Link>

        <Link
          href="/admin/users"
          className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-5 shadow-sm transition-colors hover:border-[var(--sm-gold)]"
        >
          <div className="flex items-center justify-between text-xs text-[var(--sm-muted)]">
            <span>Khách hàng thành viên</span>
            <Users className="size-4 text-[var(--sm-gold)]" />
          </div>
          <p className="sm-tabular mt-3 font-heading text-2xl font-semibold text-foreground sm:text-3xl">
            <NumberTicker value={data.totalCustomers} />
          </p>
          <p className="mt-1 text-xs text-[var(--sm-muted)]">
            {data.totalReviewsCount} đánh giá ({data.hiddenReviewsCount} đã ẩn)
          </p>
        </Link>
      </div>

      {/* Pending Stock Alerts Strip */}
      <Link
        href="/admin/products#stock-alerts"
        data-testid="admin-stock-alerts-kpi"
        className={cn(
          "flex flex-wrap items-center justify-between gap-3 rounded-2xl border px-5 py-3.5 transition-colors",
          data.pendingStockAlertCount > 0
            ? "border-[var(--sm-gold)] bg-[var(--sm-gold-soft)]/50 hover:bg-[var(--sm-gold-soft)]"
            : "border-[var(--sm-border)] bg-[var(--sm-surface)] hover:border-[var(--sm-gold)]"
        )}
      >
        <div className="flex min-w-0 items-center gap-3">
          <div className="flex size-9 shrink-0 items-center justify-center rounded-xl bg-[var(--sm-gold-soft)] text-[var(--sm-gold)]">
            <BellRing className="size-4" />
          </div>
          <div className="min-w-0">
            <p className="text-sm font-medium text-foreground">
              Yêu cầu chờ báo có hàng:{" "}
              <span className="sm-tabular font-semibold text-[var(--sm-gold)]">
                {data.pendingStockAlertCount}
              </span>{" "}
              lượt đăng ký
            </p>
            <p className="text-xs text-[var(--sm-muted)]">
              {data.pendingStockAlertCount > 0
                ? "Có khách hàng đang chờ thông báo khi sản phẩm bổ sung tồn kho."
                : "Hiện chưa có yêu cầu chờ thông báo restock mới."}
            </p>
          </div>
        </div>
        <span className="inline-flex shrink-0 items-center gap-1.5 text-xs font-medium text-[var(--sm-gold)]">
          <span>Quản lý báo có hàng</span>
          <ChevronRight className="size-3.5" strokeWidth={1.6} />
        </span>
      </Link>

      {/* Charts Row */}
      <div className="grid gap-6 lg:grid-cols-12">
        <div className="min-w-0 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm lg:col-span-8">
          <div className="mb-4 flex items-center justify-between">
            <div>
              <h2 className="font-heading text-lg font-medium text-foreground">
                Biểu đồ doanh thu
              </h2>
              <p className="text-xs text-[var(--sm-muted)]">
                Thống kê đơn hoàn tất theo khung thời gian đã chọn
              </p>
            </div>
            {loading ? (
              <span className="text-xs text-[var(--sm-gold)]">Đang cập nhật...</span>
            ) : null}
          </div>

          <div className="h-72 w-full min-w-0">
            {mounted && data.revenueSeries.length > 0 ? (
              <ResponsiveContainer width="100%" height="100%">
                <AreaChart
                  data={data.revenueSeries}
                  margin={{ top: 10, right: 12, left: 0, bottom: 0 }}
                >
                  <defs>
                    <linearGradient id="smGoldFill" x1="0" y1="0" x2="0" y2="1">
                      <stop offset="5%" stopColor="#b8924a" stopOpacity={0.32} />
                      <stop offset="95%" stopColor="#b8924a" stopOpacity={0.02} />
                    </linearGradient>
                  </defs>
                  <CartesianGrid
                    strokeDasharray="3 3"
                    stroke="var(--sm-border)"
                    vertical={false}
                  />
                  <XAxis
                    dataKey="label"
                    tick={{ fontSize: 11, fill: "var(--sm-muted)" }}
                    axisLine={false}
                    tickLine={false}
                  />
                  <YAxis
                    tickFormatter={formatCompactVnd}
                    tick={{ fontSize: 11, fill: "var(--sm-muted)" }}
                    axisLine={false}
                    tickLine={false}
                    width={46}
                  />
                  <Tooltip
                    formatter={(value) => [
                      formatVnd(Number(value ?? 0)),
                      "Doanh thu",
                    ]}
                    contentStyle={{
                      borderRadius: "12px",
                      border: "1px solid var(--sm-border)",
                      backgroundColor: "var(--sm-surface)",
                      color: "var(--sm-charcoal)",
                      fontSize: "12px",
                    }}
                  />
                  <Area
                    type="monotone"
                    dataKey="revenue"
                    stroke="#b8924a"
                    strokeWidth={2}
                    fill="url(#smGoldFill)"
                  />
                </AreaChart>
              </ResponsiveContainer>
            ) : (
              <div className="flex h-full items-center justify-center rounded-2xl border border-dashed border-[var(--sm-border)] text-xs text-[var(--sm-muted)]">
                Chưa có dữ liệu doanh thu hoàn tất trong kỳ này.
              </div>
            )}
          </div>
        </div>

        <div className="min-w-0 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm lg:col-span-4">
          <h2 className="font-heading text-lg font-medium text-foreground">
            Phân bổ trạng thái đơn
          </h2>
          <p className="text-xs text-[var(--sm-muted)]">
            Tỉ lệ xử lý toàn bộ {data.totalOrders} đơn hàng
          </p>

          <div className="mt-4 h-52 w-full min-w-0">
            {mounted && data.totalOrders > 0 ? (
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie
                    data={statusDistribution}
                    dataKey="value"
                    nameKey="name"
                    cx="50%"
                    cy="50%"
                    innerRadius={52}
                    outerRadius={78}
                    paddingAngle={3}
                  >
                    {statusDistribution.map((entry, idx) => (
                      <Cell
                        key={entry.name}
                        fill={
                          ORDER_STATUS_COLORS[idx % ORDER_STATUS_COLORS.length]
                        }
                      />
                    ))}
                  </Pie>
                  <Tooltip
                    formatter={(value) => [`${Number(value ?? 0)} đơn`, "Số lượng"]}
                    contentStyle={{
                      borderRadius: "12px",
                      border: "1px solid var(--sm-border)",
                      backgroundColor: "var(--sm-surface)",
                      color: "var(--sm-charcoal)",
                      fontSize: "12px",
                    }}
                  />
                </PieChart>
              </ResponsiveContainer>
            ) : (
              <div className="flex h-full items-center justify-center rounded-2xl border border-dashed border-[var(--sm-border)] text-xs text-[var(--sm-muted)]">
                Chưa có đơn hàng.
              </div>
            )}
          </div>

          <div className="mt-3 grid grid-cols-2 gap-2 text-xs">
            {statusDistribution.map((item, idx) => (
              <div
                key={item.name}
                className="flex items-center justify-between rounded-xl border border-[var(--sm-border)] px-2.5 py-1.5"
              >
                <span className="flex items-center gap-1.5 text-[var(--sm-muted)]">
                  <span
                    className="size-2.5 rounded-full"
                    style={{
                      backgroundColor:
                        ORDER_STATUS_COLORS[idx % ORDER_STATUS_COLORS.length],
                    }}
                  />
                  {item.name}
                </span>
                <span className="sm-tabular font-semibold text-foreground">
                  {item.value}
                </span>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Low-Stock Alerts & Top Products */}
      <div className="grid gap-6 lg:grid-cols-12">
        <section className="min-w-0 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm lg:col-span-6">
          <div className="mb-4 flex items-center justify-between gap-2">
            <div>
              <h2 className="font-heading text-lg font-medium text-foreground">
                Cảnh báo tồn kho thấp
              </h2>
              <p className="text-xs text-[var(--sm-muted)]">
                Sản phẩm còn ≤ 10 sản phẩm — bấm để mở chỉnh sửa tồn kho
              </p>
            </div>
            <Link
              href="/admin/products?lowStock=true"
              className="inline-flex items-center gap-1 text-xs font-semibold text-[var(--sm-gold)] hover:underline"
            >
              Xem tất cả
              <ChevronRight className="size-3.5" strokeWidth={1.6} />
            </Link>
          </div>

          {data.lowStockProducts.length === 0 ? (
            <div className="rounded-2xl border border-dashed border-[var(--sm-border)] p-6 text-center text-xs text-[var(--sm-muted)]">
              Tất cả sản phẩm đang có tồn kho an toàn.
            </div>
          ) : (
            <div className="divide-y divide-[var(--sm-border)] rounded-2xl border border-[var(--sm-border)]">
              {data.lowStockProducts.slice(0, 6).map((p) => (
                <Link
                  key={p.productId}
                  href={`/admin/products?edit=${p.productId}`}
                  className="flex items-center justify-between gap-3 p-3 transition-colors hover:bg-muted/40"
                >
                  <div className="flex min-w-0 items-center gap-3">
                    <div className="relative size-11 shrink-0 overflow-hidden rounded-xl border border-[var(--sm-border)] bg-muted">
                      <SimmenImage
                        src={p.image}
                        alt={p.productName}
                        fill
                        sizes="44px"
                        className="object-cover"
                      />
                    </div>
                    <div className="min-w-0">
                      <p className="truncate text-sm font-medium text-foreground">
                        {p.productName}
                      </p>
                      <p className="text-xs text-[var(--sm-muted)]">
                        {p.categoryName} • {formatVnd(p.price)}
                      </p>
                    </div>
                  </div>
                  <span className="sm-tabular shrink-0 rounded-full bg-destructive/10 px-2.5 py-1 text-xs font-semibold text-[var(--sm-crimson)]">
                    Còn {p.stock}
                  </span>
                </Link>
              ))}
            </div>
          )}
        </section>

        <section className="min-w-0 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm lg:col-span-6">
          <div className="mb-4 flex items-center justify-between gap-2">
            <div>
              <h2 className="font-heading text-lg font-medium text-foreground">
                Top sản phẩm bán chạy
              </h2>
              <p className="text-xs text-[var(--sm-muted)]">
                Xếp hạng theo số lượng bán từ đơn hoàn tất
              </p>
            </div>
            <Package className="size-4 text-[var(--sm-gold)]" />
          </div>

          {data.topProducts.length === 0 ? (
            <div className="rounded-2xl border border-dashed border-[var(--sm-border)] p-6 text-center text-xs text-[var(--sm-muted)]">
              Chưa có dữ liệu sản phẩm bán chạy.
            </div>
          ) : (
            <div className="divide-y divide-[var(--sm-border)] rounded-2xl border border-[var(--sm-border)]">
              {data.topProducts.map((p, idx) => (
                <Link
                  key={p.productId}
                  href={`/admin/products?edit=${p.productId}`}
                  className="flex items-center justify-between gap-3 p-3 transition-colors hover:bg-muted/40"
                >
                  <div className="flex min-w-0 items-center gap-3">
                    <span className="sm-tabular flex size-6 shrink-0 items-center justify-center rounded-full bg-[var(--sm-gold-soft)] text-xs font-bold text-[var(--sm-gold)]">
                      {idx + 1}
                    </span>
                    <div className="relative size-11 shrink-0 overflow-hidden rounded-xl border border-[var(--sm-border)] bg-muted">
                      <SimmenImage
                        src={p.image}
                        alt={p.productName}
                        fill
                        sizes="44px"
                        className="object-cover"
                      />
                    </div>
                    <div className="min-w-0">
                      <p className="truncate text-sm font-medium text-foreground">
                        {p.productName}
                      </p>
                      <p className="sm-tabular text-xs text-[var(--sm-muted)]">
                        Đã bán {p.totalSold} sản phẩm
                      </p>
                    </div>
                  </div>
                  <span className="sm-price shrink-0 text-sm font-semibold">
                    {formatVnd(p.totalRevenue)}
                  </span>
                </Link>
              ))}
            </div>
          )}
        </section>
      </div>

      {/* Urgent Orders Table */}
      <section className="rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm">
        <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 className="font-heading text-lg font-medium text-foreground">
              Đơn hàng mới nhất cần theo dõi
            </h2>
            <p className="text-xs text-[var(--sm-muted)]">
              Bấm vào đơn để mở chi tiết &amp; cập nhật trạng thái giao hàng
            </p>
          </div>
          <Link
            href="/admin/orders"
            className="inline-flex items-center gap-1 text-xs font-semibold text-[var(--sm-gold)] hover:underline"
          >
            Quản lý toàn bộ đơn hàng
            <ChevronRight className="size-3.5" strokeWidth={1.6} />
          </Link>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full min-w-[640px] text-left text-sm">
            <thead>
              <tr className="border-b border-[var(--sm-border)] text-xs text-[var(--sm-muted)]">
                <th className="py-3 pr-4 font-medium">Mã đơn</th>
                <th className="py-3 pr-4 font-medium">Người nhận</th>
                <th className="py-3 pr-4 font-medium">Thời gian</th>
                <th className="py-3 pr-4 font-medium">Thanh toán</th>
                <th className="py-3 pr-4 font-medium">Trạng thái</th>
                <th className="py-3 text-right font-medium">Tổng tiền</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[var(--sm-border)]">
              {data.urgentOrders.map((order) => (
                <tr
                  key={order.orderId}
                  className="transition-colors hover:bg-muted/40"
                >
                  <td className="py-3 pr-4 font-semibold">
                    <Link
                      href={`/admin/orders?orderId=${order.orderId}`}
                      className="text-[var(--sm-gold)] hover:underline"
                    >
                      #{order.orderId}
                    </Link>
                  </td>
                  <td className="py-3 pr-4">
                    <p className="font-medium text-foreground">
                      {order.receiverName}
                    </p>
                    <p className="text-xs text-[var(--sm-muted)]">
                      {order.receiverPhone}
                    </p>
                  </td>
                  <td className="py-3 pr-4 text-xs text-[var(--sm-muted)]">
                    {formatOrderTime(order.orderDate)}
                  </td>
                  <td className="py-3 pr-4 text-xs">
                    <span className="font-medium text-foreground">
                      {order.paymentMethod}
                    </span>
                    <span className="block text-[11px] text-[var(--sm-muted)]">
                      {order.paymentStatusLabel}
                    </span>
                  </td>
                  <td className="py-3 pr-4">
                    <span
                      className={cn(
                        "inline-flex rounded-full px-2.5 py-0.5 text-[11px] font-medium",
                        order.status === 0
                          ? "bg-[var(--sm-gold-soft)] text-[var(--sm-gold)]"
                          : order.status === 1
                          ? "bg-sky-500/10 text-sky-600 dark:text-sky-400"
                          : order.status === 2
                          ? "bg-emerald-500/10 text-emerald-600 dark:text-emerald-400"
                          : "bg-destructive/10 text-[var(--sm-crimson)]"
                      )}
                    >
                      {order.statusLabel}
                    </span>
                  </td>
                  <td className="sm-price py-3 text-right font-semibold">
                    {formatVnd(order.totalAmount)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
}
