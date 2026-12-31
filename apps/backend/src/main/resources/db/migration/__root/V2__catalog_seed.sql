-- Demo catalog for local development and E2E tests. IDs are deterministic so specs and
-- Playwright can reference them without copying values from the database.

INSERT INTO categories (id, slug, name) VALUES
    ('11111111-1111-1111-1111-111111111111', 'audio', 'Audio'),
    ('22222222-2222-2222-2222-222222222222', 'perifericos', 'Periféricos'),
    ('33333333-3333-3333-3333-333333333333', 'hogar', 'Hogar');

INSERT INTO products
    (id, name, slug, description, price, stock, category_id, active, version, created_at, updated_at)
VALUES
    ('aaaaaaaa-0000-0000-0000-000000000001', 'Auriculares Aurora',
     'auriculares-aurora', 'Auriculares inalámbricos con cancelación activa de ruido y 30 h de batería.',
     89.90, 25, '11111111-1111-1111-1111-111111111111', TRUE, 0, NOW(), NOW()),
    ('aaaaaaaa-0000-0000-0000-000000000002', 'Altavoz Mini Beat',
     'altavoz-mini-beat', 'Altavoz Bluetooth compacto, resistente al agua y con 12 h de autonomía.',
     49.50, 12, '11111111-1111-1111-1111-111111111111', TRUE, 0, NOW(), NOW()),
    ('aaaaaaaa-0000-0000-0000-000000000003', 'Micrófono Studio One',
     'microfono-studio-one', 'Micrófono USB cardioide para podcast y grabación en casa.',
     129.00, 8, '11111111-1111-1111-1111-111111111111', TRUE, 0, NOW(), NOW()),
    ('aaaaaaaa-0000-0000-0000-000000000004', 'Tocadiscos Retro',
     'tocadiscos-retro', 'Tocadiscos con correa, previo integrado y acabado en madera.',
     199.00, 0, '11111111-1111-1111-1111-111111111111', TRUE, 0, NOW(), NOW()),
    ('aaaaaaaa-0000-0000-0000-000000000005', 'Teclado Mecánico K68',
     'teclado-mecanico-k68', 'Teclado 65 % con interruptores táctiles y hot-swap.',
     79.99, 30, '22222222-2222-2222-2222-222222222222', TRUE, 0, NOW(), NOW()),
    ('aaaaaaaa-0000-0000-0000-000000000006', 'Ratón Glide Pro',
     'raton-glide-pro', 'Sensor de 26 000 DPI, 70 g y conexión inalámbrica de baja latencia.',
     39.90, 40, '22222222-2222-2222-2222-222222222222', TRUE, 0, NOW(), NOW()),
    ('aaaaaaaa-0000-0000-0000-000000000007', 'Monitor 27 Pulgadas Pixel',
     'monitor-27-pixel', 'Panel IPS 1440p a 165 Hz con soporte ajustable.',
     249.00, 10, '22222222-2222-2222-2222-222222222222', TRUE, 0, NOW(), NOW()),
    ('aaaaaaaa-0000-0000-0000-000000000008', 'Webcam Focus HD',
     'webcam-focus-hd', '1080p a 60 fps con enfoque automático y micrófono doble.',
     59.00, 18, '22222222-2222-2222-2222-222222222222', TRUE, 0, NOW(), NOW()),
    ('aaaaaaaa-0000-0000-0000-000000000009', 'Lámpara Nórdica',
     'lampara-nordica', 'Lámpara de escritorio con luz cálida regulable y base de madera.',
     34.90, 20, '33333333-3333-3333-3333-333333333333', TRUE, 0, NOW(), NOW()),
    ('aaaaaaaa-0000-0000-0000-00000000000a', 'Taza Cerámica',
     'taza-ceramica', 'Taza de 350 ml hecha a mano y apta para lavavajillas.',
     12.50, 50, '33333333-3333-3333-3333-333333333333', TRUE, 0, NOW(), NOW()),
    ('aaaaaaaa-0000-0000-0000-00000000000b', 'Mochila Urban',
     'mochila-urban', 'Mochila impermeable con compartimento para portátil de 16 pulgadas.',
     64.00, 15, '33333333-3333-3333-3333-333333333333', TRUE, 0, NOW(), NOW()),
    ('aaaaaaaa-0000-0000-0000-00000000000c', 'Organizador Bambú',
     'organizador-bambu', 'Bandeja modular de bambú para escritorio.',
     22.00, 0, '33333333-3333-3333-3333-333333333333', TRUE, 0, NOW(), NOW());
