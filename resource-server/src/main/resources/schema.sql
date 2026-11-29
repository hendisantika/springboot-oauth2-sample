DROP TABLE IF EXISTS product;
CREATE TABLE product (
    id        bigint AUTO_INCREMENT,
    version   integer,
    available boolean      NOT NULL,
    name      varchar(255) NOT NULL,
    PRIMARY KEY (id)
);
