-- =====================================================================
-- Ofertas por variante (color + talla), hasta agotar stock
-- Fecha: 2026-12-01
--
-- Regla de negocio:
--   * variante.precio_oferta = precio final de oferta (NULL = sin oferta).
--   * Vigente si: precio_oferta > 0, menor a COALESCE(modelo_color.precio, modelo.precio)
--     y stock global (SUM de inventario de todas las sucursales, estado_inventario = 1) > 0.
--   * Al quedar el stock global en 0 el back pone precio_oferta = NULL (no se reactiva
--     si luego vuelve stock).
--   * variante.oferta_hasta: reservada (la usa el catálogo público); hoy siempre NULL.
--   * Aplica al POS y al catálogo público (FE-Catalogo/be, flag OFERTAS_HABILITADAS=true).
--
-- NOTA: con spring.jpa.hibernate.ddl-auto=update Hibernate crea estas columnas
-- solo al arrancar. Ejecutar este ALTER manualmente solo si se prefiere
-- controlar la migración (si las columnas ya existen, MySQL dará error 1060: ignorar).
-- No modifica datos existentes.
-- =====================================================================

ALTER TABLE variante
    ADD COLUMN precio_oferta DOUBLE NULL,
    ADD COLUMN oferta_hasta DATETIME NULL;

-- Revertir (quita todas las ofertas sin borrar columnas):
-- UPDATE variante SET precio_oferta = NULL, oferta_hasta = NULL;
