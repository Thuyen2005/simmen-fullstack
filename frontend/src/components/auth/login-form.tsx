"use client";

import { useState, type FormEvent } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import {
  AlertCircle,
  CheckCircle2,
  Eye,
  EyeOff,
  Loader2,
  LogOut,
  RefreshCw,
  ShieldAlert,
} from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { useStorefront } from "@/components/providers/storefront-provider";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { sanitizeNextPath } from "@/lib/safe-redirect";
import { useMounted } from "@/lib/use-mounted";
import type { ApiResponse, AuthMeResponse } from "@/types/api";

export function LoginForm() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const mounted = useMounted();
  const { auth, logout, onAuthSuccess } = useStorefront();

  const nextPath = sanitizeNextPath(searchParams.get("next"), "/");
  const registeredFlag = searchParams.get("registered") === "1";
  const resetFlag = searchParams.get("reset") === "1";
  const errorParam = (searchParams.get("error") || "").trim().toLowerCase();
  const sessionBanner =
    errorParam === "locked" || errorParam === "account_locked"
      ? "Tài khoản của bạn đã bị khóa bởi quản trị viên. Vui lòng liên hệ SIMMEN để được hỗ trợ."
      : errorParam === "expired" || errorParam === "session_expired"
        ? "Phiên đăng nhập đã hết hạn hoặc tài khoản vừa đăng nhập trên thiết bị khác. Vui lòng đăng nhập lại."
        : null;

  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [captcha, setCaptcha] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [forceCaptcha, setForceCaptcha] = useState(false);
  const [captchaSeed, setCaptchaSeed] = useState(1);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [submitting, setSubmitting] = useState(false);

  const showCaptcha = forceCaptcha || (mounted && Boolean(auth?.captchaRequired));
  const isAuthenticated = mounted && Boolean(auth?.authenticated && auth.user);

  const refreshCaptcha = () => {
    setCaptchaSeed((prev) => prev + 1);
    setCaptcha("");
  };

  async function handleSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (submitting) return;

    const cleanUsername = username.trim();
    const localErrors: Record<string, string> = {};
    if (!cleanUsername) {
      localErrors.username = "Vui lòng nhập tên đăng nhập hoặc email.";
    }
    if (!password) {
      localErrors.password = "Vui lòng nhập mật khẩu.";
    }
    if (showCaptcha && !captcha.trim()) {
      localErrors.captcha = "Vui lòng nhập mã xác nhận hiển thị bên cạnh.";
    }
    if (Object.keys(localErrors).length > 0) {
      setFieldErrors(localErrors);
      setErrorMsg("Vui lòng kiểm tra lại thông tin đăng nhập.");
      return;
    }

    setSubmitting(true);
    setErrorMsg(null);
    setFieldErrors({});

    try {
      const res = await apiFetch<ApiResponse<AuthMeResponse>>(
        "/api/v1/auth/login",
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            username: cleanUsername,
            password,
            captcha: showCaptcha ? captcha.trim() : undefined,
          }),
        }
      );

      await onAuthSuccess(res.data);
      toast.success(
        `Chào mừng ${res.data.user?.fullName || cleanUsername} quay trở lại SIMMEN.`
      );
      router.push(nextPath);
    } catch (err) {
      if (err instanceof ApiClientError) {
        setErrorMsg(err.message);
        if (err.fieldErrors) {
          setFieldErrors(err.fieldErrors);
        }
        if (err.problem?.captchaRequired) {
          setForceCaptcha(true);
          refreshCaptcha();
        }
      } else {
        setErrorMsg("Không thể kết nối máy chủ. Vui lòng thử lại sau.");
      }
    } finally {
      setSubmitting(false);
    }
  }

  if (isAuthenticated && auth?.user) {
    return (
      <div className="space-y-6 rounded-2xl border border-[var(--sm-border)] bg-background/60 p-6">
        <div className="flex items-start gap-3">
          <CheckCircle2 className="mt-0.5 size-5 shrink-0 text-[var(--sm-gold)]" />
          <div>
            <h2 className="text-base font-semibold text-foreground">
              Bạn đã đăng nhập với tên {auth.user.fullName}
            </h2>
            <p className="mt-1 text-sm text-[var(--sm-muted)]">
              Tài khoản <span className="font-medium">@{auth.user.username}</span>{" "}
              • Hạng <span className="font-medium text-[var(--sm-gold)]">{auth.user.loyaltyTier}</span>{" "}
              ({auth.user.loyaltyPoints.toLocaleString("vi-VN")} điểm)
            </p>
          </div>
        </div>

        <div className="flex flex-wrap gap-3">
          <Link
            href={nextPath}
            className="inline-flex h-10 items-center justify-center rounded-full bg-[var(--sm-obsidian)] px-5 text-sm font-medium text-[#faf9f6] transition-opacity hover:opacity-90 dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
          >
            {nextPath !== "/" ? "Tiếp tục trang trước" : "Khám phá bộ sưu tập"}
          </Link>
          <Link
            href="/cart"
            className="inline-flex h-10 items-center justify-center rounded-full border border-[var(--sm-border)] px-5 text-sm font-medium text-foreground transition-colors hover:border-[var(--sm-gold)]"
          >
            Xem giỏ hàng ({auth.cartItemCount})
          </Link>
          <Button
            type="button"
            variant="outline"
            onClick={() => void logout()}
            className="h-10 rounded-full px-5"
          >
            <LogOut className="size-4" />
            Đăng xuất
          </Button>
        </div>
      </div>
    );
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-5" noValidate>
      {registeredFlag ? (
        <div
          role="status"
          className="flex items-start gap-2.5 rounded-2xl border border-emerald-500/30 bg-emerald-500/10 px-4 py-3 text-sm text-emerald-700 dark:text-emerald-300"
        >
          <CheckCircle2 className="mt-0.5 size-4 shrink-0" />
          <span>
            Đăng ký tài khoản thành công! Vui lòng đăng nhập để bắt đầu mua sắm.
          </span>
        </div>
      ) : null}

      {resetFlag ? (
        <div
          role="status"
          className="flex items-start gap-2.5 rounded-2xl border border-emerald-500/30 bg-emerald-500/10 px-4 py-3 text-sm text-emerald-700 dark:text-emerald-300"
        >
          <CheckCircle2 className="mt-0.5 size-4 shrink-0" />
          <span>
            Mật khẩu đã được cập nhật. Bạn có thể đăng nhập bằng mật khẩu mới ngay.
          </span>
        </div>
      ) : null}

      {sessionBanner && !errorMsg ? (
        <div
          role="alert"
          data-testid="login-session-banner"
          className="flex items-start gap-2.5 rounded-2xl border border-amber-500/35 bg-amber-500/10 px-4 py-3 text-sm text-amber-800 dark:text-amber-300"
        >
          <ShieldAlert className="mt-0.5 size-4 shrink-0" />
          <span>{sessionBanner}</span>
        </div>
      ) : null}

      {errorMsg ? (
        <div
          role="alert"
          data-testid="login-error"
          className="flex items-start gap-2.5 rounded-2xl border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive"
        >
          <AlertCircle className="mt-0.5 size-4 shrink-0" />
          <span>{errorMsg}</span>
        </div>
      ) : null}

      <div className="space-y-1.5">
        <label
          htmlFor="login-username"
          className="block text-xs font-semibold tracking-wider text-foreground uppercase"
        >
          Tên đăng nhập hoặc Email
        </label>
        <Input
          id="login-username"
          name="username"
          type="text"
          autoComplete="username"
          value={username}
          onChange={(e) => setUsername(e.target.value)}
          placeholder="Ví dụ: thuyen hoặc thuyen@simmen.vn"
          aria-invalid={Boolean(fieldErrors.username)}
          className="h-11 rounded-xl"
        />
        {fieldErrors.username ? (
          <p className="text-xs text-destructive">{fieldErrors.username}</p>
        ) : null}
      </div>

      <div className="space-y-1.5">
        <div className="flex items-center justify-between">
          <label
            htmlFor="login-password"
            className="block text-xs font-semibold tracking-wider text-foreground uppercase"
          >
            Mật khẩu
          </label>
          <Link
            href="/forgot-password"
            className="text-xs font-medium text-[var(--sm-gold)] hover:underline"
          >
            Quên mật khẩu?
          </Link>
        </div>
        <div className="relative">
          <Input
            id="login-password"
            name="password"
            type={showPassword ? "text" : "password"}
            autoComplete="current-password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            placeholder="Nhập mật khẩu của bạn"
            aria-invalid={Boolean(fieldErrors.password)}
            className="h-11 rounded-xl pr-11"
          />
          <button
            type="button"
            onClick={() => setShowPassword((prev) => !prev)}
            aria-label={showPassword ? "Ẩn mật khẩu" : "Hiện mật khẩu"}
            className="absolute inset-y-0 right-0 flex w-11 items-center justify-center text-[var(--sm-muted)] hover:text-foreground"
          >
            {showPassword ? (
              <EyeOff className="size-4" />
            ) : (
              <Eye className="size-4" />
            )}
          </button>
        </div>
        {fieldErrors.password ? (
          <p className="text-xs text-destructive">{fieldErrors.password}</p>
        ) : null}
      </div>

      {showCaptcha ? (
        <div
          data-testid="login-captcha-box"
          className="space-y-2.5 rounded-2xl border border-[var(--sm-border)] bg-background/70 p-4"
        >
          <div className="flex items-center gap-2 text-xs font-semibold text-foreground">
            <ShieldAlert className="size-4 text-[var(--sm-gold)]" />
            <span>Xác thực bảo mật (CAPTCHA)</span>
          </div>
          <div className="flex flex-wrap items-center gap-3">
            {/* eslint-disable-next-line @next/next/no-img-element */}
            <img
              src={`/captcha/image?t=${captchaSeed}`}
              alt="Mã xác nhận bảo mật"
              className="h-11 w-36 rounded-lg border border-[var(--sm-border)] bg-white object-contain"
            />
            <Button
              type="button"
              variant="outline"
              size="sm"
              onClick={refreshCaptcha}
              className="h-9 rounded-full"
            >
              <RefreshCw className="size-3.5" />
              Đổi mã
            </Button>
          </div>
          <Input
            id="login-captcha"
            name="captcha"
            type="text"
            value={captcha}
            onChange={(e) => setCaptcha(e.target.value)}
            placeholder="Nhập ký tự hiển thị trong ảnh"
            aria-invalid={Boolean(fieldErrors.captcha)}
            className="h-10 rounded-xl"
          />
          {fieldErrors.captcha ? (
            <p className="text-xs text-destructive">{fieldErrors.captcha}</p>
          ) : null}
        </div>
      ) : null}

      <Button
        type="submit"
        disabled={submitting}
        data-testid="login-submit"
        className="h-11 w-full rounded-full bg-[var(--sm-obsidian)] text-sm font-medium text-[#faf9f6] hover:bg-[var(--sm-obsidian)]/90 dark:bg-[var(--sm-gold)] dark:text-[#0b0d11] dark:hover:bg-[var(--sm-gold)]/90"
      >
        {submitting ? (
          <>
            <Loader2 className="size-4 animate-spin" />
            Đang xác thực...
          </>
        ) : (
          "Đăng nhập vào SIMMEN"
        )}
      </Button>

      <div className="border-t border-[var(--sm-border)] pt-4 text-center text-sm text-[var(--sm-muted)]">
        Chưa có tài khoản SIMMEN?{" "}
        <Link
          href={
            nextPath !== "/"
              ? `/register?next=${encodeURIComponent(nextPath)}`
              : "/register"
          }
          className="font-semibold text-[var(--sm-gold)] hover:underline"
        >
          Đăng ký thành viên mới
        </Link>
      </div>
    </form>
  );
}
