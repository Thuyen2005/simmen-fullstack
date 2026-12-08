"use client";

import { useState, type FormEvent } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { AlertCircle, Eye, EyeOff, Loader2 } from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { sanitizeNextPath } from "@/lib/safe-redirect";
import type { ApiResponse } from "@/types/api";

function getPasswordStrength(value: string): {
  label: string;
  score: number;
  barClass: string;
} {
  if (!value) {
    return { label: "Chưa nhập", score: 0, barClass: "bg-muted" };
  }
  let score = 0;
  if (value.length >= 6) score++;
  if (value.length >= 10) score++;
  if (/[A-Z]/.test(value) && /[a-z]/.test(value)) score++;
  if (/\d/.test(value) && /[^a-zA-Z0-9]/.test(value)) score++;

  if (score <= 1) {
    return { label: "Yếu (tối thiểu 6 ký tự)", score: 1, barClass: "bg-destructive" };
  }
  if (score === 2) {
    return { label: "Trung bình", score: 2, barClass: "bg-amber-500" };
  }
  return { label: "Mạnh", score: 3, barClass: "bg-emerald-500" };
}

export function RegisterForm() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const nextPath = sanitizeNextPath(searchParams.get("next"), "/");

  const [fullName, setFullName] = useState("");
  const [username, setUsername] = useState("");
  const [email, setEmail] = useState("");
  const [phone, setPhone] = useState("");
  const [address, setAddress] = useState("");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [submitting, setSubmitting] = useState(false);

  const strength = getPasswordStrength(password);

  async function handleSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (submitting) return;

    const errs: Record<string, string> = {};
    if (!fullName.trim()) errs.fullName = "Vui lòng nhập họ và tên.";
    if (!/^[a-zA-Z0-9_]{3,50}$/.test(username.trim())) {
      errs.username =
        "Tên đăng nhập chỉ gồm chữ, số, dấu gạch dưới (3–50 ký tự).";
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
      errs.email = "Định dạng Email không hợp lệ.";
    }
    if (phone.trim() && !/^0\d{8,10}$/.test(phone.trim())) {
      errs.phone = "Số điện thoại phải bắt đầu bằng 0 và gồm 9–11 chữ số.";
    }
    if (password.length < 6 || password.length > 64) {
      errs.password = "Mật khẩu phải từ 6 đến 64 ký tự.";
    }
    if (confirmPassword !== password) {
      errs.confirmPassword = "Mật khẩu xác nhận không khớp.";
    }

    if (Object.keys(errs).length > 0) {
      setFieldErrors(errs);
      setErrorMsg("Vui lòng hoàn thiện các trường thông tin được đánh dấu.");
      return;
    }

    setSubmitting(true);
    setErrorMsg(null);
    setFieldErrors({});

    try {
      await apiFetch<ApiResponse<unknown>>("/api/v1/auth/register", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          fullName: fullName.trim(),
          username: username.trim(),
          email: email.trim(),
          phone: phone.trim(),
          address: address.trim(),
          password,
          confirmPassword,
        }),
      });

      toast.success("Đăng ký tài khoản SIMMEN thành công!");
      const loginUrl =
        nextPath !== "/"
          ? `/login?registered=1&next=${encodeURIComponent(nextPath)}`
          : "/login?registered=1";
      router.push(loginUrl);
    } catch (err) {
      if (err instanceof ApiClientError) {
        setErrorMsg(err.message);
        if (err.fieldErrors) setFieldErrors(err.fieldErrors);
      } else {
        setErrorMsg("Không thể đăng ký lúc này. Vui lòng thử lại sau.");
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-4" noValidate>
      {errorMsg ? (
        <div
          role="alert"
          className="flex items-start gap-2.5 rounded-2xl border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive"
        >
          <AlertCircle className="mt-0.5 size-4 shrink-0" />
          <span>{errorMsg}</span>
        </div>
      ) : null}

      <div className="grid gap-4 sm:grid-cols-2">
        <div className="space-y-1.5">
          <label
            htmlFor="reg-fullname"
            className="block text-xs font-semibold tracking-wider text-foreground uppercase"
          >
            Họ và tên *
          </label>
          <Input
            id="reg-fullname"
            value={fullName}
            onChange={(e) => setFullName(e.target.value)}
            placeholder="Nguyễn Minh Khang"
            aria-invalid={Boolean(fieldErrors.fullName)}
            className="h-11 rounded-xl"
          />
          {fieldErrors.fullName ? (
            <p className="text-xs text-destructive">{fieldErrors.fullName}</p>
          ) : null}
        </div>

        <div className="space-y-1.5">
          <label
            htmlFor="reg-username"
            className="block text-xs font-semibold tracking-wider text-foreground uppercase"
          >
            Tên đăng nhập *
          </label>
          <Input
            id="reg-username"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            placeholder="minhkhang_99"
            autoComplete="username"
            aria-invalid={Boolean(fieldErrors.username)}
            className="h-11 rounded-xl"
          />
          {fieldErrors.username ? (
            <p className="text-xs text-destructive">{fieldErrors.username}</p>
          ) : null}
        </div>
      </div>

      <div className="grid gap-4 sm:grid-cols-2">
        <div className="space-y-1.5">
          <label
            htmlFor="reg-email"
            className="block text-xs font-semibold tracking-wider text-foreground uppercase"
          >
            Email *
          </label>
          <Input
            id="reg-email"
            type="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="khang@example.com"
            autoComplete="email"
            aria-invalid={Boolean(fieldErrors.email)}
            className="h-11 rounded-xl"
          />
          {fieldErrors.email ? (
            <p className="text-xs text-destructive">{fieldErrors.email}</p>
          ) : null}
        </div>

        <div className="space-y-1.5">
          <label
            htmlFor="reg-phone"
            className="block text-xs font-semibold tracking-wider text-foreground uppercase"
          >
            Số điện thoại
          </label>
          <Input
            id="reg-phone"
            type="tel"
            value={phone}
            onChange={(e) => setPhone(e.target.value)}
            placeholder="0901234567"
            autoComplete="tel"
            aria-invalid={Boolean(fieldErrors.phone)}
            className="h-11 rounded-xl"
          />
          {fieldErrors.phone ? (
            <p className="text-xs text-destructive">{fieldErrors.phone}</p>
          ) : null}
        </div>
      </div>

      <div className="space-y-1.5">
        <label
          htmlFor="reg-address"
          className="block text-xs font-semibold tracking-wider text-foreground uppercase"
        >
          Địa chỉ nhận hàng mặc định
        </label>
        <Input
          id="reg-address"
          value={address}
          onChange={(e) => setAddress(e.target.value)}
          placeholder="Số nhà, tên đường, phường/xã, quận/huyện, tỉnh/thành phố"
          className="h-11 rounded-xl"
        />
      </div>

      <div className="grid gap-4 sm:grid-cols-2">
        <div className="space-y-1.5">
          <label
            htmlFor="reg-password"
            className="block text-xs font-semibold tracking-wider text-foreground uppercase"
          >
            Mật khẩu *
          </label>
          <div className="relative">
            <Input
              id="reg-password"
              type={showPassword ? "text" : "password"}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Tối thiểu 6 ký tự"
              autoComplete="new-password"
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
          {password ? (
            <div className="space-y-1 pt-0.5">
              <div className="grid grid-cols-3 gap-1">
                {[1, 2, 3].map((step) => (
                  <span
                    key={step}
                    className={`h-1 rounded-full ${
                      strength.score >= step ? strength.barClass : "bg-muted"
                    }`}
                  />
                ))}
              </div>
              <p className="text-[11px] text-[var(--sm-muted)]">
                Độ mạnh: {strength.label}
              </p>
            </div>
          ) : null}
          {fieldErrors.password ? (
            <p className="text-xs text-destructive">{fieldErrors.password}</p>
          ) : null}
        </div>

        <div className="space-y-1.5">
          <label
            htmlFor="reg-confirm"
            className="block text-xs font-semibold tracking-wider text-foreground uppercase"
          >
            Xác nhận mật khẩu *
          </label>
          <Input
            id="reg-confirm"
            type={showPassword ? "text" : "password"}
            value={confirmPassword}
            onChange={(e) => setConfirmPassword(e.target.value)}
            placeholder="Nhập lại mật khẩu"
            autoComplete="new-password"
            aria-invalid={Boolean(fieldErrors.confirmPassword)}
            className="h-11 rounded-xl"
          />
          {fieldErrors.confirmPassword ? (
            <p className="text-xs text-destructive">
              {fieldErrors.confirmPassword}
            </p>
          ) : null}
        </div>
      </div>

      <Button
        type="submit"
        disabled={submitting}
        className="mt-2 h-11 w-full rounded-full bg-[var(--sm-obsidian)] text-sm font-medium text-[#faf9f6] hover:bg-[var(--sm-obsidian)]/90 dark:bg-[var(--sm-gold)] dark:text-[#0b0d11] dark:hover:bg-[var(--sm-gold)]/90"
      >
        {submitting ? (
          <>
            <Loader2 className="size-4 animate-spin" />
            Đang tạo tài khoản...
          </>
        ) : (
          "Tạo tài khoản SIMMEN"
        )}
      </Button>

      <div className="border-t border-[var(--sm-border)] pt-4 text-center text-sm text-[var(--sm-muted)]">
        Đã có tài khoản?{" "}
        <Link
          href={
            nextPath !== "/"
              ? `/login?next=${encodeURIComponent(nextPath)}`
              : "/login"
          }
          className="font-semibold text-[var(--sm-gold)] hover:underline"
        >
          Đăng nhập ngay
        </Link>
      </div>
    </form>
  );
}
