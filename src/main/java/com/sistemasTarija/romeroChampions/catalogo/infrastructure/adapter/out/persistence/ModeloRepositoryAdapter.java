package com.sistemasTarija.romeroChampions.catalogo.infrastructure.adapter.out.persistence;

import com.sistemasTarija.romeroChampions.catalogo.application.port.out.ModeloPersistencePort;
import com.sistemasTarija.romeroChampions.catalogo.domain.model.Modelo;
import com.sistemasTarija.romeroChampions.catalogo.domain.model.ModeloColor;
import com.sistemasTarija.romeroChampions.catalogo.domain.model.ModeloColorFoto;
import com.sistemasTarija.romeroChampions.catalogo.domain.model.Variante;
import com.sistemasTarija.romeroChampions.catalogo.infrastructure.adapter.out.persistence.entity.ModeloCatalogoEntity;
import com.sistemasTarija.romeroChampions.catalogo.infrastructure.adapter.out.persistence.entity.ModeloColorCatalogoEntity;
import com.sistemasTarija.romeroChampions.catalogo.infrastructure.adapter.out.persistence.entity.ModeloColorFotoCatalogoEntity;
import com.sistemasTarija.romeroChampions.catalogo.infrastructure.adapter.out.persistence.entity.VarianteCatalogoEntity;
import com.sistemasTarija.romeroChampions.catalogo.infrastructure.adapter.out.persistence.mapper.ModeloPersistenceMapper;
import com.sistemasTarija.romeroChampions.catalogo.infrastructure.adapter.out.persistence.repository.ModeloRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ModeloRepositoryAdapter implements ModeloPersistencePort {

    private final ModeloRepository modeloRepository;
    private final ModeloPersistenceMapper modeloPersistenceMapper;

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
