-- Relaciones básicas del mapa del Sprint 2, derivadas de la organización de perfiles.
-- No se eliminan ni se sobrescriben relaciones existentes. Las fichas ampliadas
-- y la documentación de sus fuentes permanecen en el alcance del Sprint 3.
INSERT INTO relacion_norma (norma_origen_id, norma_destino_id, tipo)
SELECT origen.id, destino.id, vinculo.tipo
FROM (VALUES
    ('29110-1-2', '29110-1-1', 'COMPLEMENTA'),
    ('29110-2-1', '29110-1-1', 'COMPLEMENTA'),
    ('29110-4-1', '29110-2-1', 'SE_BASA_EN'),
    ('29110-5-1-1', '29110-4-1', 'GUIA_DE'),
    ('29110-5-1-2', '29110-4-1', 'GUIA_DE'),
    ('29110-5-1-3', '29110-4-1', 'GUIA_DE'),
    ('29110-5-1-4', '29110-4-1', 'GUIA_DE')
) AS vinculo (origen, destino, tipo)
JOIN norma origen ON origen.codigo = vinculo.origen
JOIN norma destino ON destino.codigo = vinculo.destino
ON CONFLICT (norma_origen_id, norma_destino_id) DO NOTHING;
