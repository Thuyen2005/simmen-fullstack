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

export interface VoucherCheckDto {
  valid: boolean;
  code: string;
  discountAmount: number;
  shippingFee: number;
  finalTotal: number;
  message: string;
}

export interface OrderItemDto {
  detailId: number;
  productId: number;
  productName: string;
  image: string;
  variantId: number | null;
  colorName: string | null;
  size: string | null;
  sku: string | null;
  quantity: number;
  unitPrice: number;
  subTotal: number;
}

export interface OrderTimelineStepDto {
  key: string;
  label: string;
  done: boolean;
  current: boolean;
  description: string;
}

export interface OrderSummaryDto {
  orderId: number;
  orderDate: string;
  receiverName: string;
  receiverPhone: string;
  shippingAddress: string;
  paymentMethod: "COD" | "VIETQR" | "VNPAY" | string;
  paymentStatus: string;
  paymentStatusLabel: string;
  status: number;
  statusLabel: string;
  shippingFee: number;
  discountAmount: number;
  voucherCode: string | null;
  totalAmount: number;
  totalQuantity: number;
  cancellable: boolean;
  onlinePending: boolean;
}

export interface OrderDetailDto {
  orderId: number;
  orderDate: string;
  receiverName: string;
  receiverPhone: string;
  shippingAddress: string;
  note: string | null;
  paymentMethod: "COD" | "VIETQR" | "VNPAY" | string;
  paymentStatus: string;
  paymentStatusLabel: string;
  status: number;
  statusLabel: string;
  subtotalAmount: number;
  shippingFee: number;
  discountAmount: number;
  voucherCode: string | null;
  totalAmount: number;
  cancellable: boolean;
  onlinePending: boolean;
  paymentPagePath: string | null;
  items: OrderItemDto[];
  timeline: OrderTimelineStepDto[];
}

export interface OrderHistoryPageResponse {
  page: PageResponse<OrderSummaryDto>;
  statusCounts: {
    pending: number;
    shipping: number;
    completed: number;
    cancelled: number;
    [key: string]: number;
  };
}

export interface ReorderResultDto {
  addedItems: number;
  skippedItems: number;
  cartCount: number;
  message: string;
  warnings: string[];
}

export interface OrderTrackDto {
  orderId: number;
  orderDate: string;
  maskedReceiverName: string;
  maskedReceiverPhone: string;
  maskedShippingAddress: string;
  paymentMethod: string;
  paymentStatus: string;
  paymentStatusLabel: string;
  status: number;
  statusLabel: string;
  shippingFee: number;
  discountAmount: number;
  totalAmount: number;
  totalItemsCount: number;
  timeline: OrderTimelineStepDto[];
  items: OrderItemDto[];
}

export interface PaymentConfigDto {
  vietqrEnabled: boolean;
  vnpayEnabled: boolean;
  sandboxConfirmEnabled: boolean;
  vietqrWebhookConfigured: boolean;
  vietqrBankId: string;
}

export interface PaymentInfoDto {
  orderId: number;
  txnRef: string;
  provider: string;
  amount: number;
  paymentStatus: string;
  paymentStatusLabel: string;
  txStatus: string;
  orderStatus: number;
  orderStatusLabel: string;
  expiresAt: string;
  expiresAtEpochMs: number;
  paidAt: string | null;
  gatewayTransNo: string | null;
  vietqrImageUrl: string;
  vietqrBankId: string;
  vietqrAccountNo: string;
  vietqrAccountName: string;
  vnpayUrl: string;
  sandboxConfirmEnabled: boolean;
  vnpayEnabled: boolean;
  vietqrWebhookConfigured: boolean;
}

export interface PaymentStatusPollDto {
  orderId: number;
  orderStatus: number;
  paymentStatus: string;
  paymentStatusLabel: string;
}

export interface VnpayVerifyDto {
  orderId: number | null;
  paid: boolean;
  rspCode: string;
  message: string;
  paymentStatus: string | null;
  orderStatus: number | null;
}

export interface AddressDto {
  addressId: number;
  label: string;
  receiverName: string;
  receiverPhone: string;
  addressLine: string;
  isDefault: boolean;
  createdAt: string;
}

export interface LoyaltyTransactionDto {
  txId: number;
  orderId: number | null;
  pointsDelta: number;
  reason: string;
  createdAt: string;
}

export interface LoyaltySummaryDto {
  loyaltyPoints: number;
  loyaltyTier: "Standard" | "Silver" | "Gold" | "VIP";
  pointsToRedeemVoucher: number;
  redeemVoucherAmount: number;
  redeemVoucherMinOrder: number;
  canRedeem: boolean;
  transactions: LoyaltyTransactionDto[];
}

export interface LoyaltyRedeemResponse {
  voucher: PublicVoucherDto;
  remainingPoints: number;
  loyaltyTier: "Standard" | "Silver" | "Gold" | "VIP";
  message: string;
}

export interface NotificationDto {
  notificationId: number;
  title: string;
  message: string;
  type: string;
  linkUrl: string | null;
  isRead: boolean;
  createdAt: string;
}

export interface NotificationsResponse {
  page: PageResponse<NotificationDto>;
  unreadCount: number;
}

export interface MyReviewDto {
  reviewId: number;
  productId: number | null;
  productName: string;
  productImage: string;
  rating: number;
  comment: string;
  createdAt: string;
  verifiedBuyer: boolean;
}

export interface PendingReviewProductDto {
  productId: number;
  productName: string;
  productImage: string;
  lastOrderId: number | null;
  lastOrderDate: string | null;
}

export interface AccountReviewsResponse {
  reviews: MyReviewDto[];
  pendingProducts: PendingReviewProductDto[];
}

export interface StockAlertResponse {
  alertId: number;
  productId: number;
  size: string | null;
  colorName: string | null;
  email: string;
  status: string;
  alreadySubscribed: boolean;
}
