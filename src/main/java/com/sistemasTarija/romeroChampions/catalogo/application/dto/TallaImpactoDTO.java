package com.sistemasTarija.romeroChampions.catalogo.application.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Qué pasaría al quitar una talla del modelo (en todos sus colores).
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TallaImpactoDTO {
    @JsonProperty("idTalla")
    private Integer idTalla;
    @JsonProperty("nombreTalla")
    private String nombreTalla;
    @JsonProperty("variantes")
    private long variantes;
    @JsonProperty("stock")
    private long stock;
    @JsonProperty("recepciones")
    private long recepciones;
    @JsonProperty("ventas")
    private long ventas;
    @JsonProperty("eliminable")
    private boolean eliminable;
    /** Explicación lista para mostrar cuando no es eliminable */
    @JsonProperty("motivo")
    private String motivo;
}
