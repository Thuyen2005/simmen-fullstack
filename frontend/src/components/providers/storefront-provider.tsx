"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useRef,
  useState,
  type ReactNode,
} from "react";
import { useRouter } from "next/navigation";
import { toast } from "sonner";
import {
  ApiClientError,
  apiFetch,
  clearCsrfCache,
  onSessionInvalidated,
} from "@/lib/api-client";
import { FREESHIP_THRESHOLD } from "@/lib/format";
import type {
  ApiResponse,
  AuthMeResponse,
  CartItemDto,
  CartPayload,
  WishlistToggleDto,
} from "@/types/api";

interface QuickAddOptions {
  openDrawer?: boolean;
}

interface StorefrontContextValue {
  auth: AuthMeResponse | null;
  cart: CartPayload | null;
  cartCount: number;
  wishlistIds: number[];
  unreadCount: number;
  setUnreadCount: (count: number) => void;
  loadingSession: boolean;
  searchOpen: boolean;
  setSearchOpen: (open: boolean) => void;
  cartDrawerOpen: boolean;
  setCartDrawerOpen: (open: boolean) => void;
  cartSyncNotices: string[];
  clearCartSyncNotices: () => void;
  mutatingCartKeys: string[];
  refreshSession: () => Promise<void>;
  refreshCart: () => Promise<void>;
  onAuthSuccess: (me: AuthMeResponse) => Promise<void>;
  logout: () => Promise<void>;
  quickAddToCart: (
    productId: number,
    size?: string,
    variantId?: number | null,
    quantity?: number,
    options?: QuickAddOptions
  ) => Promise<boolean>;
  updateCartItem: (key: string, quantity: number) => Promise<void>;
  removeCartItem: (key: string) => Promise<void>;
  clearCart: () => Promise<void>;
  toggleWishlist: (productId: number) => Promise<void>;
}

const DEFAULT_SHIPPING_FEE = 30_000;

function computeOptimisticCart(
  current: CartPayload,
  nextItems: CartItemDto[]
): CartPayload {
  const threshold = current.freeshipThreshold || FREESHIP_THRESHOLD;
  const totalItems = nextItems.reduce((sum, item) => sum + item.quantity, 0);
  const totalAmount = nextItems.reduce(
    (sum, item) => sum + item.price * item.quantity,
    0
  );
  const shippingFee =
    totalAmount === 0 || totalAmount >= threshold ? 0 : DEFAULT_SHIPPING_FEE;
  const remainingForFreeship =
    totalAmount === 0 ? threshold : Math.max(0, threshold - totalAmount);
  const freeshipPercent =
    threshold > 0
      ? Math.min(100, Math.round((totalAmount / threshold) * 100))
      : 100;

  return {
    ...current,
    items: nextItems,
    totalItems,
    totalAmount,
    shippingFee,
    freeshipThreshold: threshold,
    remainingForFreeship,
    freeshipPercent,
  };
}

const StorefrontContext = createContext<StorefrontContextValue | null>(null);

