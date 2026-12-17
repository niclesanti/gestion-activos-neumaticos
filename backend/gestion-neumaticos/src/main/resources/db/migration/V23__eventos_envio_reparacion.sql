-- HU-36: envío de un neumático a un servicio de reparación.
-- El evento de envío guarda el servicio de destino como id + snapshot del nombre y el tipo de
-- reparación pedida. Solo los eventos ENVIO_REPARACION llevan esos tres datos, y siempre los tres
-- (el reingreso de la reparación ampliará esta regla). Sin GRANTs nuevos: el UPDATE del neumático,
-- del contador y de updated_* del servicio y del stock del centro ya existe (V10, V17, V18, V19)
-- y solo gn_app inserta eventos (V11).
ALTER TABLE trazabilidad.eventos_neumatico
    ADD COLUMN servicio_reparacion_id     BIGINT,
    ADD COLUMN nombre_servicio_reparacion VARCHAR(150),
    ADD COLUMN tipo_reparacion            VARCHAR(20);

ALTER TABLE trazabilidad.eventos_neumatico
    ADD CONSTRAINT ck_eventos_neumatico_tipo_reparacion
        CHECK (tipo_reparacion IN ('HOMBROS', 'RECAPADO', 'VULCANIZADO', 'OTROS')),
    ADD CONSTRAINT ck_eventos_neumatico_datos_envio_reparacion CHECK (
        (tipo = 'ENVIO_REPARACION'
            AND servicio_reparacion_id IS NOT NULL AND nombre_servicio_reparacion IS NOT NULL
            AND tipo_reparacion IS NOT NULL)
        OR (tipo <> 'ENVIO_REPARACION'
            AND servicio_reparacion_id IS NULL AND nombre_servicio_reparacion IS NULL
            AND tipo_reparacion IS NULL));
