import React, { useState, useEffect } from 'react';
import { api, ApiClientError } from './api';
import { OrderResponse, ProductCreateRequest, ProductResponse } from './types';

interface AdminViewProps {
  token: string;
}

export const AdminView: React.FC<AdminViewProps> = ({ token }) => {
  const [activeTab, setActiveTab] = useState<'products' | 'orders'>('products');
  const [products, setProducts] = useState<ProductResponse[]>([]);
  const [orders, setOrders] = useState<OrderResponse[]>([]);
  const [selectedOrder, setSelectedOrder] = useState<OrderResponse | null>(null);

  // New product form
  const [newProduct, setNewProduct] = useState<ProductCreateRequest>({
    name: '',
    description: '',
    price: 9.99,
    stock: 50,
  });

  // Stock edit state
  const [editingStockId, setEditingStockId] = useState<number | null>(null);
  const [stockValue, setStockValue] = useState<number>(0);

  const [message, setMessage] = useState<{ type: 'error' | 'success'; text: string } | null>(null);
  const [loading, setLoading] = useState(false);

  const fetchProducts = async () => {
    try {
      const data = await api.listProducts(token);
      setProducts(data);
    } catch (err: unknown) {
      handleError(err);
    }
  };

  const fetchOrders = async () => {
    try {
      const data = await api.listOrders(token, 0, 50);
      setOrders(data.content);
    } catch (err: unknown) {
      handleError(err);
    }
  };

  useEffect(() => {
    fetchProducts();
    fetchOrders();
  }, [token]);

  const handleError = (err: unknown) => {
    if (err instanceof ApiClientError) {
      setMessage({ type: 'error', text: `[${err.code}] ${err.message}` });
    } else {
      setMessage({ type: 'error', text: err instanceof Error ? err.message : 'Operation failed' });
    }
  };

  const handleCreateProduct = async (e: React.FormEvent) => {
    e.preventDefault();
    setMessage(null);
    setLoading(true);
    try {
      await api.createProduct(newProduct, token);
      setMessage({ type: 'success', text: `Product "${newProduct.name}" created successfully` });
      setNewProduct({ name: '', description: '', price: 9.99, stock: 50 });
      await fetchProducts();
    } catch (err: unknown) {
      handleError(err);
    } finally {
      setLoading(false);
    }
  };

  const handleUpdateStock = async (productId: number) => {
    setMessage(null);
    try {
      await api.updateStock(productId, { stock: stockValue }, token);
      setMessage({ type: 'success', text: `Stock updated for product #${productId}` });
      setEditingStockId(null);
      await fetchProducts();
    } catch (err: unknown) {
      handleError(err);
    }
  };

  return (
    <div>
      <div className="nav-tabs">
        <button
          className={`nav-btn ${activeTab === 'products' ? 'active' : ''}`}
          onClick={() => setActiveTab('products')}
        >
          Product Management &amp; Stock
        </button>
        <button
          className={`nav-btn ${activeTab === 'orders' ? 'active' : ''}`}
          onClick={() => setActiveTab('orders')}
        >
          All System Orders ({orders.length})
        </button>
      </div>

      {message && (
        <div className={`alert ${message.type === 'error' ? 'alert-error' : 'alert-success'}`}>
          {message.text}
        </div>
      )}

      {activeTab === 'products' && (
        <div className="grid-2">
          <div className="card">
            <h3 className="card-title">Add New Product</h3>
            <form onSubmit={handleCreateProduct}>
              <div className="form-group">
                <label>Name</label>
                <input
                  required
                  type="text"
                  value={newProduct.name}
                  onChange={(e) => setNewProduct({ ...newProduct, name: e.target.value })}
                  placeholder="e.g. Mechanical Keyboard"
                />
              </div>
              <div className="form-group">
                <label>Description</label>
                <textarea
                  rows={2}
                  value={newProduct.description}
                  onChange={(e) => setNewProduct({ ...newProduct, description: e.target.value })}
                  placeholder="e.g. RGB gaming keyboard"
                />
              </div>
              <div className="form-group">
                <label>Price ($)</label>
                <input
                  required
                  type="number"
                  step="0.01"
                  min="0"
                  value={newProduct.price}
                  onChange={(e) =>
                    setNewProduct({ ...newProduct, price: parseFloat(e.target.value) || 0 })
                  }
                />
              </div>
              <div className="form-group">
                <label>Stock</label>
                <input
                  required
                  type="number"
                  min="0"
                  value={newProduct.stock}
                  onChange={(e) =>
                    setNewProduct({ ...newProduct, stock: parseInt(e.target.value, 10) || 0 })
                  }
                />
              </div>
              <button type="submit" className="btn-primary" disabled={loading}>
                {loading ? 'Creating...' : 'Create Product'}
              </button>
            </form>
          </div>

          <div className="card">
            <div className="card-title">
              <span>Inventory &amp; Stock Levels</span>
              <button className="btn-secondary btn-sm" onClick={fetchProducts}>
                Refresh
              </button>
            </div>
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Name</th>
                  <th>Price</th>
                  <th>Stock</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {products.map((p) => (
                  <tr key={p.id}>
                    <td>#{p.id}</td>
                    <td>{p.name}</td>
                    <td>${p.price.toFixed(2)}</td>
                    <td>
                      {editingStockId === p.id ? (
                        <input
                          type="number"
                          style={{ width: 80 }}
                          value={stockValue}
                          onChange={(e) => setStockValue(parseInt(e.target.value, 10) || 0)}
                        />
                      ) : (
                        <span className={`stock-pill ${p.stock > 0 ? 'stock-in' : 'stock-out'}`}>
                          {p.stock}
                        </span>
                      )}
                    </td>
                    <td>
                      {editingStockId === p.id ? (
                        <div style={{ display: 'flex', gap: 4 }}>
                          <button
                            className="btn-primary btn-sm"
                            onClick={() => handleUpdateStock(p.id)}
                          >
                            Save
                          </button>
                          <button
                            className="btn-secondary btn-sm"
                            onClick={() => setEditingStockId(null)}
                          >
                            Cancel
                          </button>
                        </div>
                      ) : (
                        <button
                          className="btn-secondary btn-sm"
                          onClick={() => {
                            setEditingStockId(p.id);
                            setStockValue(p.stock);
                          }}
                        >
                          Edit Stock
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {activeTab === 'orders' && (
        <div className="grid-2">
          <div className="card">
            <div className="card-title">
              <span>All Orders (System-Wide)</span>
              <button className="btn-secondary btn-sm" onClick={fetchOrders}>
                Refresh
              </button>
            </div>
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Customer</th>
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
                    <td>{o.customerId}</td>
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
                        Details
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <div className="card">
            <h3 className="card-title">Order Audit</h3>
            {selectedOrder ? (
              <div>
                <p>
                  <strong>Order ID:</strong> #{selectedOrder.id}
                </p>
                <p>
                  <strong>Customer:</strong> {selectedOrder.customerId}
                </p>
                <p>
                  <strong>Total:</strong> ${selectedOrder.totalAmount.toFixed(2)}
                </p>
                <p style={{ marginTop: 8 }}>
                  <strong>Current Status:</strong>{' '}
                  <span className={`status-badge status-${selectedOrder.status}`}>
                    {selectedOrder.status}
                  </span>
                </p>
                <div style={{ marginTop: 12 }}>
                  <strong>Items:</strong>
                  <ul>
                    {selectedOrder.items.map((item, i) => (
                      <li key={i} style={{ fontSize: '0.85rem' }}>
                        {item.productName} (x{item.quantity}) - ${item.unitPrice.toFixed(2)}
                      </li>
                    ))}
                  </ul>
                </div>
                <div style={{ marginTop: 16 }}>
                  <strong>Audit History:</strong>
                  <ul className="timeline">
                    {selectedOrder.statusHistory.map((h, i) => (
                      <li key={i} className="timeline-item">
                        <div className="timeline-dot" />
                        <div className="timeline-desc">
                          <span className={`status-badge status-${h.status}`}>{h.status}</span>{' '}
                          {h.reason && ` - ${h.reason}`}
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
              <p style={{ color: 'var(--text-muted)' }}>Select an order to view audit logs.</p>
            )}
          </div>
        </div>
      )}
    </div>
  );
};
