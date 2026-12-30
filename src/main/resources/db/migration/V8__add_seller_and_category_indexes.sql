-- Serves the seller's own list: WHERE seller_id = ? ORDER BY created_at DESC, id DESC
-- Not partial: sellers see their inactive products too.
CREATE INDEX idx_products_seller_newest
    ON products (seller_id, created_at DESC, id DESC);

-- Serves the "does this category still have products?" check (includes inactive products).
CREATE INDEX idx_products_category
    ON products (category_id);