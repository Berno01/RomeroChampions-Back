package com.sistemasTarija.romeroChampions.venta.infrastructure.adapter.out.persistence.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class InventarioRawDTO {
    // Datos del Modelo
    private Integer idModelo;
    private String nombreModelo;
    private Double precio;
    private String nombreMarca;
    private String nombreCategoria;
    private String nombreEstilo;

    // Datos de la Variante Visual (Color)
    private String nombreColor;
    private String codigoHex;
    private String codigoModeloColor;  // Código único del modelo-color
    private String fotoUrl;
    private Double precioColor;        // COALESCE(modelo_color.precio, modelo.precio)

    // Datos de Inventario (Talla y Stock)
    private Integer idVariante;
    private String nombreTalla;
    private Integer stock;
    private Double precioOferta;       // variante.precio_oferta (null = sin oferta)
}
