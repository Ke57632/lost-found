USE lost_and_found;

-- 将演示数据里的绝对图片地址改为相对路径，便于本地 Vite 代理和云端 Nginx 反向代理。
UPDATE item_lost
SET image_url = REPLACE(REPLACE(image_url, 'http://localhost:8080', ''), 'http://127.0.0.1:8080', '')
WHERE image_url LIKE 'http://localhost:8080/%'
   OR image_url LIKE 'http://127.0.0.1:8080/%';

UPDATE item_found
SET image_url = REPLACE(REPLACE(image_url, 'http://localhost:8080', ''), 'http://127.0.0.1:8080', '')
WHERE image_url LIKE 'http://localhost:8080/%'
   OR image_url LIKE 'http://127.0.0.1:8080/%';
