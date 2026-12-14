export type AdminRange = "7d" | "30d" | "12m";

export interface RevenuePoint {
  label: string;
  completedOrders: number;
  revenue: number;
}

export interface AdminTopProductDto {
  productId: number;
  productName: string;
  image: string;
  totalSold: number;
  totalRevenue: number;
}

export interface AdminLowStockProductDto {
  productId: number;
  productName: string;
  categoryName: string;
  stock: number;
  price: number;
  image: string;
  active: boolean;
}

export interface AdminOrderSummaryDto {
  orderId: number;
  orderDate: string;
  customerId: number | null;
  customerUsername: string;
  customerFullName: string;
  receiverName: string;
  receiverPhone: string;
  shippingAddress: string;
  paymentMethod: "COD" | "VIETQR" | "VNPAY" | string;
  paymentStatus: string;
  paymentStatusLabel: string;
  paymentTxnRef: string | null;
  paymentGatewayTransNo: string | null;
  paymentPaidAt: string | null;
  canAdminConfirmPayment: boolean;
  status: number;
  statusLabel: string;
  shippingFee: number;
  discountAmount: number;
  voucherCode: string | null;
  totalAmount: number;
  totalQuantity: number;
}

export interface AdminOrderDetailDto {
  orderId: number;
  orderDate: string;
  customerId: number | null;
  customerUsername: string;
  customerFullName: string;
  customerEmail: string;
  receiverName: string;
  receiverPhone: string;
  shippingAddress: string;
  note: string | null;
  paymentMethod: "COD" | "VIETQR" | "VNPAY" | string;
  paymentStatus: string;
  paymentStatusLabel: string;
  paymentTxnRef: string | null;
  paymentGatewayTransNo: string | null;
  paymentPaidAt: string | null;
  canAdminConfirmPayment: boolean;
  status: number;
  statusLabel: string;
  subtotalAmount: number;
  shippingFee: number;
  discountAmount: number;
  voucherCode: string | null;
  totalAmount: number;
  allowedNextStatuses: number[];
  items: {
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
  }[];
  timeline: {
    key: string;
    label: string;
    done: boolean;
    current: boolean;
    description: string;
  }[];
}

export interface AdminOrderStatusResponse {
  order: AdminOrderDetailDto;
  unpaidOnlineWarning: boolean;
}

export interface AdminDashboardDto {
  range: AdminRange;
  totalCompletedRevenue: number;
  periodRevenue: number;
  periodCompletedOrders: number;
  totalOrders: number;
  pendingOrders: number;
  shippingOrders: number;
  completedOrders: number;
  cancelledOrders: number;
  totalProducts: number;
  totalCustomers: number;
  lowStockCount: number;
  pendingStockAlertCount: number;
  totalReviewsCount: number;
  hiddenReviewsCount: number;
  revenueSeries: RevenuePoint[];
  topProducts: AdminTopProductDto[];
  lowStockProducts: AdminLowStockProductDto[];
  urgentOrders: AdminOrderSummaryDto[];
}

export interface AdminProductSummaryDto {
  productId: number;
  productName: string;
  categoryId: number | null;
  categoryName: string;
  price: number;
  stock: number;
  sizeList: string;
  sizes: string[];
  image: string;
  active: boolean;
  lowStock: boolean;
  createdAt: string;
}

export interface AdminVariantDto {
  variantId: number;
  sku: string;
  size: string;
  colorName: string;
  colorHex: string;
  stock: number;
  priceOverride: number | null;
  effectivePrice: number;
  active: boolean;
}

export interface AdminProductDetailDto {
  productId: number;
  productName: string;
  categoryId: number | null;
  categoryName: string;
  price: number;
  stock: number;
  sizeList: string;
  sizes: string[];
  description: string | null;
  image: string;
  active: boolean;
  createdAt: string;
  variants: AdminVariantDto[];
  galleryImages: {
    imageId: number | null;
    imageUrl: string;
    altText: string;
    sortOrder: number;
    primary: boolean;
  }[];
}

export interface AdminUserDto {
  userId: number;
  username: string;
  fullName: string;
  email: string;
  phone: string | null;
  role: number;
  roleName: "ADMIN" | "USER";
  active: boolean;
  loyaltyPoints: number;
  createdAt: string;
}

export interface AdminVoucherDto {
  voucherId: number;
  code: string;
  discountType: "FIXED" | "PERCENT" | string;
  discountValue: number;
  maxDiscount: number | null;
  minOrderAmount: number;
  usageLimit: number;
  usedCount: number;
  expiresAt: string | null;
  active: boolean;
  expired: boolean;
}

export interface AdminReviewDto {
  reviewId: number;
  productId: number | null;
  productName: string;
  productImage: string;
  userId: number | null;
  authorName: string;
  authorUsername: string;
  rating: number;
  comment: string;
  hidden: boolean;
  verifiedBuyer: boolean;
  createdAt: string;
}

export interface AdminStockAlertDto {
  alertId: number;
  productId: number;
  productName: string;
  productImage: string;
  productStock: number;
  size: string | null;
  colorName: string | null;
  email: string;
  status: "PENDING" | "NOTIFIED" | string;
  createdAt: string;
  notifiedAt: string | null;
}

export interface AdminStockAlertNotifyResponse {
  productId: number;
  notifiedCount: number;
}
