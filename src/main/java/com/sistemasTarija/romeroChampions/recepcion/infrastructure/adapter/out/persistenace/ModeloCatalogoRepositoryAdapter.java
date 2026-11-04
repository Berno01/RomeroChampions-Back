package com.sistemasTarija.romeroChampions.recepcion.infrastructure.adapter.out.persistenace;

import com.sistemasTarija.romeroChampions.recepcion.application.dto.catalogo.ResumenModeloDTO;
import com.sistemasTarija.romeroChampions.recepcion.application.port.out.ModeloCatalogoPersistancePort;
import com.sistemasTarija.romeroChampions.recepcion.infrastructure.adapter.out.persistenace.dto.ModeloRawDTO;
import com.sistemasTarija.romeroChampions.recepcion.infrastructure.adapter.out.persistenace.repository.ModeloCatalogoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class ModeloCatalogoRepositoryAdapter implements ModeloCatalogoPersistancePort {
    
    private final ModeloCatalogoRepository repository;

    @Override
    public List<ResumenModeloDTO> obtenerListadoModelos() {
        List<ResumenModeloDTO> resumen = repository.obtenerListadoModelos();

        Map<Integer, List<String>> codigosPorModelo = new LinkedHashMap<>();
        for (Object[] fila : repository.findCodigosDeModelosActivos()) {
            Integer idModelo = (Integer) fila[0];
            String codigo = (String) fila[1];
            codigosPorModelo.computeIfAbsent(idModelo, id -> new ArrayList<>()).add(codigo);
        }

        resumen.forEach(dto -> {
            dto.setCodigos(codigosPorModelo.getOrDefault(dto.getIdModelo(), List.of()));
        });
        
        return resumen;
    }

    @Override
    public List<ModeloRawDTO> obtenerDetalleModeloRaw(Integer idModelo) {
        return repository.obtenerDetalleModeloRaw(idModelo);
    }
}
