package com.sistemasTarija.romeroChampions.catalogo.infrastructure.adapter.out.persistence.repository;

import com.sistemasTarija.romeroChampions.catalogo.infrastructure.adapter.out.persistence.entity.ModeloCatalogoEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ModeloRepository extends JpaRepository<ModeloCatalogoEntity, Integer> {
    boolean existsByNombre(String nombre);
    List<ModeloCatalogoEntity> findByEstadoTrue();
    
    @org.springframework.data.jpa.repository.Query("SELECT DISTINCT m FROM ModeloCatalogoEntity m " +
           "LEFT JOIN FETCH m.colores mc " +
           "LEFT JOIN FETCH mc.color " +
           "LEFT JOIN FETCH m.marca " +
           "LEFT JOIN FETCH m.categoria " +
           "LEFT JOIN FETCH m.estilo " +
           "LEFT JOIN FETCH m.genero " +
           "WHERE m.estado = true " +
           "ORDER BY m.id DESC")
    List<ModeloCatalogoEntity> findAllWithColores();

    List<ModeloCatalogoEntity> findByEstadoTrueOrderByIdDesc();

    /**
     * Uso de cada variante del modelo: [id_color, id_talla, id_variante, stock, recepciones, ventas].
     */
    @org.springframework.data.jpa.repository.Query(value =
            "SELECT mc.id_color, v.id_talla, v.id_variante, " +
            "  (SELECT COALESCE(SUM(i.stock_inventario), 0) FROM inventario i " +
            "     WHERE i.id_variante = v.id_variante AND i.stock_inventario > 0), " +
            "  (SELECT COUNT(*) FROM detalle_recepcion dr WHERE dr.id_variante = v.id_variante), " +
            "  (SELECT COUNT(*) FROM detalle_venta dv WHERE dv.id_variante = v.id_variante) " +
            "FROM variante v " +
            "JOIN modelo_color mc ON mc.id_modelo_color = v.id_modelo_color " +
            "WHERE mc.id_modelo = :idModelo",
            nativeQuery = true)
    List<Object[]> findUsoVariantes(@org.springframework.data.repository.query.Param("idModelo") Integer idModelo);

    /** Borra filas de inventario (sin stock) de variantes que se van a eliminar. */
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query(value =
            "DELETE FROM inventario WHERE id_variante IN (:ids) AND stock_inventario <= 0",
            nativeQuery = true)
    int deleteInventarioSinStock(@org.springframework.data.repository.query.Param("ids") List<Integer> idsVariantes);
}