export function StorefrontProvider({ children }: { children: ReactNode }) {
  const router = useRouter();
  const [auth, setAuth] = useState<AuthMeResponse | null>(null);
  const [cart, setCart] = useState<CartPayload | null>(null);
  const [wishlistIds, setWishlistIds] = useState<number[]>([]);
  const [unreadCount, setUnreadCountState] = useState<number>(0);
  const [loadingSession, setLoadingSession] = useState<boolean>(true);
  const [searchOpen, setSearchOpen] = useState<boolean>(false);
  const [cartDrawerOpen, setCartDrawerOpen] = useState<boolean>(false);
  const [cartSyncNotices, setCartSyncNotices] = useState<string[]>([]);
  const [mutatingCartKeys, setMutatingCartKeys] = useState<string[]>([]);
  const lastSessionToastAtRef = useRef<number>(0);

  useEffect(() => {
    return onSessionInvalidated((event) => {
      setAuth({
        authenticated: false,
        user: null,
        cartItemCount: 0,
        captchaRequired: false,
        wishlistProductIds: [],
        unreadNotificationCount: 0,
      });
      setWishlistIds([]);
      setUnreadCountState(0);

      const now = Date.now();
      if (now - lastSessionToastAtRef.current > 3000) {
        lastSessionToastAtRef.current = now;
        toast.error(event.message);
        const currentPath = window.location.pathname;
        if (
          currentPath.startsWith("/account") ||
          currentPath.startsWith("/admin") ||
          currentPath.startsWith("/checkout") ||
          currentPath.startsWith("/payment")
        ) {
          const reason =
            event.code === "ACCOUNT_LOCKED" ? "locked" : "expired";
          const next = `${currentPath}${window.location.search}`;
          router.replace(
            `/login?error=${reason}&next=${encodeURIComponent(next)}`
          );
        }
      }
    });
  }, [router]);

  const applyCartPayload = useCallback((payload: CartPayload) => {
    setCart(payload);
    if (payload.syncNotices && payload.syncNotices.length > 0) {
      setCartSyncNotices(payload.syncNotices);
    }
  }, []);

  const clearCartSyncNotices = useCallback(() => {
    setCartSyncNotices([]);
  }, []);

  const refreshCart = useCallback(async () => {
    try {
      const res = await apiFetch<ApiResponse<CartPayload>>("/api/v1/cart", {
        method: "GET",
        cache: "no-store",
      });
      applyCartPayload(res.data);
    } catch {
      // Keep existing state if backend temporarily unreachable
    }
  }, [applyCartPayload]);

  const setUnreadCount = useCallback((count: number) => {
    setUnreadCountState(Math.max(0, Number.isFinite(count) ? count : 0));
  }, []);

  const refreshSession = useCallback(async () => {
    try {
      const res = await apiFetch<ApiResponse<AuthMeResponse>>(
        "/api/v1/auth/me",
        {
          method: "GET",
          cache: "no-store",
        }
      );
      setAuth(res.data);
      setWishlistIds(res.data.wishlistProductIds || []);
      setUnreadCountState(res.data.unreadNotificationCount ?? 0);
    } catch {
      setAuth(null);
      setUnreadCountState(0);
    } finally {
      setLoadingSession(false);
    }
  }, []);

  useEffect(() => {
    let active = true;
    async function bootstrap() {
      try {
        const [meRes, cartRes] = await Promise.allSettled([
          apiFetch<ApiResponse<AuthMeResponse>>("/api/v1/auth/me", {
            method: "GET",
            cache: "no-store",
          }),
          apiFetch<ApiResponse<CartPayload>>("/api/v1/cart", {
            method: "GET",
            cache: "no-store",
          }),
        ]);
        if (!active) return;
        if (meRes.status === "fulfilled") {
          setAuth(meRes.value.data);
          setWishlistIds(meRes.value.data.wishlistProductIds || []);
          setUnreadCountState(meRes.value.data.unreadNotificationCount ?? 0);
        }
        if (cartRes.status === "fulfilled") {
          applyCartPayload(cartRes.value.data);
        }
      } finally {
        if (active) setLoadingSession(false);
      }
    }
    void bootstrap();
    return () => {
      active = false;
    };
  }, [applyCartPayload]);

  const quickAddToCart = useCallback(
    async (
      productId: number,
      size?: string,
      variantId?: number | null,
      quantity = 1,
      options?: QuickAddOptions
    ): Promise<boolean> => {
      const shouldOpenDrawer = options?.openDrawer ?? true;
      try {
        const res = await apiFetch<ApiResponse<CartPayload>>("/api/v1/cart/add", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            productId,
            quantity,
            ...(size ? { size } : {}),
            ...(variantId ? { variantId } : {}),
          }),
        });
        const payload = res.data;
        applyCartPayload(payload);

        if (payload.status === "OUT_OF_STOCK") {
          toast.error(payload.message);
          return false;
        }
        if (payload.status === "CAPPED_TO_STOCK") {
          toast.warning(payload.message);
          if (shouldOpenDrawer) setCartDrawerOpen(true);
          return true;
        }
        toast.success(payload.message || "Đã thêm sản phẩm vào giỏ hàng.");
        if (shouldOpenDrawer) setCartDrawerOpen(true);
        return true;
      } catch (err) {
        const msg =
          err instanceof ApiClientError
            ? err.message
            : "Không thể thêm vào giỏ hàng lúc này.";
        toast.error(msg);
        return false;
      }
    },
    [applyCartPayload]
  );

  const updateCartItem = useCallback(
    async (key: string, quantity: number) => {
      const snapshot = cart;
      if (snapshot) {
        const updatedItems =
          quantity <= 0
            ? snapshot.items.filter((item) => item.key !== key)
            : snapshot.items.map((item) =>
                item.key === key
                  ? {
                      ...item,
                      quantity,
                      subTotal: item.price * quantity,
                    }
                  : item
              );
        setCart(computeOptimisticCart(snapshot, updatedItems));
      }

      setMutatingCartKeys((prev) =>
        prev.includes(key) ? prev : [...prev, key]
      );

      try {
        const res = await apiFetch<ApiResponse<CartPayload>>(
          "/api/v1/cart/update",
          {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ key, quantity }),
          }
        );
        const payload = res.data;
        applyCartPayload(payload);

        if (payload.status === "CAPPED_TO_STOCK") {
          toast.warning(payload.message);
        } else if (payload.status === "OUT_OF_STOCK") {
          toast.error(payload.message);
        }
      } catch (err) {
        if (snapshot) {
          setCart(snapshot);
        }
        const msg =
          err instanceof ApiClientError
            ? err.message
            : "Không thể cập nhật số lượng.";
        toast.error(msg);
      } finally {
        setMutatingCartKeys((prev) => prev.filter((k) => k !== key));
      }
    },
    [applyCartPayload, cart]
  );

  const removeCartItem = useCallback(
    async (key: string) => {
      const snapshot = cart;
      if (snapshot) {
        const remaining = snapshot.items.filter((item) => item.key !== key);
        setCart(computeOptimisticCart(snapshot, remaining));
      }

      setMutatingCartKeys((prev) =>
        prev.includes(key) ? prev : [...prev, key]
      );

      try {
        const res = await apiFetch<ApiResponse<CartPayload>>(
          "/api/v1/cart/remove",
          {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ key }),
          }
        );
        const payload = res.data;
        applyCartPayload(payload);
        toast.success(payload.message || "Đã xóa sản phẩm khỏi giỏ hàng.");
      } catch (err) {
        if (snapshot) {
          setCart(snapshot);
        }
        const msg =
          err instanceof ApiClientError
            ? err.message
            : "Không thể xóa sản phẩm khỏi giỏ hàng.";
        toast.error(msg);
      } finally {
        setMutatingCartKeys((prev) => prev.filter((k) => k !== key));
      }
    },
    [applyCartPayload, cart]
  );

  const clearCart = useCallback(async () => {
    const snapshot = cart;
    if (snapshot) {
      setCart(computeOptimisticCart(snapshot, []));
    }

    try {
      const res = await apiFetch<ApiResponse<CartPayload>>("/api/v1/cart/clear", {
        method: "POST",
      });
      const payload = res.data;
      applyCartPayload(payload);
      toast.success(
        payload.message || "Đã xóa toàn bộ sản phẩm trong giỏ hàng."
      );
    } catch (err) {
      if (snapshot) {
        setCart(snapshot);
      }
      const msg =
        err instanceof ApiClientError
          ? err.message
          : "Không thể xóa toàn bộ giỏ hàng.";
      toast.error(msg);
    }
  }, [applyCartPayload, cart]);

  const toggleWishlist = useCallback(
    async (productId: number) => {
      if (!auth?.authenticated) {
        toast.info("Vui lòng đăng nhập để lưu sản phẩm yêu thích.", {
          action: {
            label: "Đăng nhập",
            onClick: () => {
              router.push(
                `/login?next=${encodeURIComponent(window.location.pathname)}`
              );
            },
          },
        });
        return;
      }

      const wasInWishlist = wishlistIds.includes(productId);
      setWishlistIds((prev) =>
        wasInWishlist
          ? prev.filter((id) => id !== productId)
          : [...prev, productId]
      );

      try {
        const res = await apiFetch<ApiResponse<WishlistToggleDto>>(
          `/api/v1/wishlist/toggle/${productId}`,
          { method: "POST" }
        );
        const toggleData = res.data;
        setWishlistIds((prev) =>
          toggleData.inWishlist
            ? Array.from(new Set([...prev, productId]))
            : prev.filter((id) => id !== productId)
        );
        toast.success(toggleData.message || res.message);
      } catch (err) {
        setWishlistIds((prev) =>
          wasInWishlist
            ? Array.from(new Set([...prev, productId]))
            : prev.filter((id) => id !== productId)
        );
        const msg =
          err instanceof ApiClientError
            ? err.message
            : "Không thể cập nhật danh sách yêu thích.";
        toast.error(msg);
      }
    },
    [auth?.authenticated, router, wishlistIds]
  );

  const onAuthSuccess = useCallback(
    async (me: AuthMeResponse) => {
      clearCsrfCache();
      setAuth(me);
      setWishlistIds(me.wishlistProductIds || []);
      setUnreadCountState(me.unreadNotificationCount ?? 0);
      setLoadingSession(false);
      await refreshCart();
    },
    [refreshCart]
  );

  const logout = useCallback(async () => {
    try {
      await apiFetch<ApiResponse<null>>("/api/v1/auth/logout", {
        method: "POST",
      });
    } catch {
      // Clear local session state regardless of network hiccup
    } finally {
      clearCsrfCache();
      setAuth({
        authenticated: false,
        user: null,
        cartItemCount: 0,
        unreadNotificationCount: 0,
        wishlistProductIds: [],
        captchaRequired: false,
      });
      setWishlistIds([]);
      setUnreadCountState(0);
      await refreshCart();
      toast.success("Đã đăng xuất khỏi tài khoản SIMMEN.");
    }
  }, [refreshCart]);

  const cartCount = cart?.totalItems ?? auth?.cartItemCount ?? 0;

  return (
    <StorefrontContext.Provider
      value={{
        auth,
        cart,
        cartCount,
        wishlistIds,
        unreadCount,
        setUnreadCount,
        loadingSession,
        searchOpen,
        setSearchOpen,
        cartDrawerOpen,
        setCartDrawerOpen,
        cartSyncNotices,
        clearCartSyncNotices,
        mutatingCartKeys,
        refreshSession,
        refreshCart,
        onAuthSuccess,
        logout,
        quickAddToCart,
        updateCartItem,
        removeCartItem,
        clearCart,
        toggleWishlist,
      }}
    >
      {children}
    </StorefrontContext.Provider>
  );
}

export function useStorefront(): StorefrontContextValue {
  const ctx = useContext(StorefrontContext);
  if (!ctx) {
    throw new Error("useStorefront must be used within StorefrontProvider");
  }
  return ctx;
}
