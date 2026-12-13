-- Membresía exacta del checklist que integra el resultado congelado de cada evaluación.
-- Las respuestas y evidencias se conservan: solo se registra qué ítems contaron al finalizar.
CREATE TABLE evaluacion_item_congelado (
    evaluacion_id BIGINT NOT NULL,
    item_id BIGINT NOT NULL,
    CONSTRAINT pk_evaluacion_item_congelado PRIMARY KEY (evaluacion_id, item_id),
    CONSTRAINT fk_evaluacion_item_congelado_evaluacion FOREIGN KEY (evaluacion_id)
        REFERENCES evaluacion (id) ON DELETE CASCADE,
    CONSTRAINT fk_evaluacion_item_congelado_item FOREIGN KEY (item_id)
        REFERENCES item_verificacion (id) ON DELETE RESTRICT
);
CREATE INDEX idx_evaluacion_item_congelado_item ON evaluacion_item_congelado (item_id);

-- Solo se reconstruyen cierres cuyo conjunto completo de respuestas y conteos C/P/NC/NA
-- coincide con el resultado guardado. El estado activo actual no permite reconstruir el pasado.
-- Los cierres con respuestas sobrantes (reaperturas previas) quedan sin membresía inferida;
-- conservan el comportamiento histórico hasta una reapertura/finalización explícita.
INSERT INTO evaluacion_item_congelado (evaluacion_id, item_id)
SELECT e.id, r.item_id
FROM evaluacion e
JOIN respuesta r ON r.evaluacion_id = e.id
JOIN item_verificacion i ON i.id = r.item_id
JOIN apartado s ON s.id = i.apartado_id AND s.norma_id = e.norma_id
JOIN (
    SELECT evaluacion_id, COUNT(*) AS total,
           COUNT(*) FILTER (WHERE valor='C') AS c,
           COUNT(*) FILTER (WHERE valor='P') AS p,
           COUNT(*) FILTER (WHERE valor='NC') AS nc,
           COUNT(*) FILTER (WHERE valor='NA') AS na
    FROM respuesta GROUP BY evaluacion_id
) counts ON counts.evaluacion_id=e.id
WHERE e.cerrada_en IS NOT NULL
  AND e.estado IS NOT NULL
  AND (e.porcentaje IS NOT NULL OR e.estado='SIN_APLICABLES')
  AND counts.total=e.total_items
  AND counts.c=e.cumple AND counts.p=e.parcial
  AND counts.nc=e.no_cumple AND counts.na=e.no_aplica;
