-- Familia ISO/IEC 29110. Migración repetible: se reaplica cuando cambia su checksum.
-- El código estable (V4) identifica la familia en el contrato del API (Family.code).
INSERT INTO familia (codigo, nombre, descripcion)
VALUES (
    'ISO-IEC-29110',
    'ISO/IEC 29110',
    'Familia de normas y guías para entidades muy pequeñas (VSE) que desarrollan software o sistemas.'
)
ON CONFLICT (nombre) DO UPDATE
    SET codigo = EXCLUDED.codigo,
        descripcion = EXCLUDED.descripcion;
