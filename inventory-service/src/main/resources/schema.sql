CREATE TABLE IF NOT EXISTS products (
    id     BIGSERIAL PRIMARY KEY,
    sku    VARCHAR(50)    NOT NULL UNIQUE,
    name   VARCHAR(150)   NOT NULL,
    stock  INTEGER        NOT NULL CHECK (stock >= 0),
    price  NUMERIC(10, 2) NOT NULL CHECK (price >= 0)
);
