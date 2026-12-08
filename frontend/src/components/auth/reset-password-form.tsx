"use client";

import { useState, type FormEvent } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { AlertCircle, Eye, EyeOff, KeyRound, Loader2 } from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import type { ApiResponse } from "@/types/api";

export function ResetPasswordForm() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const initialToken = searchParams.get("token") || "";

  const [token, setToken] = useState(initialToken);
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (submitting) return;

    if (!token.trim()) {
      setErrorMsg(
        "Thiếu mã xác thực đặt lại mật khẩu. Vui lòng mở lại liên kết trong email của bạn."
      );
      return;
    }
    if (newPassword.length < 6 || newPassword.length > 64) {
      setErrorMsg("Mật khẩu mới phải từ 6 đến 64 ký tự.");
      return;
    }
    if (confirmPassword !== newPassword) {
      setErrorMsg("Xác nhận mật khẩu không khớp.");
      return;
    }

    setSubmitting(true);
    setErrorMsg(null);

    try {
      await apiFetch<ApiResponse<null>>("/api/v1/auth/reset-password", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          token: token.trim(),
          newPassword,
          confirmPassword,
        }),
      });
      toast.success("Đặt lại mật khẩu thành công.");
      router.push("/login?reset=1");
    } catch (err) {
      if (err instanceof ApiClientError) {
        setErrorMsg(err.message);
      } else {
        setErrorMsg("Không thể đặt lại mật khẩu lúc này. Vui lòng thử lại sau.");
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-5" noValidate>
      {errorMsg ? (
        <div
          role="alert"
          className="flex items-start gap-2.5 rounded-2xl border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive"
        >
          <AlertCircle className="mt-0.5 size-4 shrink-0" />
          <span>{errorMsg}</span>
        </div>
      ) : null}

      {!initialToken ? (
        <div className="space-y-1.5">
          <label
            htmlFor="reset-token"
            className="block text-xs font-semibold tracking-wider text-foreground uppercase"
          >
            Mã khôi phục (Token)
          </label>
          <div className="relative">
            <Input
              id="reset-token"
              value={token}
              onChange={(e) => setToken(e.target.value)}
              placeholder="Dán mã token từ email khôi phục"
              className="h-11 rounded-xl pl-10"
            />
            <KeyRound className="pointer-events-none absolute top-1/2 left-3.5 size-4 -translate-y-1/2 text-[var(--sm-muted)]" />
          </div>
        </div>
      ) : null}

      <div className="space-y-1.5">
        <label
          htmlFor="reset-password"
          className="block text-xs font-semibold tracking-wider text-foreground uppercase"
        >
          Mật khẩu mới
        </label>
        <div className="relative">
          <Input
            id="reset-password"
            type={showPassword ? "text" : "password"}
            value={newPassword}
            onChange={(e) => setNewPassword(e.target.value)}
            placeholder="Từ 6 đến 64 ký tự"
            autoComplete="new-password"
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
      </div>

      <div className="space-y-1.5">
        <label
          htmlFor="reset-confirm"
          className="block text-xs font-semibold tracking-wider text-foreground uppercase"
        >
          Xác nhận mật khẩu mới
        </label>
        <Input
          id="reset-confirm"
          type={showPassword ? "text" : "password"}
          value={confirmPassword}
          onChange={(e) => setConfirmPassword(e.target.value)}
          placeholder="Nhập lại mật khẩu mới"
          autoComplete="new-password"
          className="h-11 rounded-xl"
        />
      </div>

      <Button
        type="submit"
        disabled={submitting}
        className="h-11 w-full rounded-full bg-[var(--sm-obsidian)] text-sm font-medium text-[#faf9f6] hover:bg-[var(--sm-obsidian)]/90 dark:bg-[var(--sm-gold)] dark:text-[#0b0d11] dark:hover:bg-[var(--sm-gold)]/90"
      >
        {submitting ? (
          <>
            <Loader2 className="size-4 animate-spin" />
            Đang cập nhật mật khẩu...
          </>
        ) : (
          "Xác nhận mật khẩu mới"
        )}
      </Button>

      <div className="border-t border-[var(--sm-border)] pt-4 text-center text-sm text-[var(--sm-muted)]">
        Liên kết đã hết hạn?{" "}
        <Link
          href="/forgot-password"
          className="font-semibold text-[var(--sm-gold)] hover:underline"
        >
          Yêu cầu liên kết mới
        </Link>
      </div>
    </form>
  );
}
