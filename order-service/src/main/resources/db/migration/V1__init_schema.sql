CREATE TABLE products (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(255) NOT NULL,
    description TEXT,
    price       DECIMAL(19, 2) NOT NULL,
    stock       INTEGER NOT NULL,
    version     BIGINT
);

CREATE TABLE orders (
    id            BIGSERIAL PRIMARY KEY,
    customer_id   VARCHAR(255) NOT NULL,
    status        VARCHAR(50) NOT NULL,
    total_amount  DECIMAL(19, 2) NOT NULL,
    created_at    TIMESTAMP NOT NULL
);

CREATE TABLE order_items (
    id            BIGSERIAL PRIMARY KEY,
    order_id      BIGINT NOT NULL,
    product_id    BIGINT NOT NULL,
    product_name  VARCHAR(255) NOT NULL,
    unit_price    DECIMAL(19, 2) NOT NULL,
    quantity      INTEGER NOT NULL,
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE
);

CREATE TABLE order_status_history (
    id          BIGSERIAL PRIMARY KEY,
    order_id    BIGINT NOT NULL,
    status      VARCHAR(50) NOT NULL,
    changed_at  TIMESTAMP NOT NULL,
    reason      TEXT,
    CONSTRAINT fk_status_history_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE
);

CREATE TABLE outbox_events (
    id            BIGSERIAL PRIMARY KEY,
    aggregate_id  BIGINT NOT NULL,
    event_type    VARCHAR(100) NOT NULL,
    payload       TEXT NOT NULL,
    created_at    TIMESTAMP NOT NULL,
    processed     BOOLEAN NOT NULL DEFAULT FALSE,
    processed_at  TIMESTAMP
);

CREATE INDEX idx_orders_customer_id ON orders (customer_id);
CREATE INDEX idx_orders_status ON orders (status);
CREATE INDEX idx_outbox_unprocessed ON outbox_events (processed, created_at);
