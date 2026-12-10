ALTER TABLE orders
ADD COLUMN delivered_at TIMESTAMP NULL,
ADD COLUMN cancelled_at TIMESTAMP NULL,
ADD COLUMN cancellation_reason VARCHAR(500),
ADD COLUMN refunded_amount DECIMAL(12,2)
NOT NULL DEFAULT 0;
ALTER TABLE order_items
ADD COLUMN returned_quantity INT NOT NULL DEFAULT 0,
ADD COLUMN refunded_amount DECIMAL(12,2)
NOT NULL DEFAULT 0;
CREATE TABLE order_status_history (
id BIGINT PRIMARY KEY AUTO_INCREMENT,
order_id BIGINT NOT NULL,
old_status VARCHAR(30),
new_status VARCHAR(30) NOT NULL,
remarks VARCHAR(500),
performed_by VARCHAR(150) NOT NULL,
created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
FOREIGN KEY (order_id) REFERENCES orders(id),
INDEX idx_history_order(order_id, created_at)
);
CREATE TABLE shipments (
id BIGINT PRIMARY KEY AUTO_INCREMENT,
order_id BIGINT NOT NULL UNIQUE,
courier_name VARCHAR(150) NOT NULL,
tracking_number VARCHAR(150) NOT NULL,
tracking_url VARCHAR(1000),
status VARCHAR(30) NOT NULL DEFAULT 'SHIPPED',
shipped_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
delivered_at TIMESTAMP NULL,
FOREIGN KEY (order_id) REFERENCES orders(id)
);
CREATE TABLE returns (
id BIGINT PRIMARY KEY AUTO_INCREMENT,
order_id BIGINT NOT NULL,
order_item_id BIGINT NOT NULL,
user_id BIGINT NOT NULL,
quantity INT NOT NULL,
reason VARCHAR(500) NOT NULL,
admin_remarks VARCHAR(500),
status VARCHAR(30) NOT NULL DEFAULT 'REQUESTED',
refund_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
ON UPDATE CURRENT_TIMESTAMP,
FOREIGN KEY (order_id) REFERENCES orders(id),
FOREIGN KEY (order_item_id) REFERENCES order_items(id),
FOREIGN KEY (user_id) REFERENCES users(id),
CHECK (quantity > 0),
INDEX idx_return_status(status)
);
CREATE TABLE refunds (
id BIGINT PRIMARY KEY AUTO_INCREMENT,
order_id BIGINT NULL,
payment_id BIGINT NULL,
return_id BIGINT NULL UNIQUE,source_key VARCHAR(150) NOT NULL UNIQUE,
gateway_payment_id VARCHAR(100),
gateway_refund_id VARCHAR(100) UNIQUE,
amount DECIMAL(12,2) NOT NULL,
currency CHAR(3) NOT NULL DEFAULT 'INR',
refund_method VARCHAR(20) NOT NULL,
reason VARCHAR(500) NOT NULL,
status VARCHAR(30) NOT NULL DEFAULT 'QUEUED',
failure_reason VARCHAR(500),
processed_at TIMESTAMP NULL,
created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
ON UPDATE CURRENT_TIMESTAMP,
FOREIGN KEY (order_id) REFERENCES orders(id),
FOREIGN KEY (payment_id) REFERENCES payments(id),
FOREIGN KEY (return_id) REFERENCES returns(id),
CHECK (amount > 0),
INDEX idx_refund_status(status, updated_at)
);
CREATE TABLE inventory_restorations (
id BIGINT PRIMARY KEY AUTO_INCREMENT,
source_key VARCHAR(150) NOT NULL UNIQUE,
order_item_id BIGINT NOT NULL,
variant_id BIGINT NOT NULL,
quantity INT NOT NULL,
created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,FOREIGN KEY (order_item_id) REFERENCES order_items(id),
FOREIGN KEY (variant_id) REFERENCES product_variants(id),
CHECK (quantity > 0)
);
CREATE TABLE invoices (
id BIGINT PRIMARY KEY AUTO_INCREMENT,
order_id BIGINT NOT NULL UNIQUE,
invoice_number VARCHAR(50) NOT NULL UNIQUE,
invoice_snapshot JSON NOT NULL,
issued_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
FOREIGN KEY (order_id) REFERENCES orders(id)
);
CREATE TABLE order_email_outbox (
id BIGINT PRIMARY KEY AUTO_INCREMENT,
order_id BIGINT NOT NULL,
event_key VARCHAR(150) NOT NULL UNIQUE,
recipient VARCHAR(255) NOT NULL,
subject VARCHAR(255) NOT NULL,
message TEXT NOT NULL,
status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
attempts INT NOT NULL DEFAULT 0,
created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
sent_at TIMESTAMP NULL,
FOREIGN KEY (order_id) REFERENCES orders(id),
INDEX idx_email_pending(status, created_at)
);
INSERT INTO order_status_history (
order_id,
old_status,
new_status,
remarks,
performed_by
)
SELECT
id,
NULL,
order_status,
'Order imported from Phase 7',
'SYSTEM'
FROM orders;
