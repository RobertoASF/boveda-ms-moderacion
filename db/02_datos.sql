-- Normas de la comunidad. Ejecutar después de 01_esquema.sql.

INSERT INTO normas (codigo, titulo, descripcion, sancion_sugerida)
VALUES ('N-01', 'Respeto entre jugadores', 'Sin insultos, burlas ni ataques personales. Se discuten las ideas, no las personas.', 'SUSPENSION');
INSERT INTO normas (codigo, titulo, descripcion, sancion_sugerida)
VALUES ('N-02', 'Sin spam ni publicidad', 'No publiques enlaces a otras tiendas, mensajes repetidos ni promociones.', 'ADVERTENCIA');
INSERT INTO normas (codigo, titulo, descripcion, sancion_sugerida)
VALUES ('N-03', 'Intercambios honestos', 'Los intercambios deben describir el estado real de las cartas. Las estafas se sancionan con baneo.', 'BANEO');
INSERT INTO normas (codigo, titulo, descripcion, sancion_sugerida)
VALUES ('N-04', 'Sin datos personales', 'No publiques teléfonos, direcciones ni datos de pago propios o de terceros.', 'SUSPENSION');
INSERT INTO normas (codigo, titulo, descripcion, sancion_sugerida)
VALUES ('N-05', 'Contenido en su categoría', 'Publica en la categoría que corresponde y mantén el tema de la conversación.', 'ADVERTENCIA');

COMMIT;
