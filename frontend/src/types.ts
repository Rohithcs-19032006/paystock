export type OrderStatus =
  | 'PENDING'
  | 'STOCK_RESERVED'
  | 'CONFIRMED'
  | 'REJECTED'
  | 'PAYMENT_FAILED'
  | 'CANCELLED';

export interface ProductResponse {
  id: number;
  name: string;
  description: string | null;
  price: number;
  stock: number;
}

export interface ProductCreateRequest {
  name: string;
  description?: string;
  price: number;
  stock: number;
}

export interface StockUpdateRequest {
  stock: number;
}

export interface OrderItemRequest {
  productId: number;
  quantity: number;
}

export interface CreateOrderRequest {
  customerId: string;
  items: OrderItemRequest[];
}

export interface ItemResponse {
  productId: number;
  productName: string;
  unitPrice: number;
  quantity: number;
}

export interface StatusHistoryResponse {
  status: OrderStatus;
  changedAt: string;
  reason: string | null;
}

export interface OrderResponse {
  id: number;
  customerId: string;
  status: OrderStatus;
  totalAmount: number;
  createdAt: string;
  items: ItemResponse[];
  statusHistory: StatusHistoryResponse[];
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface ApiError {
  code: string;
  message: string;
  correlationId?: string;
  timestamp?: string;
}

export interface DevTokenResponse {
  token: string;
  subject: string;
  role: string;
}

export interface CartItem {
  product: ProductResponse;
  quantity: number;
}
