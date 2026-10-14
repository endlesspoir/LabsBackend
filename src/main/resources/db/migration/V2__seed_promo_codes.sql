INSERT INTO promo_codes (code, discount_percentage, is_active)
VALUES ('SAVE10', 10, TRUE)
ON CONFLICT (code) DO NOTHING;
