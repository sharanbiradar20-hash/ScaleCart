-- One database per service: no service ever reads another service's tables.
CREATE DATABASE scalecart_user;
CREATE DATABASE scalecart_product;
CREATE DATABASE scalecart_order;
CREATE DATABASE scalecart_inventory;
CREATE DATABASE scalecart_payment;
CREATE DATABASE scalecart_notification;
CREATE DATABASE scalecart_ai;
