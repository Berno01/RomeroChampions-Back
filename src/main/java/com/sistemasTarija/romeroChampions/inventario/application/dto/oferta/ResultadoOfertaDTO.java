package com.sistemasTarija.romeroChampions.inventario.application.dto.oferta;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResultadoOfertaDTO {
    private Integer aplicadas;
    private List<Omitida> omitidas = new ArrayList<>();

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Omitida {
        private Integer idVariante;
        private String motivo;
    }
}
