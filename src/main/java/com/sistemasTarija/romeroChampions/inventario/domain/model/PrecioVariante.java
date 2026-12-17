package com.sistemasTarija.romeroChampions.inventario.domain.model;

/**
 * Precio, costo, oferta y stock global (todas las sucursales) de una variante.
 * Mismas reglas que el catalogo publico: precio base = precio del color o, si no tiene, el del modelo.
 */
public record PrecioVariante(Integer idVariante, Double precioBase, Double costo, Double precioOferta, Integer stockGlobal) {

    /** La oferta se muestra/cobra solo si es positiva, menor al precio base y queda stock. */
    public boolean ofertaVigente() {
        return precioOferta != null && precioOferta > 0
                && precioBase != null && precioOferta < precioBase
                && stockGlobal != null && stockGlobal > 0;
    }

    public Integer porcentajeDescuento() {
        if (precioOferta == null || precioBase == null || precioBase <= 0) return null;
        return (int) Math.round((1 - precioOferta / precioBase) * 100);
    }
}
