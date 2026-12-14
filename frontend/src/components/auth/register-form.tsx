"use client";

import { useEffect, useRef, useState, type ClipboardEvent, type FormEvent, type KeyboardEvent } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import {
  AlertCircle,
  ChevronLeft,
  Eye,
  EyeOff,
  Loader2,
  MailCheck,
  RefreshCw,
} from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import { sanitizeNextPath } from "@/lib/safe-redirect";
import type { ApiResponse } from "@/types/api";

interface RegisterOtpChallengeDto {
  maskedEmail: string;
  expiresInSeconds: number;
  resendCooldownSeconds: number;
  otpRequired: boolean;
}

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
  const [step, setStep] = useState<"form" | "otp">("form");
  const [otpDigits, setOtpDigits] = useState<string[]>(["", "", "", "", "", ""]);
  const [resendSeconds, setResendSeconds] = useState(0);
  const [resending, setResending] = useState(false);
  const otpRefs = useRef<Array<HTMLInputElement | null>>([]);

  const strength = getPasswordStrength(password);
  const otpCode = otpDigits.join("");

  useEffect(() => {
    if (step !== "otp" || resendSeconds <= 0) return;
    const timer = window.setInterval(() => {
      setResendSeconds((prev) => (prev <= 1 ? 0 : prev - 1));
    }, 1000);
    return () => window.clearInterval(timer);
  }, [step, resendSeconds]);

  function focusOtpCell(index: number) {
    window.setTimeout(() => {
      otpRefs.current[index]?.focus();
      otpRefs.current[index]?.select();
    }, 40);
  }

  function validateFormFields(): Record<string, string> {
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
    return errs;
  }

  function buildPayload(otp?: string) {
    return {
      fullName: fullName.trim(),
      username: username.trim(),
      email: email.trim(),
      phone: phone.trim(),
      address: address.trim(),
      password,
      confirmPassword,
      ...(otp ? { otp } : {}),
    };
  }

  async function requestOtpChallenge(isResend: boolean) {
    setErrorMsg(null);
    setFieldErrors({});
    if (isResend) {
      setResending(true);
    } else {
      setSubmitting(true);
    }

    try {
      const res = await apiFetch<ApiResponse<RegisterOtpChallengeDto>>(
        "/api/v1/auth/register/send-otp",
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify(buildPayload()),
        }
      );

      setOtpDigits(["", "", "", "", "", ""]);
      setStep("otp");
      setResendSeconds(res.data?.resendCooldownSeconds ?? 60);
      toast.success(
        isResend
          ? `Đã gửi lại mã xác thực mới tới ${email.trim()}`
          : `Đã gửi mã xác thực 6 chữ số tới ${email.trim()}`
      );
      focusOtpCell(0);
    } catch (err) {
      if (err instanceof ApiClientError) {
        setErrorMsg(err.message);
        if (err.fieldErrors) setFieldErrors(err.fieldErrors);
      } else {
        setErrorMsg("Không thể gửi mã xác thực lúc này. Vui lòng thử lại sau.");
      }
    } finally {
      setSubmitting(false);
      setResending(false);
    }
  }

  async function handleSendOtpSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (submitting) return;

    const errs = validateFormFields();
    if (Object.keys(errs).length > 0) {
      setFieldErrors(errs);
      setErrorMsg("Vui lòng hoàn thiện các trường thông tin được đánh dấu.");
      return;
    }

    await requestOtpChallenge(false);
  }

  function applyOtpInput(startIdx: number, rawValue: string) {
    const cleaned = rawValue.replace(/\D/g, "");
    if (!cleaned) {
      setOtpDigits((prev) => {
        const next = [...prev];
        next[startIdx] = "";
        return next;
      });
      return;
    }
    const next = [...otpDigits];
    let cursor = startIdx;
    for (const ch of cleaned) {
      if (cursor > 5) break;
      next[cursor] = ch;
      cursor++;
    }
    setOtpDigits(next);
    const focusIdx = Math.min(cursor, 5);
    otpRefs.current[focusIdx]?.focus();
  }

  function handleOtpKeyDown(idx: number, e: KeyboardEvent<HTMLInputElement>) {
    if (e.key === "Backspace") {
      if (otpDigits[idx]) {
        const next = [...otpDigits];
        next[idx] = "";
        setOtpDigits(next);
      } else if (idx > 0) {
        const next = [...otpDigits];
        next[idx - 1] = "";
        setOtpDigits(next);
        otpRefs.current[idx - 1]?.focus();
      }
      e.preventDefault();
      return;
    }
    if (e.key === "ArrowLeft" && idx > 0) {
      otpRefs.current[idx - 1]?.focus();
    } else if (e.key === "ArrowRight" && idx < 5) {
      otpRefs.current[idx + 1]?.focus();
    }
  }

  function handleOtpPaste(e: ClipboardEvent<HTMLInputElement>) {
    const pasted = e.clipboardData.getData("text").replace(/\D/g, "");
    if (!pasted) return;
    e.preventDefault();
    const next = ["", "", "", "", "", ""];
    for (let i = 0; i < 6 && i < pasted.length; i++) {
      next[i] = pasted[i];
    }
    setOtpDigits(next);
    const focusIdx = Math.min(pasted.length, 5);
    otpRefs.current[focusIdx]?.focus();
  }

  async function handleVerifyAndRegister(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (submitting || resending) return;

    if (otpCode.length !== 6) {
      setErrorMsg("Vui lòng nhập đủ 6 chữ số xác thực từ email của bạn.");
      focusOtpCell(Math.max(0, otpDigits.findIndex((d) => !d)));
      return;
    }

    setSubmitting(true);
    setErrorMsg(null);
    setFieldErrors({});

    try {
      await apiFetch<ApiResponse<unknown>>("/api/v1/auth/register", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(buildPayload(otpCode)),
      });

      toast.success("Xác thực email & tạo tài khoản SIMMEN thành công!");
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
        setErrorMsg("Không thể xác thực tài khoản lúc này. Vui lòng thử lại.");
      }
    } finally {
      setSubmitting(false);
    }
  }

  if (step === "otp") {
    return (
      <form onSubmit={handleVerifyAndRegister} className="space-y-5" noValidate>
        <div className="rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-gold-soft)]/50 px-4 py-3.5 text-sm">
          <div className="flex items-start gap-3">
            <MailCheck
              className="mt-0.5 size-5 shrink-0 text-[var(--sm-gold)]"
              strokeWidth={1.6}
            />
            <div className="space-y-1">
              <p className="text-foreground">
                Mã xác thực gồm 6 chữ số đã được gửi tới{" "}
                <span className="font-semibold break-all">{email.trim()}</span>.
              </p>
              <p className="text-xs text-[var(--sm-muted)]">
                Mã có hiệu lực trong 10 phút. Kiểm tra thêm mục Quảng cáo hoặc
                Thư rác nếu chưa thấy email.
              </p>
            </div>
          </div>
        </div>

        {errorMsg ? (
          <div
            role="alert"
            className="flex items-start gap-2.5 rounded-2xl border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive"
          >
            <AlertCircle
              className="mt-0.5 size-4 shrink-0"
              strokeWidth={1.6}
            />
            <span>{errorMsg}</span>
          </div>
        ) : null}

        <div className="space-y-2">
          <label
            htmlFor="reg-otp-0"
            className="block text-xs font-semibold tracking-wider text-foreground uppercase"
          >
            Nhập mã xác thực (6 chữ số) *
          </label>
          <div className="grid grid-cols-6 gap-2 sm:gap-2.5">
            {otpDigits.map((digit, idx) => (
              <input
                key={idx}
                id={`reg-otp-${idx}`}
                ref={(el) => {
                  otpRefs.current[idx] = el;
                }}
                type="text"
                inputMode="numeric"
                autoComplete={idx === 0 ? "one-time-code" : "off"}
                maxLength={6}
                value={digit}
                onChange={(e) => applyOtpInput(idx, e.target.value)}
                onKeyDown={(e) => handleOtpKeyDown(idx, e)}
                onPaste={handleOtpPaste}
                aria-label={`Chữ số xác thực thứ ${idx + 1}`}
                className="h-12 w-full rounded-xl border border-[var(--sm-border)] bg-[var(--sm-surface)] text-center text-lg font-semibold tabular-nums text-foreground transition-colors focus:border-[var(--sm-gold)] focus:outline-none focus:ring-2 focus:ring-[var(--sm-gold)]/25"
              />
            ))}
          </div>
        </div>

        <Button
          type="submit"
          disabled={submitting || resending || otpCode.length !== 6}
          className="h-11 w-full rounded-full bg-[var(--sm-obsidian)] text-sm font-medium text-[#faf9f6] hover:bg-[var(--sm-obsidian)]/90 dark:bg-[var(--sm-gold)] dark:text-[#0b0d11] dark:hover:bg-[var(--sm-gold)]/90"
        >
          {submitting ? (
            <>
              <Loader2 className="size-4 animate-spin" strokeWidth={1.6} />
              Đang xác thực &amp; tạo tài khoản...
            </>
          ) : (
            "Xác nhận mã & Tạo tài khoản"
          )}
        </Button>

        <div className="flex flex-wrap items-center justify-between gap-3 pt-1 text-xs">
          <button
            type="button"
            disabled={submitting || resending}
            onClick={() => {
              setStep("form");
              setErrorMsg(null);
            }}
            className="inline-flex items-center gap-1 font-medium text-[var(--sm-muted)] transition-colors hover:text-foreground disabled:opacity-50"
          >
            <ChevronLeft className="size-3.5" strokeWidth={1.6} />
            <span>Quay lại sửa thông tin</span>
          </button>

          <button
            type="button"
            disabled={resendSeconds > 0 || resending || submitting}
            onClick={() => void requestOtpChallenge(true)}
            className="inline-flex items-center gap-1.5 font-semibold text-[var(--sm-gold)] transition-colors hover:underline disabled:cursor-not-allowed disabled:text-[var(--sm-muted)] disabled:no-underline"
          >
            <RefreshCw
              className={`size-3.5 ${resending ? "animate-spin" : ""}`}
              strokeWidth={1.6}
            />
            <span>
              {resending
                ? "Đang gửi lại..."
                : resendSeconds > 0
                  ? `Gửi lại mã (${resendSeconds}s)`
                  : "Gửi lại mã mới"}
            </span>
          </button>
        </div>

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

  return (
    <form onSubmit={handleSendOtpSubmit} className="space-y-4" noValidate>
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
            <Loader2 className="size-4 animate-spin" strokeWidth={1.6} />
            Đang gửi mã xác thực...
          </>
        ) : (
          "Nhận mã xác thực Email"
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
