export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
}

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
  hasNext: boolean;
  hasPrevious: boolean;
}

export interface ProblemDetail {
  type?: string;
  title?: string;
  status: number;
  detail?: string;
  instance?: string;
  error?: string;
  timestamp?: string;
  fieldErrors?: Record<string, string>;
  captchaRequired?: boolean;
  remainingAttemptsBeforeCaptcha?: number;
  message?: string;
}

export interface CsrfTokenResponse {
  token: string;
  headerName: string;
  parameterName: string;
}

export interface AuthUserDto {
  userId: number;
  username: string;
  fullName: string;
  email: string;
  phone: string | null;
  address: string | null;
  role: number;
  roleName: "ADMIN" | "USER";
  loyaltyPoints: number;
  loyaltyTier: "Standard" | "Silver" | "Gold" | "VIP";
}

export interface AuthMeResponse {
  authenticated: boolean;
  user: AuthUserDto | null;
  cartItemCount: number;
  unreadNotificationCount: number;
  wishlistProductIds: number[];
  captchaRequired: boolean;
}

export interface CategoryDto {
  categoryId: number;
  categoryName: string;
  description: string | null;
  productCount: number;
  coverImage: string;
}

export interface PublicVoucherDto {
  voucherId: number;
  code: string;
  discountType: "FIXED" | "PERCENT" | string;
  discountValue: number;
  maxDiscount: number | null;
  minOrderAmount: number | null;
  usageLimit: number | null;
  usedCount: number | null;
  expiresAt: string | null;
}

export interface ProductSummaryDto {
  productId: number;
  productName: string;
  price: number;
  stock: number;
  sizes: string[];
  image: string;
  categoryId: number | null;
  categoryName: string;
  inStock: boolean;
  createdAt: string;
}

export interface ProductVariantDto {
  variantId: number;
  sku: string;
  size: string;
  colorName: string;
  colorHex: string;
  stock: number;
  effectivePrice: number;
}

export interface ProductImageDto {
  imageId: number | null;
  imageUrl: string;
  altText: string;
  sortOrder: number;
  primary: boolean;
}

export interface ProductReviewDto {
  reviewId: number;
  authorName: string;
  rating: number;
  comment: string;
  createdAt: string;
  verifiedBuyer: boolean;
}

export interface RatingStatsDto {
  averageRating: number;
  totalReviews: number;
  starCounts: Record<string, number>;
}

export interface HomeCatalogResponse {
  featuredProducts: ProductSummaryDto[];
  newestProducts: ProductSummaryDto[];
  bestSellingProducts: ProductSummaryDto[];
  categories: CategoryDto[];
  activeVouchers: PublicVoucherDto[];
  freeshipThreshold: number;
}

export interface ProductCatalogResponse {
  products: PageResponse<ProductSummaryDto>;
  availableSizes: string[];
}

export interface ProductDetailResponse {
  productId: number;
  productName: string;
  price: number;
  stock: number;
  sizes: string[];
  image: string;
  description: string | null;
  categoryId: number | null;
  categoryName: string;
  inStock: boolean;
  createdAt: string;
  variants: ProductVariantDto[];
  galleryImages: ProductImageDto[];
  ratingStats: RatingStatsDto;
  reviews: PageResponse<ProductReviewDto>;
  relatedProducts: ProductSummaryDto[];
}

export interface ProductSuggestDto {
  productId: number;
  productName: string;
  price: number;
  image: string;
  categoryName: string;
}

export interface ProductQuickViewDto {
  productId: number;
  productName: string;
  price: number;
  stock: number;
  sizes: string[];
  image: string;
  description: string | null;
  categoryName: string;
  variants: ProductVariantDto[];
}

export interface CartItemDto {
  key: string;
  productId: number;
  variantId: number | null;
  productName: string;
  image: string;
  size: string;
  colorName: string;
  price: number;
  quantity: number;
  stock: number;
  subTotal: number;
}

export interface CartPayload {
  status: string;
  message: string;
  totalItems: number;
  totalAmount: number;
  shippingFee: number;
  freeshipThreshold: number;
  remainingForFreeship: number;
  freeshipPercent: number;
  items: CartItemDto[];
  syncNotices: string[];
}

export interface WishlistToggleDto {
  inWishlist: boolean;
  totalCount?: number;
  message: string;
}
