package com.sistemasTarija.romeroChampions.inventario.application.dto.oferta;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

/** Fila del listado central de ofertas. */
@Getter
@Setter
@Builder
public class OfertaActivaDTO {
    private Integer idVariante;
    private Integer idModelo;
    private String nombreModelo;
    private String nombreColor;
    private String codigoHexColor;
    private String codigoModeloColor;
    private String nombreTalla;
    private String fotoUrl;
    private Double precioBase;
    private Double precioOferta;
    private Integer porcentaje;
    private Double costo;
    private Integer stockGlobal;
    /** false si el precio base bajo por debajo de la oferta o ya no hay stock: no se aplica. */
    private Boolean vigente;
}
