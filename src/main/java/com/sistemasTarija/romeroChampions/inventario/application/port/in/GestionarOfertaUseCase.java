package com.sistemasTarija.romeroChampions.inventario.application.port.in;

import com.sistemasTarija.romeroChampions.inventario.application.dto.oferta.AplicarOfertaRequest;
import com.sistemasTarija.romeroChampions.inventario.application.dto.oferta.OfertaActivaDTO;
import com.sistemasTarija.romeroChampions.inventario.application.dto.oferta.ResultadoOfertaDTO;

import java.util.List;

public interface GestionarOfertaUseCase {
    ResultadoOfertaDTO aplicar(AplicarOfertaRequest request, Integer idUsuario);

    int quitar(List<Integer> idVariantes, Integer idUsuario);

    List<OfertaActivaDTO> listar(Integer idUsuario);
}
