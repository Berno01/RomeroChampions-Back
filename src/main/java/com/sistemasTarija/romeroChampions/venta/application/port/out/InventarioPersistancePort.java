package com.sistemasTarija.romeroChampions.venta.application.port.out;

import com.sistemasTarija.romeroChampions.venta.domain.model.Inventario;

import java.util.List;
import java.util.Optional;

public interface InventarioPersistancePort {
    Optional<Inventario> findById(Integer idInventario);
    Inventario save(Inventario idInventario);
    List<Inventario> findAll();
    Optional<Inventario> findByIdVarianteAndIdSucursal(Integer idVariante, Integer idSucursal);
    Optional<Double> findCostoActualByIdVariante(Integer idVariante);

    /**
     * Regla "hasta agotar stock": si la variante tiene oferta y su stock global
     * (todas las sucursales) quedo en 0, se le quita la oferta. Llamar despues de
     * cada movimiento que BAJA stock. Si luego vuelve stock, la oferta no se reactiva.
     */
    void desactivarOfertaSiAgotada(Integer idVariante);




}
