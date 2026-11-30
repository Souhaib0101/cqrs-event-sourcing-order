CREATE TABLE IF NOT EXISTS orders (
    id CHAR(36) PRIMARY KEY,
    customer_id CHAR(36) NOT NULL,
    ordered_at TIMESTAMP(3) NOT NULL,
    delivery_date DATE NOT NULL,
    delivery_address VARCHAR(240) NOT NULL,
    status VARCHAR(20) NOT NULL,
    total DECIMAL(15, 2) NOT NULL,
    INDEX orders_ordered_at (ordered_at)
);

CREATE TABLE IF NOT EXISTS order_lines (
    id CHAR(36) PRIMARY KEY,
    order_id CHAR(36) NOT NULL,
    product_id CHAR(36) NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(8, 2) NOT NULL,
    discount DECIMAL(5, 2) NOT NULL,
    total DECIMAL(15, 2) NOT NULL,
    FOREIGN KEY (order_id) REFERENCES orders(id)
);
