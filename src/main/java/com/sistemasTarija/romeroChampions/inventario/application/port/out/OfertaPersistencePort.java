package com.sistemasTarija.romeroChampions.inventario.application.port.out;

import com.sistemasTarija.romeroChampions.inventario.application.dto.oferta.OfertaActivaDTO;
import com.sistemasTarija.romeroChampions.inventario.domain.model.PrecioVariante;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface OfertaPersistencePort {
    Map<Integer, PrecioVariante> findPreciosByModelo(Integer idModelo);

    List<PrecioVariante> findPreciosByIds(Collection<Integer> idVariantes);

    List<OfertaActivaDTO> findOfertasCargadas();

    void asignarOferta(Integer idVariante, Double precioOferta);

    int quitarOfertas(Collection<Integer> idVariantes);
}
