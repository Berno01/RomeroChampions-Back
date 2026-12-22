package com.sistemasTarija.romeroChampions.inventario.infrastructure.adapter.out.persistence;

import com.sistemasTarija.romeroChampions.inventario.application.dto.InventarioResumenDTO;
import com.sistemasTarija.romeroChampions.inventario.application.port.out.InventarioPersistencePort;
import com.sistemasTarija.romeroChampions.inventario.domain.model.*;
import com.sistemasTarija.romeroChampions.inventario.infrastructure.adapter.out.persistence.entity.InventarioEntity;
import com.sistemasTarija.romeroChampions.inventario.infrastructure.adapter.out.persistence.entity.SucursalEntity;
import com.sistemasTarija.romeroChampions.inventario.infrastructure.adapter.out.persistence.entity.modelo.*;
import com.sistemasTarija.romeroChampions.inventario.infrastructure.adapter.out.persistence.mapper.*;
import com.sistemasTarija.romeroChampions.inventario.infrastructure.adapter.out.persistence.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class InventarioRepositoryAdapter implements InventarioPersistencePort {
    
    private final InventarioRepository inventarioRepository;
    private final ModeloInventarioRepository modeloRepository;
    private final ModeloColorInventarioRepository modeloColorRepository;
    private final VarianteInventarioRepository varianteRepository;
    private final SucursalRepository sucursalRepository;
    
    private final InventarioPersistenceMapper inventarioMapper;
    private final ModeloPersistenceMapper modeloMapper;
    private final SucursalPersistenceMapper sucursalMapper;
    
    @Override
    public List<InventarioResumenDTO> obtenerResumenGlobal() {
        // Query optimizada ejecutada directamente en BD
        List<InventarioResumenDTO> resumen = inventarioRepository.obtenerResumenGlobal();
        
        // Códigos de todos los modelos en UNA consulta (antes era una consulta por modelo:
        // con cientos de modelos y la BD remota, eso hacía el listado lentísimo).
        Map<Integer, List<String>> codigosPorModelo = new HashMap<>();
        for (Object[] fila : modeloColorRepository.findCodigosDeModelosActivos()) {
            codigosPorModelo.computeIfAbsent((Integer) fila[0], id -> new ArrayList<>()).add((String) fila[1]);
        }
        resumen.forEach(dto -> dto.setCodigos(codigosPorModelo.getOrDefault(dto.getIdModelo(), List.of())));

        return resumen;
    }

    @Override
    public Optional<Modelo> findModeloById(Integer idModelo) {
        Optional<ModeloInventarioEntity> modeloEntity = modeloRepository.findByIdWithRelations(idModelo);

        if (modeloEntity.isEmpty()) {
            return Optional.empty();
        }

        List<ModeloColorInventarioEntity> coloresEntities = modeloColorRepository.findByModeloIdWithColor(idModelo);
        Modelo modelo = modeloMapper.toDomain(modeloEntity.get(), coloresEntities);

        // Todas las variantes del modelo en una sola consulta, agrupadas por color
        Map<Integer, List<Variante>> variantesPorColor = new HashMap<>();
        for (VarianteInventarioEntity v : varianteRepository.findByModeloIdWithTalla(idModelo)) {
            variantesPorColor.computeIfAbsent(v.getModeloColor().getId(), id -> new ArrayList<>())
                    .add(modeloMapper.varianteToDomain(v));
        }
        for (int i = 0; i < coloresEntities.size(); i++) {
            modelo.getColores().get(i).setVariantes(
                    variantesPorColor.getOrDefault(coloresEntities.get(i).getId(), new ArrayList<>()));
        }

        return Optional.of(modelo);
    }
    
    @Override
    public List<Inventario> findInventariosByModelo(Integer idModelo) {
        List<InventarioEntity> entities = inventarioRepository.findInventariosByModelo(idModelo);
        
        return entities.stream()
                .map(inventarioMapper::toDomain)
                .collect(Collectors.toList());
    }
    
    @Override
    public List<Sucursal> findAllSucursales() {
        List<SucursalEntity> entities = sucursalRepository.findAllByEstadoTrue();
        
        return entities.stream()
                .map(sucursalMapper::toDomain)
                .collect(Collectors.toList());
    }
}
