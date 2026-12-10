CREATE INDEX idx_category_parent_active
ON categories(parent_id, active);

CREATE INDEX idx_product_featured_status
ON products(featured, status);

CREATE INDEX idx_variant_product_active_price
ON product_variants(product_id, active, selling_price);

CREATE INDEX idx_product_created_at
ON products(created_at);