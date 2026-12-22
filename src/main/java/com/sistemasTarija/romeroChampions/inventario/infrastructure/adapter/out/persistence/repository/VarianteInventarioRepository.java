package com.sistemasTarija.romeroChampions.inventario.infrastructure.adapter.out.persistence.repository;

import com.sistemasTarija.romeroChampions.inventario.infrastructure.adapter.out.persistence.entity.modelo.VarianteInventarioEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface VarianteInventarioRepository extends JpaRepository<VarianteInventarioEntity, Integer> {

    @Query("SELECT v FROM VarianteInventarioEntity v " +
            "LEFT JOIN FETCH v.talla " +
            "WHERE v.modeloColor.id = :idModeloColor")
    List<VarianteInventarioEntity> findByModeloColorIdWithTalla(@Param("idModeloColor") Integer idModeloColor);

    /** Todas las variantes de un modelo (con talla y color) en una sola consulta. */
    @Query("SELECT v FROM VarianteInventarioEntity v " +
            "JOIN FETCH v.modeloColor mc " +
            "LEFT JOIN FETCH v.talla " +
            "WHERE mc.modelo.id = :idModelo")
    List<VarianteInventarioEntity> findByModeloIdWithTalla(@Param("idModelo") Integer idModelo);

    /*
     * ===================== OFERTAS =====================
     * Reglas compartidas con el catalogo publico (FE-Catalogo/be/.../SqlFragments.php):
     *   - precio base   = COALESCE(modelo_color.precio, modelo.precio)
     *   - stock global  = SUM(inventario.stock_inventario) con estado_inventario = 1
     *
     * Columnas de las filas devueltas por las consultas de precios/estado:
     *   [0] id_variante  [1] precio_base  [2] costo  [3] precio_oferta  [4] stock_global
     */

    @Query(value = "SELECT v.id_variante, COALESCE(mc.precio, m.precio), COALESCE(mc.costo_actual, m.costo_actual), " +
            "v.precio_oferta, " +
            "COALESCE((SELECT SUM(i.stock_inventario) FROM inventario i " +
            "          WHERE i.id_variante = v.id_variante AND i.estado_inventario = 1), 0) " +
            "FROM variante v " +
            "JOIN modelo_color mc ON mc.id_modelo_color = v.id_modelo_color " +
            "JOIN modelo m ON m.id_modelo = mc.id_modelo " +
            "WHERE m.id_modelo = :idModelo",
            nativeQuery = true)
    List<Object[]> findPreciosYStockByModelo(@Param("idModelo") Integer idModelo);

    @Query(value = "SELECT v.id_variante, COALESCE(mc.precio, m.precio), COALESCE(mc.costo_actual, m.costo_actual), " +
            "v.precio_oferta, " +
            "COALESCE((SELECT SUM(i.stock_inventario) FROM inventario i " +
            "          WHERE i.id_variante = v.id_variante AND i.estado_inventario = 1), 0) " +
            "FROM variante v " +
            "JOIN modelo_color mc ON mc.id_modelo_color = v.id_modelo_color " +
            "JOIN modelo m ON m.id_modelo = mc.id_modelo " +
            "WHERE v.id_variante IN (:ids)",
            nativeQuery = true)
    List<Object[]> findPreciosYStockByIds(@Param("ids") Collection<Integer> ids);

    /**
     * Todas las variantes con precio de oferta cargado (vigente o no), con datos para el listado.
     * Columnas: [0] id_variante [1] precio_base [2] costo [3] precio_oferta [4] stock_global
     *           [5] id_modelo [6] nombre_modelo [7] nombre_color [8] codigo_hex [9] codigo_modelo_color
     *           [10] nombre_talla [11] foto_url
     */
    @Query(value = "SELECT v.id_variante, COALESCE(mc.precio, m.precio), COALESCE(mc.costo_actual, m.costo_actual), " +
            "v.precio_oferta, " +
            "COALESCE((SELECT SUM(i.stock_inventario) FROM inventario i " +
            "          WHERE i.id_variante = v.id_variante AND i.estado_inventario = 1), 0), " +
            "m.id_modelo, m.nombre_modelo, c.nombre_color, c.codigo_hex_color, mc.codigo, t.nombre_talla, mc.foto_url " +
            "FROM variante v " +
            "JOIN modelo_color mc ON mc.id_modelo_color = v.id_modelo_color " +
            "JOIN modelo m ON m.id_modelo = mc.id_modelo " +
            "LEFT JOIN color c ON c.id_color = mc.id_color " +
            "LEFT JOIN talla t ON t.id_talla = v.id_talla " +
            "WHERE v.precio_oferta IS NOT NULL AND m.estado = 1 " +
            "ORDER BY m.nombre_modelo, c.nombre_color, t.nombre_talla",
            nativeQuery = true)
    List<Object[]> findOfertasCargadas();

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE VarianteInventarioEntity v SET v.precioOferta = :precioOferta, v.ofertaHasta = NULL " +
            "WHERE v.id = :idVariante")
    int asignarOferta(@Param("idVariante") Integer idVariante, @Param("precioOferta") Double precioOferta);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE VarianteInventarioEntity v SET v.precioOferta = NULL, v.ofertaHasta = NULL " +
            "WHERE v.id IN :ids AND v.precioOferta IS NOT NULL")
    int quitarOfertas(@Param("ids") Collection<Integer> ids);
}
