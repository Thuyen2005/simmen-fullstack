"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useState,
  type ReactNode,
} from "react";
import { useRouter } from "next/navigation";
import { toast } from "sonner";
import { ApiClientError, apiFetch } from "@/lib/api-client";
import type {
  ApiResponse,
  AuthMeResponse,
  CartPayload,
  WishlistToggleDto,
} from "@/types/api";

interface StorefrontContextValue {
  auth: AuthMeResponse | null;
  cart: CartPayload | null;
  cartCount: number;
  wishlistIds: number[];
  unreadCount: number;
  loadingSession: boolean;
  searchOpen: boolean;
  setSearchOpen: (open: boolean) => void;
  refreshSession: () => Promise<void>;
  refreshCart: () => Promise<void>;
  quickAddToCart: (
    productId: number,
    size?: string,
    variantId?: number | null,
    quantity?: number
  ) => Promise<boolean>;
  toggleWishlist: (productId: number) => Promise<void>;
}

const StorefrontContext = createContext<StorefrontContextValue | null>(null);

export function StorefrontProvider({ children }: { children: ReactNode }) {
  const router = useRouter();
  const [auth, setAuth] = useState<AuthMeResponse | null>(null);
  const [cart, setCart] = useState<CartPayload | null>(null);
  const [wishlistIds, setWishlistIds] = useState<number[]>([]);
  const [loadingSession, setLoadingSession] = useState<boolean>(true);
  const [searchOpen, setSearchOpen] = useState<boolean>(false);

  const refreshCart = useCallback(async () => {
    try {
      const payload = await apiFetch<CartPayload>("/api/cart", {
        method: "GET",
        cache: "no-store",
      });
      setCart(payload);
    } catch {
      // Keep existing state if backend temporarily unreachable
    }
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
    } catch {
      setAuth(null);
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
          apiFetch<CartPayload>("/api/cart", {
            method: "GET",
            cache: "no-store",
          }),
        ]);
        if (!active) return;
        if (meRes.status === "fulfilled") {
          setAuth(meRes.value.data);
          setWishlistIds(meRes.value.data.wishlistProductIds || []);
        }
        if (cartRes.status === "fulfilled") {
          setCart(cartRes.value);
        }
      } finally {
        if (active) setLoadingSession(false);
      }
    }
    void bootstrap();
    return () => {
      active = false;
    };
  }, []);

  const quickAddToCart = useCallback(
    async (
      productId: number,
      size?: string,
      variantId?: number | null,
      quantity = 1
    ): Promise<boolean> => {
      try {
        const params = new URLSearchParams();
        params.set("productId", String(productId));
        params.set("quantity", String(quantity));
        if (size) params.set("size", size);
        if (variantId) params.set("variantId", String(variantId));

        const payload = await apiFetch<CartPayload>("/api/cart/add", {
          method: "POST",
          headers: { "Content-Type": "application/x-www-form-urlencoded" },
          body: params.toString(),
        });
        setCart(payload);

        if (payload.status === "OUT_OF_STOCK") {
          toast.error(payload.message);
          return false;
        }
        if (payload.status === "CAPPED_TO_STOCK") {
          toast.warning(payload.message);
          return true;
        }
        toast.success(payload.message || "Đã thêm sản phẩm vào giỏ hàng.");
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
    []
  );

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
        const res = await apiFetch<WishlistToggleDto>(
          `/api/wishlist/toggle/${productId}`,
          { method: "POST" }
        );
        setWishlistIds((prev) =>
          res.inWishlist
            ? Array.from(new Set([...prev, productId]))
            : prev.filter((id) => id !== productId)
        );
        toast.success(res.message);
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

  const cartCount = cart?.totalItems ?? auth?.cartItemCount ?? 0;
  const unreadCount = auth?.unreadNotificationCount ?? 0;

  return (
    <StorefrontContext.Provider
      value={{
        auth,
        cart,
        cartCount,
        wishlistIds,
        unreadCount,
        loadingSession,
        searchOpen,
        setSearchOpen,
        refreshSession,
        refreshCart,
        quickAddToCart,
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
