INSERT INTO products (sku, name, stock, price) VALUES
    ('LAP-001', 'Laptop Lenovo ThinkPad', 10, 3500.00),
    ('MOU-001', 'Mouse Logitech M185',    50,   45.90),
    ('TEC-001', 'Teclado mecánico Redragon', 5, 189.00),
    ('MON-001', 'Monitor LG 24 pulgadas',  0,  650.00)
ON CONFLICT (sku) DO NOTHING;
