-- Relaciones entre las partes de la familia ISO/IEC 29110 para la ficha (#15) y el mapa (#12).
-- Interpretación propia a partir de los resúmenes oficiales del catálogo ISO consultados el
-- 9 de diciembre de 2026; criterio y fuentes de cada relación en CAT-01 §8.
-- Sentido: la norma de origen <tipo> la norma de destino (p. ej., 5-1-2 GUIA_DE 4-1).
-- Migración repetible: se reaplica cuando cambia su checksum; no elimina relaciones creadas
-- desde la administración.
INSERT INTO relacion_norma (norma_origen_id, norma_destino_id, tipo, descripcion)
SELECT origen.id, destino.id, r.tipo, r.descripcion
FROM (VALUES
    ('29110-1-2', '29110-1-1', 'COMPLEMENTA',
     'Define los términos que utilizan la visión general y el resto de la serie.'),
    ('29110-2-1', '29110-1-1', 'COMPLEMENTA',
     'Detalla el marco y la taxonomía de perfiles que presenta la visión general.'),
    ('29110-4-1', '29110-2-1', 'SE_BASA_EN',
     'Especifica los perfiles de software con la estructura y las reglas de conformidad comunes que fija el marco.'),
    ('29110-3-1', '29110-4-1', 'EVALUA',
     'Orienta la evaluación de los procesos implementados frente a los perfiles especificados.'),
    ('29110-3-2', '29110-4-1', 'CERTIFICA',
     'Define la certificación por tercera parte de los procesos que cumplen las especificaciones de perfil.'),
    ('29110-3-2', '29110-3-1', 'COMPLEMENTA',
     'La certificación de conformidad complementa la evaluación de procesos con un dictamen de tercera parte.'),
    ('29110-5-1-1', '29110-4-1', 'GUIA_DE',
     'Guía de gestión e ingeniería del Perfil de Entrada especificado en 4-1.'),
    ('29110-5-1-2', '29110-4-1', 'GUIA_DE',
     'Guía de gestión e ingeniería del Perfil Básico especificado en 4-1.'),
    ('29110-5-1-3', '29110-4-1', 'GUIA_DE',
     'Guía de gestión e ingeniería del Perfil Intermedio; 4-1 fija los requisitos de sus tareas y productos.'),
    ('29110-5-1-4', '29110-4-1', 'GUIA_DE',
     'Guía de gestión e ingeniería del Perfil Avanzado; 4-1 fija los requisitos de sus tareas y productos.'),
    ('29110-5-1-2', '29110-5-1-1', 'AMPLIA',
     'El Perfil Básico es el siguiente nivel de la hoja de ruta después del Perfil de Entrada.'),
    ('29110-5-1-3', '29110-5-1-2', 'AMPLIA',
     'Se construye modificando y agregando elementos a la guía del Perfil Básico para varios proyectos y equipos.'),
    ('29110-5-1-4', '29110-5-1-3', 'AMPLIA',
     'Cuarto nivel de la hoja de ruta: agrega prácticas para sostener y hacer crecer el negocio.'),
    ('29110-5-3', '29110-5-1-3', 'COMPLEMENTA',
     'Orienta los servicios posteriores a la entrega del software desarrollado con el Perfil Intermedio.'),
    ('29110-5-3', '29110-5-1-4', 'COMPLEMENTA',
     'Orienta los servicios posteriores a la entrega del software desarrollado con el Perfil Avanzado.'),
    ('29110-5-4', '29110-5-1-2', 'COMPLEMENTA',
     'Refuerza con prácticas ágiles el desarrollo de software que siguen los procesos del Perfil Básico.'),
    ('29110-5-6-1', '29110-5-1-1', 'COMPLEMENTA',
     'Equivalente de ingeniería de sistemas; para el software del sistema remite a la guía del Perfil de Entrada.'),
    ('29110-5-6-2', '29110-5-1-2', 'COMPLEMENTA',
     'Equivalente de ingeniería de sistemas; para el software del sistema remite a la guía del Perfil Básico.'),
    ('29110-5-6-2', '29110-5-6-1', 'AMPLIA',
     'Perfil Básico de ingeniería de sistemas, siguiente nivel después del Perfil de Entrada.')
) AS r (origen, destino, tipo, descripcion)
JOIN norma origen ON origen.codigo = r.origen
JOIN norma destino ON destino.codigo = r.destino
ON CONFLICT (norma_origen_id, norma_destino_id) DO UPDATE
    SET tipo = EXCLUDED.tipo,
        descripcion = EXCLUDED.descripcion;
