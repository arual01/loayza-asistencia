-- =====================================================================
-- CAPA DE BASE DE DATOS — Stored procedures
-- Principio del proyecto: los agregados SE RECALCULAN SIEMPRE, nunca se
-- copian. En el Excel manual los conteos MAÑANA/TARDE llevaban 22 semanas
-- congelados; aquí los calcula la base de datos cada vez que se piden.
-- =====================================================================

-- 1) Jornadas de una sede en una semana: empareja cada ENTRADA con su SALIDA.
--    Sólo cuentan las marcaciones REGISTRADAS o APROBADAS (patrón State).
CREATE OR REPLACE FUNCTION sp_jornadas_semana(p_sede INTEGER, p_lunes DATE)
RETURNS TABLE (trabajadora_id INTEGER, fecha DATE, entrada TIMESTAMPTZ, salida TIMESTAMPTZ)
LANGUAGE sql STABLE AS $$
    WITH m AS (
        SELECT mc.trabajadora_id, mc.fecha, mc.tipo, mc.hora_servidor,
               LEAD(mc.tipo)          OVER w AS sig_tipo,
               LEAD(mc.hora_servidor) OVER w AS sig_hora,
               LAG(mc.tipo)           OVER w AS ant_tipo
        FROM marcacion mc
        WHERE mc.sede_id = p_sede
          AND mc.fecha BETWEEN p_lunes AND p_lunes + 6
          AND mc.estado IN ('REGISTRADA', 'APROBADA')
        WINDOW w AS (PARTITION BY mc.trabajadora_id, mc.fecha ORDER BY mc.hora_servidor)
    )
    SELECT m.trabajadora_id, m.fecha, m.hora_servidor,
           CASE WHEN m.sig_tipo = 'SALIDA' THEN m.sig_hora END
    FROM m WHERE m.tipo = 'ENTRADA'
    UNION ALL
    -- salida huérfana (sin entrada previa): se muestra, no se inventa la entrada
    SELECT m.trabajadora_id, m.fecha, NULL, m.hora_servidor
    FROM m WHERE m.tipo = 'SALIDA' AND (m.ant_tipo IS NULL OR m.ant_tipo = 'SALIDA')
    ORDER BY 1, 2, 3;
$$;

-- 2) Conteo de personal por turno (filas MAÑANA y TARDE del cronograma).
--    MAÑANA: estuvo presente antes de la hora de corte.
--    TARDE:  estuvo presente después de la hora de corte.
--    Una jornada completa cuenta en ambos turnos, como en el formato actual.
CREATE OR REPLACE FUNCTION sp_conteo_turnos(p_sede INTEGER, p_lunes DATE, p_corte TIME)
RETURNS TABLE (fecha DATE, manana INTEGER, tarde INTEGER)
LANGUAGE sql STABLE AS $$
    WITH j AS (
        SELECT trabajadora_id, fecha,
               (entrada AT TIME ZONE 'America/Lima')::time AS h_entrada,
               (salida  AT TIME ZONE 'America/Lima')::time AS h_salida
        FROM sp_jornadas_semana(p_sede, p_lunes)
    ),
    dias AS (
        SELECT (p_lunes + g)::date AS fecha FROM generate_series(0, 6) g
    )
    SELECT d.fecha,
           COUNT(DISTINCT j.trabajadora_id) FILTER (
               WHERE j.h_entrada < p_corte
                  OR (j.h_entrada IS NULL AND j.h_salida <= p_corte))::int,
           COUNT(DISTINCT j.trabajadora_id) FILTER (
               WHERE j.h_salida > p_corte
                  OR j.h_entrada >= p_corte)::int
    FROM dias d
    LEFT JOIN j ON j.fecha = d.fecha
    GROUP BY d.fecha
    ORDER BY d.fecha;
$$;

-- 3) Resumen del día por sede, para el panel en vivo.
CREATE OR REPLACE FUNCTION sp_resumen_del_dia(p_fecha DATE)
RETURNS TABLE (sede_id INTEGER, sede VARCHAR, marcaciones INTEGER, en_revision INTEGER, presentes INTEGER)
LANGUAGE sql STABLE AS $$
    SELECT s.id, s.nombre,
           COUNT(m.id)::int,
           COUNT(m.id) FILTER (WHERE m.estado = 'EN_REVISION')::int,
           COUNT(DISTINCT m.trabajadora_id) FILTER (WHERE m.estado <> 'RECHAZADA')::int
    FROM sede s
    LEFT JOIN marcacion m ON m.sede_id = s.id AND m.fecha = p_fecha
    WHERE s.activa
    GROUP BY s.id, s.nombre
    ORDER BY s.nombre;
$$;
