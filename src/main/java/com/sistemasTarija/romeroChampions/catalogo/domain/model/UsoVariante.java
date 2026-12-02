package com.sistemasTarija.romeroChampions.catalogo.domain.model;

/**
 * Historial de una variante: si tiene stock, ingresos (drops) o ventas no se puede borrar.
 */
public record UsoVariante(
        Integer idColor,
        Integer idTalla,
        Integer idVariante,
        long stock,
        long recepciones,
        long ventas
) {
    public boolean tieneHistorial() {
        return stock > 0 || recepciones > 0 || ventas > 0;
    }
}
