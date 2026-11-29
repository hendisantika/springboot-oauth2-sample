-- Default password for every user below is: user
INSERT INTO authority (id, authority) VALUES (1, 'ROLE_OAUTH_ADMIN');
INSERT INTO authority (id, authority) VALUES (2, 'ROLE_RESOURCE_ADMIN');
INSERT INTO authority (id, authority) VALUES (3, 'ROLE_PRODUCT_ADMIN');

INSERT INTO credentials (id, enabled, name, password, version) VALUES (1, true, 'oauth_admin', '$2a$10$BurTWIy5NTF9GJJH4magz.9Bd4bBurWYG8tmXxeQh1vs7r/wnCFG2', 0);
INSERT INTO credentials (id, enabled, name, password, version) VALUES (2, true, 'resource_admin', '$2a$10$BurTWIy5NTF9GJJH4magz.9Bd4bBurWYG8tmXxeQh1vs7r/wnCFG2', 0);
INSERT INTO credentials (id, enabled, name, password, version) VALUES (3, true, 'product_admin', '$2a$10$BurTWIy5NTF9GJJH4magz.9Bd4bBurWYG8tmXxeQh1vs7r/wnCFG2', 0);

INSERT INTO credentials_authorities (credentials_id, authorities_id) VALUES (1, 1);
INSERT INTO credentials_authorities (credentials_id, authorities_id) VALUES (2, 2);
INSERT INTO credentials_authorities (credentials_id, authorities_id) VALUES (3, 3);

-- OAuth2 clients are registered on startup by ClientDataInitializer
