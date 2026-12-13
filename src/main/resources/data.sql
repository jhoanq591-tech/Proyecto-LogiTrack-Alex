-- LogiTrack: datos de prueba. INSERT IGNORE con ids fijos para poder ejecutarse en cada arranque.
-- Usuarios de prueba (solo desarrollo):
--   admin@logitrack.com     / Admin123*     (ADMIN)
--   empleado@logitrack.com  / Empleado123*  (EMPLEADO)

INSERT IGNORE INTO usuarios (id, nombre, email, password, rol) VALUES
 (1, 'Administrador', 'admin@logitrack.com',    '$2y$10$tiBvlf/VqW9qpq6nPBj8xuzflzI5uhfXcQhikFag6vxJpSu4mfEea', 'ADMIN'),
 (2, 'Empleado Demo', 'empleado@logitrack.com', '$2y$10$M2cnq3.SZ9bgWxOdpJJwXuRHcbNmcKqLOq8kFzBGaXUZS7WUn1bPe', 'EMPLEADO');

INSERT IGNORE INTO bodegas (id, nombre, ubicacion, capacidad, encargado) VALUES
 (1, 'Bodega Central', 'Bogotá',   5000, 'Laura Gómez'),
 (2, 'Bodega Norte',   'Medellín', 3000, 'Carlos Ruiz'),
 (3, 'Bodega Sur',     'Cali',     2500, 'Ana Torres');

INSERT IGNORE INTO categorias (id, nombre, descripcion) VALUES
 (1, 'Electrónica', 'Equipos y accesorios electrónicos'),
 (2, 'Alimentos',   'Productos alimenticios no perecederos'),
 (3, 'Papelería',   'Artículos de oficina y papelería'),
 (4, 'Herramientas','Herramientas manuales y eléctricas');

-- El stock de cada producto es la suma de su inventario por bodega (ver más abajo).
INSERT IGNORE INTO productos (id, nombre, categoria_id, stock, precio) VALUES
 (1, 'Laptop 15 pulgadas',   1,  25, 2500000.00),
 (2, 'Mouse inalámbrico',    1,  12,   45000.00),
 (3, 'Cable HDMI 2m',        1,   6,   18000.00),
 (4, 'Arroz 500 g',          2, 300,    3500.00),
 (5, 'Resma papel carta',    3,  50,   14000.00),
 (6, 'Taladro percutor',     4,   7,  220000.00);

INSERT IGNORE INTO inventario_bodega (id, bodega_id, producto_id, cantidad) VALUES
 (1, 1, 1,  20), (2, 1, 2,   8), (3, 1, 3,   6), (4, 1, 4, 200), (5, 1, 5, 10),
 (6, 2, 1,   5), (7, 2, 4, 100), (8, 2, 6,   7),
 (9, 3, 2,   4), (10, 3, 5, 40);

-- Historial coherente con el inventario anterior.
INSERT IGNORE INTO movimientos (id, fecha, tipo, usuario_id, bodega_origen_id, bodega_destino_id) VALUES
 (1, '2026-12-01 09:00:00', 'ENTRADA',       1, NULL, 1),
 (2, '2026-12-02 10:30:00', 'TRANSFERENCIA', 2, 1,    2),
 (3, '2026-12-03 11:15:00', 'TRANSFERENCIA', 2, 1,    3),
 (4, '2026-12-04 15:45:00', 'SALIDA',        2, 1,    NULL);

INSERT IGNORE INTO detalle_movimiento (id, movimiento_id, producto_id, cantidad) VALUES
 (1, 1, 1,  25), (2, 1, 2, 12), (3, 1, 3, 6), (4, 1, 4, 350), (5, 1, 5, 50), (6, 1, 6, 7),
 (7, 2, 1,   5), (8, 2, 4, 100), (9, 2, 6, 7),
 (10, 3, 2,  4), (11, 3, 5,  40),
 (12, 4, 4, 50);
