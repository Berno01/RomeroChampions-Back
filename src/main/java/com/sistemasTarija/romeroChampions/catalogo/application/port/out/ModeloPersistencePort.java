package com.sistemasTarija.romeroChampions.catalogo.application.port.out;

import com.sistemasTarija.romeroChampions.catalogo.domain.model.Modelo;
import com.sistemasTarija.romeroChampions.catalogo.domain.model.UsoVariante;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ModeloPersistencePort {
    Modelo saveModelo(Modelo modelo);
    Optional<Modelo> findById(Integer id);
    List<Modelo> findAll();
    List<Modelo> findAllListado();
    boolean existsByNombre(String nombre);
    /** Crea las variantes faltantes (color x talla) del modelo. Devuelve cuántas creó. Nunca borra. */
    int agregarVariantesFaltantes(Integer idModelo, List<Integer> idsTallas);
    boolean existenTallas(List<Integer> idsTallas);
    /** Historial (stock, ingresos, ventas) de todas las variantes del modelo. */
    List<UsoVariante> findUsoVariantes(Integer idModelo);
    /** Nombre de cada talla por id. */
    Map<Integer, String> findNombresTallas(Collection<Integer> idsTallas);
    /** Borra inventario sin stock de esas variantes (antes de eliminarlas). */
    void limpiarInventarioSinStock(List<Integer> idsVariantes);
    /** Elimina de todos los colores del modelo las variantes de esa talla. Devuelve cuántas borró. */
    int eliminarVariantesDeTalla(Integer idModelo, Integer idTalla);
}
