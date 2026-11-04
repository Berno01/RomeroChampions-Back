package com.sistemasTarija.romeroChampions.catalogo.application.dto;

import com.sistemasTarija.romeroChampions.catalogo.application.dto.options.OptionDTO;
import com.sistemasTarija.romeroChampions.catalogo.application.dto.options.ColorDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ModeloDTO {
    private Integer id;
    private String nombre;
    private Double precio;
    private Double costoActual;
    private OptionDTO marca;
    private OptionDTO categoria;
    private OptionDTO estilo;
    private OptionDTO genero;
    private List<ModeloColorDTO> colores;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ModeloColorDTO {
        private Integer id;
        private String codigo;
        private String fotoUrl;
        private List<String> fotos;
        private Double precio;          // valor propio del color (null = hereda del modelo)
        private Double costoActual;     // valor propio del color (null = hereda del modelo)
        private Double precioEfectivo;  // precio que realmente se aplica
        private Double costoEfectivo;   // costo que realmente se aplica
        private ColorDTO color;
        private List<VarianteDTO> variantes;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class VarianteDTO {
        private Integer id;
        private OptionDTO talla;
    }
}
