-- =====================================================================
-- CAPA DE BASE DE DATOS — Datos iniciales
-- Las 7 sedes con coordenadas decodificadas de sus Plus Codes.
-- Trabajadoras: DATOS DE PRUEBA para la demostración.
-- =====================================================================

INSERT INTO sede (nombre, direccion, latitud, longitud, radio_m) VALUES
 ('Los Olivos', 'Av. Carlos Izaguirre 525',                                  -11.990812, -77.067188, 200),
 ('La Molina',  'Av. La Molina 744, consultorio 202',                        -12.067937, -76.958687, 200),
 ('San Borja',  'Av. Aviación 3550, consultorio 202',                        -12.107938, -77.001188, 200),
 ('Lince',      'Av. Arenales 1912, piso 12',                                -12.083937, -77.035812, 200),
 ('San Miguel', 'Av. La Marina 2889, consultorio 202',                       -12.077187, -77.094313, 200),
 ('Surco',      'Av. Los Próceres 502, Santiago de Surco',                   -12.151312, -76.988937, 200),
 ('Miraflores', 'Av. José Larco 345, Galería Multicentro, consultorio 604',  -12.120938, -77.028813, 200);

INSERT INTO trabajadora (nombres, apellidos, rol, sede_id)
SELECT v.nombres, v.apellidos, v.rol, s.id
FROM (VALUES
 ('Daniela',   'Ríos',      'PODOLOGA', 'Los Olivos'),
 ('Laura',     'Méndez',    'PODOLOGA', 'Los Olivos'),
 ('Laura',     'Paredes',   'PODOLOGA', 'Los Olivos'),
 ('Nadia',     'Quispe',    'PODOLOGA', 'Los Olivos'),
 ('Katty',     'Salazar',   'PODOLOGA', 'Los Olivos'),
 ('Rosa',      'Huamán',    'CAJERA',   'Los Olivos'),
 ('Milagros',  'Torres',    'PODOLOGA', 'La Molina'),
 ('Fiorella',  'Campos',    'PODOLOGA', 'La Molina'),
 ('Gabriela',  'Rojas',     'CAJERA',   'La Molina'),
 ('Patricia',  'Vargas',    'PODOLOGA', 'San Borja'),
 ('Lucía',     'Fernández', 'PODOLOGA', 'San Borja'),
 ('Carmen',    'Díaz',      'CAJERA',   'San Borja'),
 ('Andrea',    'Castillo',  'PODOLOGA', 'Lince'),
 ('Sofía',     'Mendoza',   'PODOLOGA', 'Lince'),
 ('Diana',     'Flores',    'CAJERA',   'Lince'),
 ('Valeria',   'Chávez',    'PODOLOGA', 'San Miguel'),
 ('Jessica',   'Ramos',     'PODOLOGA', 'San Miguel'),
 ('Elena',     'Gutiérrez', 'CAJERA',   'San Miguel'),
 ('Mariela',   'Sánchez',   'PODOLOGA', 'Surco'),
 ('Paola',     'Espinoza',  'PODOLOGA', 'Surco'),
 ('Karina',    'Cruz',      'CAJERA',   'Surco'),
 ('Alejandra', 'Medina',    'PODOLOGA', 'Miraflores'),
 ('Mishell',   'Herrera',   'PODOLOGA', 'Miraflores'),
 ('Carla',     'Navarro',   'PODOLOGA', 'Miraflores'),
 ('Ruth',      'Aguilar',   'CAJERA',   'Miraflores')
) AS v(nombres, apellidos, rol, sede)
JOIN sede s ON s.nombre = v.sede;
