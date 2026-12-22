-- One database per service: no service ever reads another service's tables.
-- scalecart_user is created automatically by POSTGRES_DB in compose.yml.
CREATE DATABASE scalecart_product;
CREATE DATABASE scalecart_order;
CREATE DATABASE scalecart_inventory;
CREATE DATABASE scalecart_payment;
CREATE DATABASE scalecart_notification;
