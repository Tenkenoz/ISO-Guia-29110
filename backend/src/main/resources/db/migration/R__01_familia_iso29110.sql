-- Familia ISO/IEC 29110. Migración repetible: se reaplica cuando cambia su checksum.
INSERT INTO familia (nombre, descripcion)
VALUES (
    'ISO/IEC 29110',
    'Familia de normas y guías para entidades muy pequeñas (VSE) que desarrollan software o sistemas.'
)
ON CONFLICT (nombre) DO UPDATE
    SET descripcion = EXCLUDED.descripcion;