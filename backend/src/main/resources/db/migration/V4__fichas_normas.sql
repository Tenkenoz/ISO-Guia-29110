-- Fichas de normas y relaciones del catálogo (#15).
-- Agrega los datos que exige el contrato OpenAPI para la ficha (StandardDetail), el
-- resumen (StandardSummary/FamilyRef) y el mapa (CatalogMapRelation).
-- Migración aditiva: V1–V3 no se editan. Los valores del catálogo se cargan en las
-- migraciones repetibles R__01, R__02 y R__03, que Flyway ejecuta después de esta.

-- Código estable de la familia (Family.code / FamilyRef.code; máximo 30 caracteres en el contrato).
-- En una base existente se completa antes de exigirlo; en una base nueva la tabla está vacía.
ALTER TABLE familia ADD COLUMN codigo VARCHAR(30);
UPDATE familia SET codigo = 'ISO-IEC-29110' WHERE nombre = 'ISO/IEC 29110';
UPDATE familia SET codigo = 'FAMILIA-' || id WHERE codigo IS NULL;
ALTER TABLE familia ALTER COLUMN codigo SET NOT NULL;
ALTER TABLE familia ADD CONSTRAINT ux_familia_codigo UNIQUE (codigo);

-- Ficha: contenido principal (contentSummary) y cita de la fuente oficial (sourceCitation).
-- La cita provisional solo cubre filas existentes; R__02 la reemplaza por la cita definitiva.
ALTER TABLE norma ADD COLUMN contenido_resumen TEXT;
ALTER TABLE norma ADD COLUMN fuente_cita TEXT;
UPDATE norma SET fuente_cita = 'Ficha oficial ' || codigo || ': ' || enlace_oficial WHERE fuente_cita IS NULL;
ALTER TABLE norma ALTER COLUMN fuente_cita SET NOT NULL;

-- Verificación del enlace oficial (sourceStatus / sourceVerifiedAt).
-- Un estado distinto de PENDIENTE exige la fecha de la verificación.
ALTER TABLE norma ADD COLUMN estado_fuente VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE';
ALTER TABLE norma ADD COLUMN fuente_verificada_en TIMESTAMP WITH TIME ZONE;
ALTER TABLE norma ADD CONSTRAINT ck_norma_estado_fuente
    CHECK (estado_fuente IN ('VERIFICADO', 'PENDIENTE', 'NO_DISPONIBLE'));
ALTER TABLE norma ADD CONSTRAINT ck_norma_fuente_verificada
    CHECK (estado_fuente = 'PENDIENTE' OR fuente_verificada_en IS NOT NULL);

-- Relaciones: tipo cerrado (relationType) y explicación para la ficha (description).
ALTER TABLE relacion_norma ADD COLUMN descripcion TEXT;
ALTER TABLE relacion_norma ADD CONSTRAINT ck_relacion_tipo
    CHECK (tipo IN ('COMPLEMENTA', 'SE_BASA_EN', 'GUIA_DE', 'AMPLIA', 'EVALUA', 'CERTIFICA'));

-- La ficha consulta relaciones en ambos sentidos; la clave primaria ya cubre el origen.
CREATE INDEX idx_relacion_norma_destino ON relacion_norma (norma_destino_id);
