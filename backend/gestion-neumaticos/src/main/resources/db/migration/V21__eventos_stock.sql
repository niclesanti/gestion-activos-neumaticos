-- HU-39: ingreso de un neumático a un centro de almacenamiento.
-- El evento de stock guarda el centro de destino como id + snapshot del nombre.
-- Solo los eventos ENVIO_STOCK llevan esos datos, y siempre ambos. Sin GRANTs
-- nuevos: el UPDATE del neumático y del centro ya existe (V10, V18, V19) y solo
-- gn_app inserta eventos (V11).
ALTER TABLE trazabilidad.eventos_neumatico
    ADD COLUMN centro_almacenamiento_id     BIGINT,
    ADD COLUMN nombre_centro_almacenamiento VARCHAR(150);

ALTER TABLE trazabilidad.eventos_neumatico
    ADD CONSTRAINT ck_eventos_neumatico_datos_stock CHECK (
        (tipo = 'ENVIO_STOCK'
            AND centro_almacenamiento_id IS NOT NULL AND nombre_centro_almacenamiento IS NOT NULL)
        OR (tipo <> 'ENVIO_STOCK'
            AND centro_almacenamiento_id IS NULL AND nombre_centro_almacenamiento IS NULL));
