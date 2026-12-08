"use client";

import { useState, type FormEvent } from "react";
import Link from "next/link";
import { AlertCircle, CheckCircle2, Loader2, MailCheck } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import type { ApiResponse } from "@/types/api";

export function ForgotPasswordForm() {
  const [email, setEmail] = useState("");
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (submitting) return;

    const cleanEmail = email.trim();
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(cleanEmail)) {
      setErrorMsg("Vui lòng nhập đúng định dạng Email đã đăng ký.");
      return;
    }

    setSubmitting(true);
    setErrorMsg(null);
    setSuccessMsg(null);

    try {
      const res = await apiFetch<ApiResponse<null>>(
        "/api/v1/auth/forgot-password",
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ email: cleanEmail }),
        }
      );
      setSuccessMsg(
        res.message ||
          "Nếu email tồn tại trong hệ thống, hướng dẫn đặt lại mật khẩu đã được gửi."
      );
    } catch (err) {
      if (err instanceof ApiClientError) {
        setErrorMsg(err.message);
      } else {
        setErrorMsg("Không thể gửi yêu cầu lúc này. Vui lòng thử lại sau.");
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-5" noValidate>
      {successMsg ? (
        <div
          role="status"
          className="flex items-start gap-3 rounded-2xl border border-emerald-500/30 bg-emerald-500/10 p-4 text-sm text-emerald-700 dark:text-emerald-300"
        >
          <MailCheck className="mt-0.5 size-5 shrink-0" />
          <div className="space-y-1">
            <p className="font-semibold">Đã ghi nhận yêu cầu khôi phục</p>
            <p className="leading-relaxed">{successMsg}</p>
          </div>
        </div>
      ) : null}

      {errorMsg ? (
        <div
          role="alert"
          className="flex items-start gap-2.5 rounded-2xl border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive"
        >
          <AlertCircle className="mt-0.5 size-4 shrink-0" />
          <span>{errorMsg}</span>
        </div>
      ) : null}

      <div className="space-y-1.5">
        <label
          htmlFor="forgot-email"
          className="block text-xs font-semibold tracking-wider text-foreground uppercase"
        >
          Email tài khoản
        </label>
        <Input
          id="forgot-email"
          type="email"
          autoComplete="email"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          placeholder="nhapemail@simmen.vn"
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
            Đang gửi liên kết...
          </>
        ) : (
          "Gửi hướng dẫn đặt lại mật khẩu"
        )}
      </Button>

      {successMsg ? (
        <div className="flex items-center justify-center gap-2 text-xs text-[var(--sm-muted)]">
          <CheckCircle2 className="size-3.5 text-[var(--sm-gold)]" />
          Kiểm tra cả hộp thư Spam / Quảng cáo nếu chưa thấy email trong 2 phút.
        </div>
      ) : null}

      <div className="border-t border-[var(--sm-border)] pt-4 text-center text-sm text-[var(--sm-muted)]">
        Đã nhớ mật khẩu?{" "}
        <Link
          href="/login"
          className="font-semibold text-[var(--sm-gold)] hover:underline"
        >
          Quay lại đăng nhập
        </Link>
      </div>
    </form>
  );
}
