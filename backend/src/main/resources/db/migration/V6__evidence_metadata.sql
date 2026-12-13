-- Metadatos requeridos por RF-08. Los archivos permanecen fuera del web root.
ALTER TABLE evidencia
    ADD COLUMN observacion TEXT,
    ADD COLUMN responsable_id BIGINT REFERENCES usuario (id) ON DELETE RESTRICT,
    ADD COLUMN actualizado_en TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP;

CREATE INDEX idx_evidencia_responsable ON evidencia (responsable_id);

