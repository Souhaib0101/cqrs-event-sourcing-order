CREATE DATABASE `customer-command` CHARACTER SET utf8mb4;
CREATE DATABASE `customer-query` CHARACTER SET utf8mb4;
CREATE DATABASE `inventory-command` CHARACTER SET utf8mb4;
CREATE DATABASE `inventory-query` CHARACTER SET utf8mb4;
CREATE DATABASE `order-command` CHARACTER SET utf8mb4;
CREATE DATABASE `order-query` CHARACTER SET utf8mb4;

GRANT SELECT, INSERT, UPDATE, DELETE, CREATE ON `customer-command`.* TO 'orders'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE ON `customer-query`.* TO 'orders'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, REFERENCES ON `inventory-command`.* TO 'orders'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, REFERENCES ON `inventory-query`.* TO 'orders'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE ON `order-command`.* TO 'orders'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, REFERENCES ON `order-query`.* TO 'orders'@'%';
