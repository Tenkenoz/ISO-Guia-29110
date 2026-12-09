-- Organizaciones (#10). Migración aditiva: V1 y V2 no se editan.
-- El nombre se amplía al máximo del contrato (200 caracteres) y se agrega la
-- versión para bloqueo optimista. creado_en/actualizado_en ya existen desde V1.

ALTER TABLE organizacion ALTER COLUMN nombre TYPE VARCHAR(200);

ALTER TABLE organizacion ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

CREATE INDEX idx_organizacion_activo ON organizacion (activo);
CREATE INDEX idx_organizacion_nombre ON organizacion (LOWER(nombre));
