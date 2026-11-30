CREATE DATABASE IF NOT EXISTS customer_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS inventory_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS order_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS analytics_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS keycloak_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'customer'@'%' IDENTIFIED BY 'customer';
CREATE USER IF NOT EXISTS 'inventory'@'%' IDENTIFIED BY 'inventory';
CREATE USER IF NOT EXISTS 'orders'@'%' IDENTIFIED BY 'orders';
CREATE USER IF NOT EXISTS 'analytics'@'%' IDENTIFIED BY 'analytics';
CREATE USER IF NOT EXISTS 'keycloak'@'%' IDENTIFIED BY 'keycloak';

GRANT ALL PRIVILEGES ON customer_db.* TO 'customer'@'%';
GRANT ALL PRIVILEGES ON inventory_db.* TO 'inventory'@'%';
GRANT ALL PRIVILEGES ON order_db.* TO 'orders'@'%';
GRANT ALL PRIVILEGES ON analytics_db.* TO 'analytics'@'%';
GRANT ALL PRIVILEGES ON keycloak_db.* TO 'keycloak'@'%';

FLUSH PRIVILEGES;
