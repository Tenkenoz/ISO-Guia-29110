ALTER TABLE item_verificacion
    ADD COLUMN proceso VARCHAR(200),
    ADD COLUMN actividad VARCHAR(200),
    ADD COLUMN tarea VARCHAR(300),
    ADD COLUMN evidencia_esperada TEXT,
    ADD COLUMN fuente_documental VARCHAR(500),
    ADD COLUMN referencia_documental VARCHAR(500),
    ADD COLUMN fuente_url VARCHAR(1000),
    ADD COLUMN estado_validacion VARCHAR(24) NOT NULL DEFAULT 'PENDIENTE_VALIDACION';

ALTER TABLE item_verificacion
    ADD CONSTRAINT ck_item_estado_validacion CHECK
        (estado_validacion IN ('PENDIENTE_VALIDACION','VALIDADO','DEMO_NO_NORMATIVO'));
