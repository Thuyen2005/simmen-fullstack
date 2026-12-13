"use client";

import { useEffect, useState, type FormEvent } from "react";
import {
  AlertCircle,
  CheckCircle2,
  Eye,
  EyeOff,
  KeyRound,
  Loader2,
  UserCheck,
} from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { EmptyState } from "@/components/shared/empty-state";
import { useStorefront } from "@/components/providers/storefront-provider";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import type { ApiResponse, AuthUserDto } from "@/types/api";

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

export function ProfileView() {
  const { auth, refreshSession } = useStorefront();

  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [refreshTick, setRefreshTick] = useState(0);
  const [username, setUsername] = useState("");
  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [phone, setPhone] = useState("");
  const [address, setAddress] = useState("");
  const [profileErrors, setProfileErrors] = useState<Record<string, string>>({});
  const [profileErrorMsg, setProfileErrorMsg] = useState<string | null>(null);
  const [savingProfile, setSavingProfile] = useState(false);

  const [oldPassword, setOldPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [showPasswords, setShowPasswords] = useState(false);
  const [pwErrorMsg, setPwErrorMsg] = useState<string | null>(null);
  const [pwErrors, setPwErrors] = useState<Record<string, string>>({});
  const [savingPw, setSavingPw] = useState(false);

  useEffect(() => {
    if (!auth?.authenticated) return;
    let active = true;

    async function fetchProfile() {
      try {
        const res = await apiFetch<ApiResponse<AuthUserDto>>(
          "/api/v1/account/profile",
          { method: "GET", cache: "no-store" }
        );
        if (!active) return;
        const u = res.data;
        setUsername(u.username);
        setFullName(u.fullName || "");
        setEmail(u.email || "");
        setPhone(u.phone || "");
        setAddress(u.address || "");
        setLoadError(null);
      } catch (err) {
        if (!active) return;
        setLoadError(
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải thông tin hồ sơ lúc này."
        );
      } finally {
        if (active) setLoading(false);
      }
    }

    void fetchProfile();
    return () => {
      active = false;
    };
  }, [auth?.authenticated, refreshTick]);

  const strength = getPasswordStrength(newPassword);

  async function handleSaveProfile(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (savingProfile) return;

    const errs: Record<string, string> = {};
    if (!fullName.trim()) errs.fullName = "Họ và tên không được để trống.";
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
      errs.email = "Định dạng Email không hợp lệ.";
    }
    if (phone.trim() && !/^0\d{8,10}$/.test(phone.trim())) {
      errs.phone = "Số điện thoại phải bắt đầu bằng 0 và gồm 9–11 chữ số.";
    }
    if (Object.keys(errs).length > 0) {
      setProfileErrors(errs);
      setProfileErrorMsg("Vui lòng kiểm tra lại các trường thông tin.");
      return;
    }

    setSavingProfile(true);
    setProfileErrors({});
    setProfileErrorMsg(null);

    try {
      const res = await apiFetch<ApiResponse<AuthUserDto>>(
        "/api/v1/account/profile",
        {
          method: "PUT",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            fullName: fullName.trim(),
            email: email.trim(),
            phone: phone.trim(),
            address: address.trim(),
          }),
        }
      );
      setFullName(res.data.fullName);
      setEmail(res.data.email);
      setPhone(res.data.phone || "");
      setAddress(res.data.address || "");
      await refreshSession();
      toast.success(res.message || "Đã cập nhật hồ sơ cá nhân.");
    } catch (err) {
      if (err instanceof ApiClientError) {
        setProfileErrorMsg(err.message);
        if (err.fieldErrors) setProfileErrors(err.fieldErrors);
      } else {
        setProfileErrorMsg("Không thể cập nhật hồ sơ lúc này.");
      }
    } finally {
      setSavingProfile(false);
    }
  }

  async function handleChangePassword(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (savingPw) return;

    const errs: Record<string, string> = {};
    if (!oldPassword) errs.oldPassword = "Vui lòng nhập mật khẩu hiện tại.";
    if (newPassword.length < 6 || newPassword.length > 64) {
      errs.newPassword = "Mật khẩu mới phải từ 6 đến 64 ký tự.";
    }
    if (confirmPassword !== newPassword) {
      errs.confirmPassword = "Xác nhận mật khẩu mới không khớp.";
    }

    if (Object.keys(errs).length > 0) {
      setPwErrors(errs);
      setPwErrorMsg("Vui lòng kiểm tra lại thông tin mật khẩu.");
      return;
    }

    setSavingPw(true);
    setPwErrors({});
    setPwErrorMsg(null);

    try {
      const res = await apiFetch<ApiResponse<null>>(
        "/api/v1/account/password",
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            oldPassword,
            newPassword,
            confirmPassword,
          }),
        }
      );
      setOldPassword("");
      setNewPassword("");
      setConfirmPassword("");
      toast.success(
        res.message || "Đổi mật khẩu thành công. Phiên khác đã được đăng xuất."
      );
    } catch (err) {
      if (err instanceof ApiClientError) {
        setPwErrorMsg(err.message);
        if (err.fieldErrors) setPwErrors(err.fieldErrors);
      } else {
        setPwErrorMsg("Không thể đổi mật khẩu lúc này.");
      }
    } finally {
      setSavingPw(false);
    }
  }

  if (loading) {
    return (
      <div className="space-y-6">
        <div className="h-72 animate-pulse rounded-3xl bg-muted" />
        <div className="h-64 animate-pulse rounded-3xl bg-muted" />
      </div>
    );
  }

  if (loadError && !username) {
    return (
      <EmptyState
        title="Không thể tải hồ sơ cá nhân"
        description={loadError}
        actionLabel="Thử lại"
        onRetry={() => {
          setLoadError(null);
          setLoading(true);
          setRefreshTick((n) => n + 1);
        }}
      />
    );
  }

  return (
    <div className="space-y-6">
      {/* Personal Profile Card */}
      <form
        onSubmit={handleSaveProfile}
        noValidate
        className="space-y-5 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm sm:p-8"
      >
        <div className="flex items-start justify-between gap-4 border-b border-[var(--sm-border)] pb-4">
          <div>
            <p className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
              Thông tin tài khoản
            </p>
            <h1 className="mt-1 font-heading text-2xl font-medium text-foreground">
              Hồ sơ cá nhân
            </h1>
          </div>
          <UserCheck className="size-6 text-[var(--sm-gold)]" strokeWidth={1.6} />
        </div>

        {profileErrorMsg ? (
          <div
            role="alert"
            className="flex items-start gap-2.5 rounded-2xl border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive"
          >
            <AlertCircle className="mt-0.5 size-4 shrink-0" />
            <span>{profileErrorMsg}</span>
          </div>
        ) : null}

        <div className="grid gap-4 sm:grid-cols-2">
          <div className="space-y-1.5">
            <label
              htmlFor="pf-username"
              className="block text-xs font-semibold tracking-wider text-foreground uppercase"
            >
              Tên đăng nhập
            </label>
            <Input
              id="pf-username"
              value={username}
              disabled
              className="h-11 rounded-xl bg-muted/60"
            />
          </div>

          <div className="space-y-1.5">
            <label
              htmlFor="pf-fullname"
              className="block text-xs font-semibold tracking-wider text-foreground uppercase"
            >
              Họ và tên *
            </label>
            <Input
              id="pf-fullname"
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              aria-invalid={Boolean(profileErrors.fullName)}
              className="h-11 rounded-xl"
            />
            {profileErrors.fullName ? (
              <p className="text-xs text-destructive">{profileErrors.fullName}</p>
            ) : null}
          </div>
        </div>

        <div className="grid gap-4 sm:grid-cols-2">
          <div className="space-y-1.5">
            <label
              htmlFor="pf-email"
              className="block text-xs font-semibold tracking-wider text-foreground uppercase"
            >
              Email *
            </label>
            <Input
              id="pf-email"
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              aria-invalid={Boolean(profileErrors.email)}
              className="h-11 rounded-xl"
            />
            {profileErrors.email ? (
              <p className="text-xs text-destructive">{profileErrors.email}</p>
            ) : null}
          </div>

          <div className="space-y-1.5">
            <label
              htmlFor="pf-phone"
              className="block text-xs font-semibold tracking-wider text-foreground uppercase"
            >
              Số điện thoại
            </label>
            <Input
              id="pf-phone"
              type="tel"
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
              placeholder="0901234567"
              aria-invalid={Boolean(profileErrors.phone)}
              className="h-11 rounded-xl"
            />
            {profileErrors.phone ? (
              <p className="text-xs text-destructive">{profileErrors.phone}</p>
            ) : null}
          </div>
        </div>

        <div className="space-y-1.5">
          <label
            htmlFor="pf-address"
            className="block text-xs font-semibold tracking-wider text-foreground uppercase"
          >
            Địa chỉ liên hệ mặc định
          </label>
          <Input
            id="pf-address"
            value={address}
            onChange={(e) => setAddress(e.target.value)}
            placeholder="Số nhà, đường, phường/xã, quận/huyện, tỉnh/thành"
            className="h-11 rounded-xl"
          />
        </div>

        <div className="flex justify-end pt-2">
          <Button
            type="submit"
            disabled={savingProfile}
            data-testid="profile-save-btn"
            className="h-10 rounded-full bg-[var(--sm-obsidian)] px-6 text-sm font-medium text-[#faf9f6] hover:bg-[var(--sm-obsidian)]/90 dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
          >
            {savingProfile ? (
              <>
                <Loader2 className="size-4 animate-spin" />
                Đang lưu...
              </>
            ) : (
              <>
                <CheckCircle2 className="size-4" />
                Lưu thay đổi hồ sơ
              </>
            )}
          </Button>
        </div>
      </form>

      {/* Change Password Card */}
      <form
        onSubmit={handleChangePassword}
        noValidate
        className="space-y-5 rounded-3xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-6 shadow-sm sm:p-8"
      >
        <div className="flex items-start justify-between gap-4 border-b border-[var(--sm-border)] pb-4">
          <div>
            <p className="text-xs font-semibold tracking-[0.22em] text-[var(--sm-gold)] uppercase">
              Bảo mật phiên đăng nhập
            </p>
            <h2 className="mt-1 font-heading text-2xl font-medium text-foreground">
              Đổi mật khẩu
            </h2>
          </div>
          <KeyRound className="size-6 text-[var(--sm-gold)]" strokeWidth={1.6} />
        </div>

        {pwErrorMsg ? (
          <div
            role="alert"
            className="flex items-start gap-2.5 rounded-2xl border border-destructive/30 bg-destructive/10 px-4 py-3 text-sm text-destructive"
          >
            <AlertCircle className="mt-0.5 size-4 shrink-0" />
            <span>{pwErrorMsg}</span>
          </div>
        ) : null}

        <div className="space-y-1.5">
          <label
            htmlFor="pw-old"
            className="block text-xs font-semibold tracking-wider text-foreground uppercase"
          >
            Mật khẩu hiện tại *
          </label>
          <div className="relative">
            <Input
              id="pw-old"
              type={showPasswords ? "text" : "password"}
              value={oldPassword}
              onChange={(e) => setOldPassword(e.target.value)}
              autoComplete="current-password"
              aria-invalid={Boolean(pwErrors.oldPassword)}
              className="h-11 rounded-xl pr-11"
            />
            <button
              type="button"
              onClick={() => setShowPasswords((prev) => !prev)}
              aria-label={showPasswords ? "Ẩn mật khẩu" : "Hiện mật khẩu"}
              className="absolute inset-y-0 right-0 flex w-11 items-center justify-center text-[var(--sm-muted)] hover:text-foreground"
            >
              {showPasswords ? (
                <EyeOff className="size-4" />
              ) : (
                <Eye className="size-4" />
              )}
            </button>
          </div>
          {pwErrors.oldPassword ? (
            <p className="text-xs text-destructive">{pwErrors.oldPassword}</p>
          ) : null}
        </div>

        <div className="grid gap-4 sm:grid-cols-2">
          <div className="space-y-1.5">
            <label
              htmlFor="pw-new"
              className="block text-xs font-semibold tracking-wider text-foreground uppercase"
            >
              Mật khẩu mới *
            </label>
            <Input
              id="pw-new"
              type={showPasswords ? "text" : "password"}
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              placeholder="Từ 6 đến 64 ký tự"
              autoComplete="new-password"
              aria-invalid={Boolean(pwErrors.newPassword)}
              className="h-11 rounded-xl"
            />
            {newPassword ? (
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
            {pwErrors.newPassword ? (
              <p className="text-xs text-destructive">{pwErrors.newPassword}</p>
            ) : null}
          </div>

          <div className="space-y-1.5">
            <label
              htmlFor="pw-confirm"
              className="block text-xs font-semibold tracking-wider text-foreground uppercase"
            >
              Xác nhận mật khẩu mới *
            </label>
            <Input
              id="pw-confirm"
              type={showPasswords ? "text" : "password"}
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
              autoComplete="new-password"
              aria-invalid={Boolean(pwErrors.confirmPassword)}
              className="h-11 rounded-xl"
            />
            {pwErrors.confirmPassword ? (
              <p className="text-xs text-destructive">
                {pwErrors.confirmPassword}
              </p>
            ) : null}
          </div>
        </div>

        <div className="flex justify-end pt-2">
          <Button
            type="submit"
            variant="outline"
            disabled={savingPw}
            data-testid="profile-password-btn"
            className="h-10 rounded-full px-6"
          >
            {savingPw ? (
              <>
                <Loader2 className="size-4 animate-spin" />
                Đang cập nhật...
              </>
            ) : (
              "Cập nhật mật khẩu mới"
            )}
          </Button>
        </div>
      </form>
    </div>
  );
}
