import React, { useState, useEffect } from 'react';
import { api, ApiClientError } from './api';
import { CartItem, OrderResponse, ProductResponse } from './types';

interface CustomerViewProps {
  token: string;
  customerId: string;
  onRefreshProductsTrigger?: number;
}

export const CustomerView: React.FC<CustomerViewProps> = ({ token, customerId }) => {
  const [activeTab, setActiveTab] = useState<'products' | 'cart' | 'orders'>('products');
  const [products, setProducts] = useState<ProductResponse[]>([]);
  const [cart, setCart] = useState<CartItem[]>([]);
  const [orders, setOrders] = useState<OrderResponse[]>([]);
  const [selectedOrder, setSelectedOrder] = useState<OrderResponse | null>(null);

  const [loadingProducts, setLoadingProducts] = useState(false);
  const [submittingOrder, setSubmittingOrder] = useState(false);
  const [orderError, setOrderError] = useState<string | null>(null);
  const [orderSuccess, setOrderSuccess] = useState<string | null>(null);
  const [cancelError, setCancelError] = useState<string | null>(null);

  const fetchProducts = async () => {
    setLoadingProducts(true);
    try {
      const data = await api.listProducts(token);
      setProducts(data);
    } catch (err: unknown) {
      console.error('Failed to load products', err);
    } finally {
      setLoadingProducts(false);
    }
  };

  const fetchOrders = async () => {
    try {
      const data = await api.listOrders(token, 0, 50);
      setOrders(data.content);
      if (selectedOrder) {
        const updated = data.content.find((o) => o.id === selectedOrder.id);
        if (updated) setSelectedOrder(updated);
      }
    } catch (err: unknown) {
      console.error('Failed to load orders', err);
    }
  };

  useEffect(() => {
    fetchProducts();
    fetchOrders();
  }, [token]);

  // Auto-refresh pending orders every 2 seconds until terminal state
  useEffect(() => {
    const hasPending =
      (selectedOrder && (selectedOrder.status === 'PENDING' || selectedOrder.status === 'STOCK_RESERVED')) ||
      orders.some((o) => o.status === 'PENDING' || o.status === 'STOCK_RESERVED');

    if (!hasPending) return;

    const interval = setInterval(async () => {
      await fetchOrders();
      if (selectedOrder) {
        try {
          const fresh = await api.getOrder(selectedOrder.id, token);
          setSelectedOrder(fresh);
          // If status transitioned to terminal, re-fetch products to reflect updated/restored stock
          if (fresh.status !== 'PENDING' && fresh.status !== 'STOCK_RESERVED') {
            fetchProducts();
          }
        } catch {
          // ignore poller error
        }
      }
    }, 2000);

    return () => clearInterval(interval);
  }, [orders, selectedOrder, token]);

  const addToCart = (product: ProductResponse) => {
    setCart((prev) => {
      const existing = prev.find((item) => item.product.id === product.id);
      if (existing) {
        return prev.map((item) =>
          item.product.id === product.id
            ? { ...item, quantity: item.quantity + 1 }
            : item
        );
      }
      return [...prev, { product, quantity: 1 }];
    });
  };

  const updateCartQuantity = (productId: number, delta: number) => {
    setCart((prev) => {
      return prev
        .map((item) => {
          if (item.product.id === productId) {
            const newQty = item.quantity + delta;
            return newQty > 0 ? { ...item, quantity: newQty } : null;
          }
          return item;
        })
        .filter(Boolean) as CartItem[];
    });
  };

  const handleCheckout = async () => {
    if (cart.length === 0) return;
    setSubmittingOrder(true);
    setOrderError(null);
    setOrderSuccess(null);

    try {
      const req = {
        customerId,
        items: cart.map((item) => ({
          productId: item.product.id,
          quantity: item.quantity,
        })),
      };

      const res = await api.createOrder(req, token);
      setOrderSuccess(`Order #${res.orderId} placed successfully! Processing saga...`);
      setCart([]);
      await fetchOrders();
      const freshOrder = await api.getOrder(res.orderId, token);
      setSelectedOrder(freshOrder);
      setActiveTab('orders');
    } catch (err: unknown) {
      if (err instanceof ApiClientError) {
        if (err.code === 'INVENTORY_UNAVAILABLE') {
          setOrderError(`Inventory Unavailable: ${err.message}`);
        } else if (err.code === 'PAYMENT_FAILED') {
          setOrderError(`Payment declined, your stock reservation was released: ${err.message}`);
        } else {
          setOrderError(`Order failed [${err.code}]: ${err.message}`);
        }
      } else {
        setOrderError(err instanceof Error ? err.message : 'Failed to place order');
      }
      fetchProducts(); // Refresh stock in case of rollback
    } finally {
      setSubmittingOrder(false);
    }
  };

  const handleCancelOrder = async (orderId: number) => {
    setCancelError(null);
    try {
      await api.cancelOrder(orderId, token);
      await fetchOrders();
      const updated = await api.getOrder(orderId, token);
      setSelectedOrder(updated);
      fetchProducts(); // Stock restored
    } catch (err: unknown) {
      if (err instanceof ApiClientError) {
        setCancelError(`Cannot cancel: ${err.message}`);
      } else {
        setCancelError(err instanceof Error ? err.message : 'Cancel failed');
      }
    }
  };

  const cartTotal = cart.reduce(
    (sum, item) => sum + item.product.price * item.quantity,
    0
  );

  return (
    <div>
      <div className="nav-tabs">
        <button
          className={`nav-btn ${activeTab === 'products' ? 'active' : ''}`}
          onClick={() => setActiveTab('products')}
        >
          Products
        </button>
        <button
          className={`nav-btn ${activeTab === 'cart' ? 'active' : ''}`}
          onClick={() => setActiveTab('cart')}
        >
          Cart ({cart.reduce((c, i) => c + i.quantity, 0)})
        </button>
        <button
          className={`nav-btn ${activeTab === 'orders' ? 'active' : ''}`}
          onClick={() => setActiveTab('orders')}
        >
          My Orders ({orders.length})
        </button>
      </div>

      {activeTab === 'products' && (
        <div className="card">
          <div className="card-title">
            <span>Available Products</span>
            <button className="btn-secondary btn-sm" onClick={fetchProducts} disabled={loadingProducts}>
              Refresh Stock
            </button>
          </div>
          {loadingProducts ? (
            <p>Loading catalog...</p>
          ) : (
            <div className="grid-products">
              {products.map((p) => (
                <div key={p.id} className="product-item">
                  <div>
                    <div className="product-name">{p.name}</div>
                    <div className="product-desc">{p.description || 'No description'}</div>
                  </div>
                  <div>
                    <div className="product-price-stock">
                      <strong>${p.price.toFixed(2)}</strong>
                      <span className={`stock-pill ${p.stock > 0 ? 'stock-in' : 'stock-out'}`}>
                        {p.stock > 0 ? `${p.stock} in stock` : 'Out of stock'}
                      </span>
                    </div>
                    <button
                      className="btn-primary"
                      style={{ width: '100%' }}
                      disabled={p.stock <= 0}
                      onClick={() => addToCart(p)}
                    >
                      Add to Cart
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {activeTab === 'cart' && (
        <div className="card">
          <h3 className="card-title">Shopping Cart &amp; Checkout</h3>

          {orderError && <div className="alert alert-error">{orderError}</div>}
          {orderSuccess && <div className="alert alert-success">{orderSuccess}</div>}

          {cart.length === 0 ? (
            <p style={{ color: 'var(--text-muted)' }}>Your cart is empty.</p>
          ) : (
            <div>
              <table>
                <thead>
                  <tr>
                    <th>Product</th>
                    <th>Price</th>
                    <th>Quantity</th>
                    <th>Subtotal</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {cart.map((item) => (
                    <tr key={item.product.id}>
                      <td>{item.product.name}</td>
                      <td>${item.product.price.toFixed(2)}</td>
                      <td>{item.quantity}</td>
                      <td>${(item.product.price * item.quantity).toFixed(2)}</td>
                      <td>
                        <button
                          className="btn-secondary btn-sm"
                          onClick={() => updateCartQuantity(item.product.id, -1)}
                          style={{ marginRight: 4 }}
                        >
                          -
                        </button>
                        <button
                          className="btn-secondary btn-sm"
                          onClick={() => updateCartQuantity(item.product.id, 1)}
                        >
                          +
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>

              <div
                style={{
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  marginTop: 20,
                  borderTop: '1px solid var(--border)',
                  paddingTop: 16,
                }}
              >
                <div>
                  <strong>Total: ${cartTotal.toFixed(2)}</strong>
                </div>
                <button
                  className="btn-primary"
                  disabled={submittingOrder}
                  onClick={handleCheckout}
                >
                  {submittingOrder ? 'Placing Order...' : 'Submit Order'}
                </button>
              </div>
            </div>
          )}
        </div>
      )}

      {activeTab === 'orders' && (
        <div className="grid-2">
          <div className="card">
            <div className="card-title">
              <span>My Orders</span>
              <button className="btn-secondary btn-sm" onClick={fetchOrders}>
                Refresh
              </button>
            </div>
            {orders.length === 0 ? (
              <p style={{ color: 'var(--text-muted)' }}>No orders placed yet.</p>
            ) : (
              <table>
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Date</th>
                    <th>Total</th>
                    <th>Status</th>
                    <th>Action</th>
                  </tr>
                </thead>
                <tbody>
                  {orders.map((o) => (
                    <tr
                      key={o.id}
                      style={{
                        cursor: 'pointer',
                        backgroundColor: selectedOrder?.id === o.id ? '#f1f5f9' : 'transparent',
                      }}
                      onClick={() => setSelectedOrder(o)}
                    >
                      <td>#{o.id}</td>
                      <td>{new Date(o.createdAt).toLocaleTimeString()}</td>
                      <td>${o.totalAmount.toFixed(2)}</td>
                      <td>
                        <span className={`status-badge status-${o.status}`}>{o.status}</span>
                      </td>
                      <td>
                        <button
                          className="btn-secondary btn-sm"
                          onClick={(e) => {
                            e.stopPropagation();
                            setSelectedOrder(o);
                          }}
                        >
                          View
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>

          <div className="card">
            <h3 className="card-title">Order Details</h3>
            {cancelError && <div className="alert alert-error">{cancelError}</div>}

            {selectedOrder ? (
              <div>
                <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 12 }}>
                  <div>
                    <strong>Order #{selectedOrder.id}</strong>
                    <div style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
                      Customer: {selectedOrder.customerId}
                    </div>
                  </div>
                  <div>
                    <span className={`status-badge status-${selectedOrder.status}`}>
                      {selectedOrder.status}
                    </span>
                  </div>
                </div>

                <div style={{ marginBottom: 16 }}>
                  <strong>Items:</strong>
                  <ul>
                    {selectedOrder.items.map((item, idx) => (
                      <li key={idx} style={{ fontSize: '0.875rem', marginTop: 4 }}>
                        {item.productName} &times; {item.quantity} (@ ${item.unitPrice.toFixed(2)})
                      </li>
                    ))}
                  </ul>
                  <div style={{ marginTop: 8 }}>
                    <strong>Total Amount:</strong> ${selectedOrder.totalAmount.toFixed(2)}
                  </div>
                </div>

                {selectedOrder.status === 'CONFIRMED' && (
                  <div style={{ marginBottom: 16 }}>
                    <button
                      className="btn-danger btn-sm"
                      onClick={() => handleCancelOrder(selectedOrder.id)}
                    >
                      Cancel Order &amp; Request Refund
                    </button>
                  </div>
                )}

                <div>
                  <strong>Saga Status History Timeline:</strong>
                  <ul className="timeline">
                    {selectedOrder.statusHistory.map((h, i) => (
                      <li key={i} className="timeline-item">
                        <div className="timeline-dot" />
                        <div className="timeline-desc">
                          <span className={`status-badge status-${h.status}`}>{h.status}</span>{' '}
                          {h.reason && <span style={{ marginLeft: 6 }}>({h.reason})</span>}
                        </div>
                        <div className="timeline-time">
                          {new Date(h.changedAt).toLocaleString()}
                        </div>
                      </li>
                    ))}
                  </ul>
                </div>
              </div>
            ) : (
              <p style={{ color: 'var(--text-muted)' }}>Select an order to view details.</p>
            )}
          </div>
        </div>
      )}
    </div>
  );
};
