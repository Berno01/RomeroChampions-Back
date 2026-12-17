package com.sistemasTarija.romeroChampions.inventario.application.dto.oferta;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Pone en oferta (hasta agotar stock) un conjunto de variantes.
 * tipo = PORCENTAJE: valor es el % de descuento sobre el precio base de cada variante (0 < valor < 100).
 * tipo = PRECIO:     valor es el precio final de oferta, igual para todas (debe ser menor al precio base).
 */
@Getter
@Setter
@NoArgsConstructor
public class AplicarOfertaRequest {
    private List<Integer> idVariantes;
    private String tipo;
    private Double valor;
}
