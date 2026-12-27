-- Consulta del historial de trazabilidad de un neumático (HU-33).
--
-- Hasta ahora el historial solo se escribía (listeners como gn_app). Ahora lo leen
-- los tres roles de usuario: cualquier usuario autenticado ve el historial de
-- cualquier neumático, así que la política permisiva no filtra filas (la
-- restrictiva de V11 ya exige autenticación). Nadie de los tres roles escribe.
GRANT SELECT ON trazabilidad.eventos_neumatico TO gn_administrador, gn_editor, gn_lector;

CREATE POLICY eventos_neumatico_select ON trazabilidad.eventos_neumatico
    FOR SELECT
    TO gn_administrador, gn_editor, gn_lector
    USING (true);

-- Cada evento guarda el publicId del usuario que lo firmó. Editor y lector solo leen
-- su propia fila de usuarios (V4), así que para mostrar quién firmó cada evento se
-- expone esta función: corre con los permisos del owner (SECURITY DEFINER), con
-- search_path vacío, y devuelve únicamente el publicId, el nombre de usuario y el
-- nombre y apellido (nunca email, clave ni nivel de acceso).
CREATE FUNCTION usuarios.resolver_auditores(ids uuid[])
    RETURNS TABLE (public_id uuid, nombre_usuario varchar, nombre_apellido varchar)
    LANGUAGE sql
    STABLE
    SECURITY DEFINER
    SET search_path = ''
AS $$
    SELECT u.public_id, u.nombre_usuario, u.nombre_apellido
    FROM usuarios.usuarios u
    WHERE u.public_id = ANY (ids)
$$;

REVOKE ALL ON FUNCTION usuarios.resolver_auditores(uuid[]) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION usuarios.resolver_auditores(uuid[]) TO gn_administrador, gn_editor, gn_lector;
