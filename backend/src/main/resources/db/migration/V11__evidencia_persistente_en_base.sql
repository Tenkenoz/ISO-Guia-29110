-- Opcional para alojamiento sin disco persistente. Los archivos locales existentes
-- conservan su ruta y contenido NULL. Metadatos y bytes se escriben en una transacción.
ALTER TABLE evidencia ADD COLUMN contenido BYTEA;
ALTER TABLE evidencia ADD CONSTRAINT ck_evidencia_contenido
    CHECK (contenido IS NULL OR (tipo = 'ARCHIVO'
        AND OCTET_LENGTH(contenido) BETWEEN 1 AND 10485760
        AND OCTET_LENGTH(contenido) = tamano_bytes));
