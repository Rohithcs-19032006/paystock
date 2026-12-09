import {
  ApiError,
  CreateOrderRequest,
  DevTokenResponse,
  OrderResponse,
  PageResponse,
  ProductCreateRequest,
  ProductResponse,
  StockUpdateRequest,
} from './types';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';

export class ApiClientError extends Error {
  code: string;
  correlationId?: string;
  status: number;
  apiError?: ApiError;

  constructor(status: number, message: string, code: string, correlationId?: string, apiError?: ApiError) {
    super(message);
    this.name = 'ApiClientError';
    this.status = status;
    this.code = code;
    this.correlationId = correlationId;
    this.apiError = apiError;
  }
}

let onUnauthorizedCallback: (() => void) | null = null;

export function setOnUnauthorized(callback: () => void) {
  onUnauthorizedCallback = callback;
}

export function parseJwtPayload(token: string): { sub?: string; roles?: string[]; exp?: number } | null {
  try {
    const parts = token.split('.');
    if (parts.length < 2) return null;
    const base64Url = parts[1];
    const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
    const jsonPayload = decodeURIComponent(
      atob(base64)
        .split('')
        .map((c) => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2))
        .join('')
    );
    return JSON.parse(jsonPayload);
  } catch {
    return null;
  }
}

async function request<T>(
  path: string,
  options: RequestInit = {},
  token: string | null = null
): Promise<T> {
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...(options.headers as Record<string, string>),
  };

  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  const url = `${API_BASE_URL}${path}`;
  const response = await fetch(url, {
    ...options,
    headers,
  });

  if (response.status === 401) {
    if (onUnauthorizedCallback) {
      onUnauthorizedCallback();
    }
    throw new ApiClientError(401, 'Unauthorized or session expired', 'UNAUTHORIZED');
  }

  if (response.status === 204) {
    return null as unknown as T;
  }

  const contentType = response.headers.get('content-type');
  const isJson = contentType && contentType.includes('application/json');

  if (!response.ok) {
    if (isJson) {
      const errBody = (await response.json()) as ApiError;
      throw new ApiClientError(
        response.status,
        errBody.message || 'Request failed',
        errBody.code || 'ERROR',
        errBody.correlationId,
        errBody
      );
    } else {
      const text = await response.text();
      throw new ApiClientError(response.status, text || response.statusText, 'ERROR');
    }
  }

  if (isJson) {
    return (await response.json()) as T;
  }
  return null as unknown as T;
}

export const api = {
  checkDevTokenEndpoint: async (): Promise<boolean> => {
    try {
      const res = await fetch(`${API_BASE_URL}/dev/token?role=CUSTOMER`, { method: 'GET' });
      return res.status !== 404;
    } catch {
      return false;
    }
  },

  getDevToken: async (role: 'CUSTOMER' | 'ADMIN', subject = 'test-user'): Promise<DevTokenResponse> => {
    return request<DevTokenResponse>(`/dev/token?subject=${encodeURIComponent(subject)}&role=${role}`);
  },

  listProducts: async (token?: string | null): Promise<ProductResponse[]> => {
    return request<ProductResponse[]>('/api/products', { method: 'GET' }, token);
  },

  getProduct: async (id: number, token?: string | null): Promise<ProductResponse> => {
    return request<ProductResponse>(`/api/products/${id}`, { method: 'GET' }, token);
  },

  createProduct: async (req: ProductCreateRequest, token: string): Promise<ProductResponse> => {
    return request<ProductResponse>(
      '/api/products',
      {
        method: 'POST',
        body: JSON.stringify(req),
      },
      token
    );
  },

  updateStock: async (id: number, req: StockUpdateRequest, token: string): Promise<ProductResponse> => {
    return request<ProductResponse>(
      `/api/products/${id}/stock`,
      {
        method: 'PUT',
        body: JSON.stringify(req),
      },
      token
    );
  },

  createOrder: async (req: CreateOrderRequest, token: string): Promise<{ orderId: number }> => {
    return request<{ orderId: number }>(
      '/api/orders',
      {
        method: 'POST',
        body: JSON.stringify(req),
      },
      token
    );
  },

  getOrder: async (id: number, token: string): Promise<OrderResponse> => {
    return request<OrderResponse>(`/api/orders/${id}`, { method: 'GET' }, token);
  },

  listOrders: async (
    token: string,
    page = 0,
    size = 20,
    status?: string
  ): Promise<PageResponse<OrderResponse>> => {
    let url = `/api/orders?page=${page}&size=${size}`;
    if (status) {
      url += `&status=${encodeURIComponent(status)}`;
    }
    return request<PageResponse<OrderResponse>>(url, { method: 'GET' }, token);
  },

  cancelOrder: async (id: number, token: string): Promise<void> => {
    return request<void>(`/api/orders/${id}/cancel`, { method: 'POST' }, token);
  },
};
