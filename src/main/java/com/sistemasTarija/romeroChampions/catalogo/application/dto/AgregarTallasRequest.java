package com.sistemasTarija.romeroChampions.catalogo.application.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AgregarTallasRequest {
    @JsonProperty("idsTallas")
    private List<Integer> idsTallas;
}
