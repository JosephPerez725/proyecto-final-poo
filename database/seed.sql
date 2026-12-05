-- Clientes y vehículos de demostración persistidos en PostgreSQL.
-- Se puede ejecutar varias veces sin duplicar estos registros.
\set ON_ERROR_STOP on

INSERT INTO rutarent.customers (id, name) VALUES
    ('DEMO-C-1', 'Ana Rojas'),
    ('DEMO-C-2', 'Luis Flores')
ON CONFLICT (id) DO NOTHING;

INSERT INTO rutarent.vehicles (id, name, plate) VALUES
    ('DEMO-V-1', 'Toyota Corolla', 'RR-DEMO-01'),
    ('DEMO-V-2', 'Suzuki Vitara', 'RR-DEMO-02')
ON CONFLICT (id) DO NOTHING;
