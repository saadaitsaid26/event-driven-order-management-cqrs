export type ProductStatus =
  | "AVAILABLE"
  | "OUT_OF_STOCK"
  | "IN_PRODUCTION"
  | "DISCONTINUED";

export type OrderStatus =
  | "CREATED"
  | "ACTIVATED"
  | "ABANDONED"
  | "IN_PREPARATION"
  | "SHIPPED"
  | "DELIVERED";

export type AppRole =
  | "USER"
  | "ORDER_MANAGER"
  | "INVENTORY_MANAGER"
  | "ADMIN";

export interface Customer {
  customerId: string;
  name: string;
  address: string;
  email: string;
  phone: string;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface CustomerPayload {
  name: string;
  address: string;
  email: string;
  phone: string;
}

export interface CustomerCommandResponse {
  customerId: string;
  status: string;
}

export interface Category {
  categoryId: string;
  name: string;
  description: string;
  createdAt: string;
  updatedAt: string;
}

export interface CategoryPayload {
  name: string;
  description: string;
}

export interface Product {
  productId: string;
  categoryId: string;
  categoryName: string;
  name: string;
  price: number;
  stockQuantity: number;
  status: ProductStatus;
  createdAt: string;
  updatedAt: string;
}

export interface CreateProductPayload {
  categoryId: string;
  name: string;
  price: number;
  stockQuantity: number;
  status?: ProductStatus;
}

export interface UpdateProductPayload {
  categoryId: string;
  name: string;
  price: number;
}

export interface AdjustStockPayload {
  delta: number;
  reason: string;
}

export interface ChangeProductStatusPayload {
  status: ProductStatus;
}

export interface InventoryCommandResponse {
  id: string;
  status: string;
}

export interface OrderSummary {
  orderId: string;
  customerId: string;
  customerName: string;
  orderDate: string;
  deliveryDate: string;
  deliveryAddress: string;
  status: OrderStatus;
  totalAmount: number;
  currency: string;
  lineCount: number;
  updatedAt: string;
}

export interface OrderLine {
  lineId: string;
  productId: string;
  productName: string;
  quantity: number;
  unitPrice: number;
  discountPercent: number;
  lineTotal: number;
}

export interface OrderDetail {
  orderId: string;
  customerId: string;
  customerName: string;
  orderDate: string;
  deliveryDate: string;
  deliveryAddress: string;
  status: OrderStatus;
  totalAmount: number;
  currency: string;
  failureReason: string | null;
  createdAt: string;
  updatedAt: string;
  lines: OrderLine[];
}

export interface OrderHistoryItem {
  historyId: number;
  eventId: string;
  orderId: string;
  eventType: string;
  occurredAt: string;
  description: string;
}

export interface OrderLineRequest {
  productId: string;
  quantity: number;
  discountPercent: number;
}

export interface CreateOrderPayload {
  customerId: string;
  orderDate?: string;
  deliveryDate?: string;
  deliveryAddress: string;
  lines: OrderLineRequest[];
}

export interface OrderCommandResponse {
  orderId: string;
  status: string;
}

export interface OrderWindow {
  windowStart: string | null;
  windowEnd: string | null;
  orderCount: number;
  totalAmount: number;
  currency: string;
  updatedAt: string | null;
}
