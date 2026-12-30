-- pg_trgm adds trigram support: it can break text into 3-letter pieces.
CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- Serves: lower(name) LIKE '%text%'  (search page and search count)
CREATE INDEX idx_products_name_trgm
    ON products USING gin (lower(name) gin_trgm_ops);