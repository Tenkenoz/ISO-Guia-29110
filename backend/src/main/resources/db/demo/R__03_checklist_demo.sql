-- SOLO PERFIL LOCAL demo. Datos sintéticos, no normativos y no aptos para evaluar conformidad.
-- Se adjuntan a una norma real únicamente para demostrar el flujo técnico del Issue #13.
INSERT INTO apartado(norma_id,codigo,nombre,orden,activo)
SELECT n.id,'DEMO-01','DEMO — Sección técnica (NO NORMATIVA)',9001,TRUE
FROM norma n WHERE n.codigo='29110-5-1-2'
ON CONFLICT(norma_id,codigo) DO UPDATE SET nombre=EXCLUDED.nombre,orden=EXCLUDED.orden,activo=TRUE;

INSERT INTO item_verificacion(apartado_id,codigo,enunciado,producto_esperado,rol_responsable,orden,activo,estado_validacion)
SELECT a.id,'DEMO-'||v.orden,
       'DEMO NO NORMATIVO: registrar una nota de prueba para el flujo de evaluación ('||v.orden||').',
       'Dato ficticio de demostración; no constituye producto ISO.', 'DEMO',v.orden,TRUE,'DEMO_NO_NORMATIVO'
FROM apartado a JOIN norma n ON n.id=a.norma_id
CROSS JOIN (VALUES (1),(2),(3),(4)) AS v(orden)
WHERE n.codigo='29110-5-1-2' AND a.codigo='DEMO-01'
ON CONFLICT(apartado_id,codigo) DO UPDATE SET enunciado=EXCLUDED.enunciado,
 producto_esperado=EXCLUDED.producto_esperado,rol_responsable=EXCLUDED.rol_responsable,
 estado_validacion=EXCLUDED.estado_validacion,
 orden=EXCLUDED.orden,activo=TRUE;
