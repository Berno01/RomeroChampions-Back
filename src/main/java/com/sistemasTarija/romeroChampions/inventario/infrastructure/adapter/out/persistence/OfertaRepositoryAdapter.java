package com.sistemasTarija.romeroChampions.inventario.infrastructure.adapter.out.persistence;

import com.sistemasTarija.romeroChampions.inventario.application.dto.oferta.OfertaActivaDTO;
import com.sistemasTarija.romeroChampions.inventario.application.port.out.OfertaPersistencePort;
import com.sistemasTarija.romeroChampions.inventario.domain.model.PrecioVariante;
import com.sistemasTarija.romeroChampions.inventario.infrastructure.adapter.out.persistence.repository.VarianteInventarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class OfertaRepositoryAdapter implements OfertaPersistencePort {

    private final VarianteInventarioRepository varianteRepository;

    @Override
    public Map<Integer, PrecioVariante> findPreciosByModelo(Integer idModelo) {
        Map<Integer, PrecioVariante> resultado = new LinkedHashMap<>();
        for (Object[] fila : varianteRepository.findPreciosYStockByModelo(idModelo)) {
            PrecioVariante pv = toPrecioVariante(fila);
            resultado.put(pv.idVariante(), pv);
        }
        return resultado;
    }

    @Override
    public List<PrecioVariante> findPreciosByIds(Collection<Integer> idVariantes) {
        if (idVariantes == null || idVariantes.isEmpty()) return List.of();
        return varianteRepository.findPreciosYStockByIds(idVariantes).stream()
                .map(this::toPrecioVariante)
                .toList();
    }

    @Override
    public List<OfertaActivaDTO> findOfertasCargadas() {
        return varianteRepository.findOfertasCargadas().stream()
                .map(fila -> {
                    PrecioVariante pv = toPrecioVariante(fila);
                    return OfertaActivaDTO.builder()
                            .idVariante(pv.idVariante())
                            .precioBase(pv.precioBase())
                            .costo(pv.costo())
                            .precioOferta(pv.precioOferta())
                            .stockGlobal(pv.stockGlobal())
                            .porcentaje(pv.porcentajeDescuento())
                            .vigente(pv.ofertaVigente())
                            .idModelo(toInt(fila[5]))
                            .nombreModelo((String) fila[6])
                            .nombreColor((String) fila[7])
                            .codigoHexColor((String) fila[8])
                            .codigoModeloColor((String) fila[9])
                            .nombreTalla((String) fila[10])
                            .fotoUrl((String) fila[11])
                            .build();
                })
                .toList();
    }

    @Override
    public void asignarOferta(Integer idVariante, Double precioOferta) {
        varianteRepository.asignarOferta(idVariante, precioOferta);
    }

    @Override
    public int quitarOfertas(Collection<Integer> idVariantes) {
        if (idVariantes == null || idVariantes.isEmpty()) return 0;
        return varianteRepository.quitarOfertas(idVariantes);
    }

    private PrecioVariante toPrecioVariante(Object[] fila) {
        return new PrecioVariante(
                toInt(fila[0]),
                toDouble(fila[1]),
                toDouble(fila[2]),
                toDouble(fila[3]),
                toInt(fila[4])
        );
    }

    private static Integer toInt(Object valor) {
        return valor == null ? null : ((Number) valor).intValue();
    }

    private static Double toDouble(Object valor) {
        return valor == null ? null : ((Number) valor).doubleValue();
    }
}
