-- Serves: WHERE active AND category_id = ? AND price BETWEEN ? AND ?
--         ORDER BY price, id LIMIT 20
CREATE INDEX idx_products_active_category_price
    ON products (category_id, price, id)
    WHERE active;