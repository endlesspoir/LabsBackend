\set ON_ERROR_STOP on
UPDATE products
SET images = regexp_replace(
    images::text,
    'https?://[^/"]+/product-images/',
    :'base' || '/product-images/',
    'g'
)::jsonb
WHERE images::text ~ 'https?://[^/"]+/product-images/';
