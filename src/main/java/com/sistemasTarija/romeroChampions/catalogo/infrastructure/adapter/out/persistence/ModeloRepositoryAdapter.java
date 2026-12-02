package com.sistemasTarija.romeroChampions.catalogo.infrastructure.adapter.out.persistence;

import com.sistemasTarija.romeroChampions.catalogo.application.port.out.ModeloPersistencePort;
import com.sistemasTarija.romeroChampions.catalogo.domain.model.Modelo;
import com.sistemasTarija.romeroChampions.catalogo.domain.model.ModeloColor;
import com.sistemasTarija.romeroChampions.catalogo.domain.model.ModeloColorFoto;
import com.sistemasTarija.romeroChampions.catalogo.domain.model.UsoVariante;
import com.sistemasTarija.romeroChampions.catalogo.domain.model.Variante;
import com.sistemasTarija.romeroChampions.catalogo.infrastructure.adapter.out.persistence.entity.ModeloCatalogoEntity;
import com.sistemasTarija.romeroChampions.catalogo.infrastructure.adapter.out.persistence.entity.ModeloColorCatalogoEntity;
import com.sistemasTarija.romeroChampions.catalogo.infrastructure.adapter.out.persistence.entity.ModeloColorFotoCatalogoEntity;
import com.sistemasTarija.romeroChampions.catalogo.infrastructure.adapter.out.persistence.entity.VarianteCatalogoEntity;
import com.sistemasTarija.romeroChampions.catalogo.infrastructure.adapter.out.persistence.mapper.ModeloPersistenceMapper;
import com.sistemasTarija.romeroChampions.catalogo.infrastructure.adapter.out.persistence.repository.ModeloRepository;
import com.sistemasTarija.romeroChampions.catalogo.infrastructure.adapter.out.persistence.repository.TallaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ModeloRepositoryAdapter implements ModeloPersistencePort {

    private final ModeloRepository modeloRepository;
    private final ModeloPersistenceMapper modeloPersistenceMapper;
    private final TallaRepository tallaRepository;

    @Override
    public boolean existenTallas(List<Integer> idsTallas) {
        Set<Integer> unicos = new HashSet<>(idsTallas);
        return tallaRepository.findAllById(unicos).size() == unicos.size();
    }

    @Override
    public List<UsoVariante> findUsoVariantes(Integer idModelo) {
        return modeloRepository.findUsoVariantes(idModelo).stream()
                .map(r -> new UsoVariante(
                        toInt(r[0]), toInt(r[1]), toInt(r[2]),
                        toLong(r[3]), toLong(r[4]), toLong(r[5])))
                .collect(Collectors.toList());
    }

    @Override
    public Map<Integer, String> findNombresTallas(Collection<Integer> idsTallas) {
        Map<Integer, String> nombres = new HashMap<>();
        tallaRepository.findAllById(new HashSet<>(idsTallas))
                .forEach(t -> nombres.put(t.getId(), t.getNombre()));
        return nombres;
    }

    @Override
    public void limpiarInventarioSinStock(List<Integer> idsVariantes) {
        if (idsVariantes != null && !idsVariantes.isEmpty()) {
            modeloRepository.deleteInventarioSinStock(idsVariantes);
        }
    }

    @Override
    public int eliminarVariantesDeTalla(Integer idModelo, Integer idTalla) {
        ModeloCatalogoEntity modelo = modeloRepository.findById(idModelo).orElse(null);
        if (modelo == null || modelo.getColores() == null) {
            return 0;
        }
        int borradas = 0;
        for (ModeloColorCatalogoEntity color : modelo.getColores()) {
            if (color.getVariantes() == null) continue;
            int antes = color.getVariantes().size();
            color.getVariantes().removeIf(v -> Objects.equals(v.getIdTalla(), idTalla));
            borradas += antes - color.getVariantes().size();
        }
        if (borradas > 0) {
            modeloRepository.save(modelo);
        }
        return borradas;
    }

    private static Integer toInt(Object o) {
        return o == null ? null : ((Number) o).intValue();
    }

    private static long toLong(Object o) {
        return o == null ? 0L : ((Number) o).longValue();
    }

    /**
     * Solo AGREGA variantes: por cada color del modelo crea la variante de cada talla que falte.
     * No borra ni modifica variantes existentes (tienen inventario y recepciones asociadas).
     */
    @Override
    public int agregarVariantesFaltantes(Integer idModelo, List<Integer> idsTallas) {
        ModeloCatalogoEntity modelo = modeloRepository.findById(idModelo).orElse(null);
        if (modelo == null || modelo.getColores() == null) {
            return 0;
        }
        int creadas = 0;
        for (ModeloColorCatalogoEntity color : modelo.getColores()) {
            if (color.getVariantes() == null) {
                color.setVariantes(new ArrayList<>());
            }
            Set<Integer> existentes = color.getVariantes().stream()
                    .map(VarianteCatalogoEntity::getIdTalla)
                    .collect(Collectors.toSet());
            for (Integer idTalla : idsTallas) {
                if (existentes.add(idTalla)) {
                    VarianteCatalogoEntity nueva = new VarianteCatalogoEntity();
                    nueva.setIdTalla(idTalla);
                    nueva.setModeloColor(color);
                    color.getVariantes().add(nueva);
                    creadas++;
                }
            }
        }
        if (creadas > 0) {
            modeloRepository.save(modelo);
        }
        return creadas;
    }

    @Override
    public Modelo saveModelo(Modelo modelo) {
        // Si es una actualización (tiene ID), cargar la entidad existente
        if (modelo.getId() != null) {
            Optional<ModeloCatalogoEntity> existingEntityOpt = modeloRepository.findById(modelo.getId());
            
            if (existingEntityOpt.isPresent()) {
                ModeloCatalogoEntity existingEntity = existingEntityOpt.get();
                
                // Actualizar campos básicos del modelo usando los IDs directamente
                existingEntity.setNombre(modelo.getNombre());
                existingEntity.setIdMarca(modelo.getIdMarca());
                existingEntity.setIdCategoria(modelo.getIdCategoria());
                existingEntity.setIdEstilo(modelo.getIdEstilo());
                existingEntity.setIdGenero(modelo.getIdGenero());
                existingEntity.setPrecio(modelo.getPrecio());
                existingEntity.setCostoActual(modelo.getCostoActual());
                existingEntity.setEstado(modelo.getEstado());
                
                // Manejar colores y variantes de forma inteligente (sin eliminar, solo actualizar/agregar)
                updateColoresYVariantes(existingEntity, modelo);
                
                ModeloCatalogoEntity savedEntity = modeloRepository.save(existingEntity);
                return modeloPersistenceMapper.toDomain(savedEntity);
            }
        }
        
        // Si es nuevo modelo (sin ID)
        ModeloCatalogoEntity entity = modeloPersistenceMapper.toEntity(modelo);
        
        // Asegurar que la relación bidireccional esté correctamente establecida antes de guardar
        if (entity.getColores() != null) {
            entity.getColores().forEach(color -> {
                color.setModelo(entity);
                if (color.getVariantes() != null) {
                    color.getVariantes().forEach(variante -> variante.setModeloColor(color));
                }
                if (color.getFotos() != null) {
                    color.getFotos().forEach(foto -> foto.setModeloColor(color));
                }
            });
        }
        
        ModeloCatalogoEntity savedEntity = modeloRepository.save(entity);
        return modeloPersistenceMapper.toDomain(savedEntity);
    }
    
    private void updateColoresYVariantes(ModeloCatalogoEntity existingEntity, Modelo modelo) {
        // Crear set de idColor que vienen en el request
        Set<Integer> requestedColorIds = modelo.getColores().stream()
                .map(ModeloColor::getIdColor)
                .collect(Collectors.toSet());
        
        // ELIMINAR colores que NO vienen en el request
        existingEntity.getColores().removeIf(color -> !requestedColorIds.contains(color.getIdColor()));
        
        // Crear un mapa de colores existentes por idColor para acceso rápido
        Map<Integer, ModeloColorCatalogoEntity> existingColorMap = existingEntity.getColores().stream()
                .collect(Collectors.toMap(
                        ModeloColorCatalogoEntity::getIdColor,
                        color -> color,
                        (c1, c2) -> c1
                ));
        
        // Procesar cada color del request
        for (ModeloColor modeloColor : modelo.getColores()) {
            ModeloColorCatalogoEntity existingColor = existingColorMap.get(modeloColor.getIdColor());
            
            if (existingColor != null) {
                // El color YA EXISTE: actualizar foto, codigo y recrear variantes
                existingColor.setFotoUrl(modeloColor.getFotoUrl());
                existingColor.setCodigo(modeloColor.getCodigo());
                existingColor.setPrecio(modeloColor.getPrecio());
                existingColor.setCostoActual(modeloColor.getCostoActual());
                updateVariantes(existingColor, modeloColor);
                replaceFotos(existingColor, modeloColor);
            } else {
                // Color NUEVO: AGREGAR a la lista
                ModeloColorCatalogoEntity newColor = new ModeloColorCatalogoEntity();
                newColor.setFotoUrl(modeloColor.getFotoUrl());
                newColor.setCodigo(modeloColor.getCodigo());
                newColor.setPrecio(modeloColor.getPrecio());
                newColor.setCostoActual(modeloColor.getCostoActual());
                newColor.setIdColor(modeloColor.getIdColor());
                newColor.setModelo(existingEntity);
                newColor.setVariantes(new ArrayList<>());
                newColor.setFotos(new ArrayList<>());
                
                // Agregar las variantes del color nuevo
                if (modeloColor.getVariantes() != null) {
                    for (Variante variante : modeloColor.getVariantes()) {
                        VarianteCatalogoEntity varianteEntity = new VarianteCatalogoEntity();
                        varianteEntity.setIdTalla(variante.getIdTalla());
                        varianteEntity.setModeloColor(newColor);
                        newColor.getVariantes().add(varianteEntity);
                    }
                }

                replaceFotos(newColor, modeloColor);
                
                existingEntity.getColores().add(newColor);
            }
        }
    }
    
    private void updateVariantes(ModeloColorCatalogoEntity existingColor, ModeloColor modeloColor) {
        // Crear set de idTalla que vienen en el request
        Set<Integer> requestedTallaIds = modeloColor.getVariantes().stream()
                .map(Variante::getIdTalla)
                .collect(Collectors.toSet());
        
        // ELIMINAR variantes que NO vienen en el request
        existingColor.getVariantes().removeIf(variante -> !requestedTallaIds.contains(variante.getIdTalla()));
        
        // Crear set de tallas existentes después de la limpieza
        Set<Integer> existingTallas = existingColor.getVariantes().stream()
                .map(VarianteCatalogoEntity::getIdTalla)
                .collect(Collectors.toSet());
        
        // AGREGAR variantes nuevas
        if (modeloColor.getVariantes() != null) {
            for (Variante variante : modeloColor.getVariantes()) {
                if (!existingTallas.contains(variante.getIdTalla())) {
                    VarianteCatalogoEntity newVariante = new VarianteCatalogoEntity();
                    newVariante.setIdTalla(variante.getIdTalla());
                    newVariante.setModeloColor(existingColor);
                    existingColor.getVariantes().add(newVariante);
                }
            }
        }
    }

    private void replaceFotos(ModeloColorCatalogoEntity colorEntity, ModeloColor modeloColor) {
        List<ModeloColorFoto> requestedFotos = modeloColor.getFotos();
        boolean hasExplicitFotos = requestedFotos != null && !requestedFotos.isEmpty();
        boolean hasPrincipalFoto = modeloColor.getFotoUrl() != null && !modeloColor.getFotoUrl().isBlank();

        if (!hasExplicitFotos && !hasPrincipalFoto) {
            return;
        }

        List<String> orderedUrls = new ArrayList<>();

        if (hasPrincipalFoto) {
            orderedUrls.add(modeloColor.getFotoUrl());
        }

        if (hasExplicitFotos) {
            for (ModeloColorFoto foto : requestedFotos) {
                if (foto == null || foto.getFotoUrl() == null) {
                    continue;
                }
                String url = foto.getFotoUrl().trim();
                if (!url.isBlank() && !orderedUrls.contains(url)) {
                    orderedUrls.add(url);
                }
            }
        }

        if (orderedUrls.isEmpty()) {
            return;
        }

        if (colorEntity.getFotos() == null) {
            colorEntity.setFotos(new ArrayList<>());
        }

        // For existing colors, force-delete current photo rows before reinserting order 1..N.
        // This avoids transient unique collisions on uk_mcf_orden during Hibernate flush ordering.
        if (colorEntity.getId() != null && !colorEntity.getFotos().isEmpty()) {
            colorEntity.getFotos().clear();
            modeloRepository.flush();
        } else {
            colorEntity.getFotos().clear();
        }

        int orden = 1;
        for (String url : orderedUrls) {
            ModeloColorFotoCatalogoEntity fotoEntity = ModeloColorFotoCatalogoEntity.builder()
                    .fotoUrl(url)
                    .orden(orden)
                    .esPrincipal(orden == 1)
                    .build();
            fotoEntity.setModeloColor(colorEntity);
            colorEntity.getFotos().add(fotoEntity);
            orden++;
        }

        colorEntity.setFotoUrl(orderedUrls.get(0));
    }

    @Override
    public Optional<Modelo> findById(Integer id) {
        return modeloRepository.findById(id)
                .map(modeloPersistenceMapper::toDomain);
    }

    @Override
    public List<Modelo> findAll() {
        return modeloRepository.findByEstadoTrueOrderByIdDesc().stream()
                .map(modeloPersistenceMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Modelo> findAllListado() {
        return modeloRepository.findAllWithColores().stream()
                .map(modeloPersistenceMapper::toDomainListado)
                .collect(Collectors.toList());
    }

    @Override
    public boolean existsByNombre(String nombre) {
        return modeloRepository.existsByNombre(nombre);
    }
}
