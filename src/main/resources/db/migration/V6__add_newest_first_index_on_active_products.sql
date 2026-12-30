-- Serves: WHERE active ORDER BY created_at DESC, id DESC LIMIT 20
CREATE INDEX idx_products_active_newest
    ON products (created_at DESC, id DESC)
    WHERE active;