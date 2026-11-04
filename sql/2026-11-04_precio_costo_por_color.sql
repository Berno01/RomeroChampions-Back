-- =====================================================================
-- Precio y costo por color (modelo_color)
-- Fecha: 2026-11-04
--
-- Regla de negocio:
--   * modelo.precio / modelo.costo_actual  = valores BASE del modelo.
--   * modelo_color.precio / costo_actual   = valores PROPIOS del color (NULL = hereda el base).
--   * Precio/costo efectivo = COALESCE(modelo_color.x, modelo.x)
--   * Al vender, el costo efectivo se congela en detalle_venta.costo_unitario
--     (y la ganancia en ganancia_unitaria / ganancia_total).
--
-- NOTA: con spring.jpa.hibernate.ddl-auto=update Hibernate crea estas columnas
-- solo al arrancar. Ejecutar este ALTER manualmente solo si se prefiere
-- controlar la migración (si las columnas ya existen, MySQL dará error 1060: ignorar).
-- =====================================================================

ALTER TABLE modelo_color
    ADD COLUMN precio       DOUBLE NULL,
    ADD COLUMN costo_actual DOUBLE NULL;

-- No se requiere backfill: los registros existentes quedan en NULL y heredan
-- el precio/costo del modelo, así que todo sigue funcionando igual que antes.


-- =====================================================================
-- CONSULTAS DE CONTROL / AUDITORÍA
-- =====================================================================

-- 1) Precio y costo efectivo por color
SELECT m.id_modelo, m.nombre_modelo, mc.id_modelo_color, mc.codigo,
       m.precio       AS precio_base,  mc.precio       AS precio_color,
       COALESCE(mc.precio, m.precio)             AS precio_efectivo,
       m.costo_actual AS costo_base,   mc.costo_actual AS costo_color,
       COALESCE(mc.costo_actual, m.costo_actual) AS costo_efectivo
FROM modelo m
JOIN modelo_color mc ON mc.id_modelo = m.id_modelo
WHERE m.estado = 1
ORDER BY m.id_modelo, mc.codigo;

-- 2) Detalles de venta SIN costo congelado (ventas antiguas, antes del snapshot).
--    Estas ventas tienen ganancia poco confiable.
SELECT dv.*
FROM detalle_venta dv
WHERE dv.costo_unitario IS NULL;

-- 3) Comparar el costo congelado en cada venta vs. el costo vigente hoy.
--    Diferencias != 0 son NORMALES (el costo cambió después de vender) y
--    confirman que el histórico se conserva.
SELECT dv.id_variante, mc.codigo,
       dv.costo_unitario                            AS costo_al_vender,
       COALESCE(mc.costo_actual, m.costo_actual)    AS costo_vigente,
       dv.precio_unitario                           AS precio_al_vender,
       COALESCE(mc.precio, m.precio)                AS precio_vigente
FROM detalle_venta dv
JOIN variante v      ON v.id_variante = dv.id_variante
JOIN modelo_color mc ON mc.id_modelo_color = v.id_modelo_color
JOIN modelo m        ON m.id_modelo = mc.id_modelo
WHERE dv.costo_unitario <> COALESCE(mc.costo_actual, m.costo_actual);
