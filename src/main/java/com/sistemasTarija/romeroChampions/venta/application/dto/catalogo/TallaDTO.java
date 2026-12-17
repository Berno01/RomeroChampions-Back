package com.sistemasTarija.romeroChampions.venta.application.dto.catalogo;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TallaDTO {
    private Integer idVariante; // El ID que se manda al carrito
    private String nombreTalla;
    private Integer stock;
    private Double precioOferta; // Solo si la oferta esta vigente (menor al precio del color)

    public TallaDTO(Integer idVariante, String nombreTalla, Integer stock) {
        this(idVariante, nombreTalla, stock, null);
    }

    public TallaDTO(Integer idVariante, String nombreTalla, Integer stock, Double precioOferta) {
        this.idVariante = idVariante;
        this.nombreTalla = nombreTalla;
        this.stock = stock;
        this.precioOferta = precioOferta;
    }
}