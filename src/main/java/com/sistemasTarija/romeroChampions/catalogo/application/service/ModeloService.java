package com.sistemasTarija.romeroChampions.catalogo.application.service;

import com.sistemasTarija.romeroChampions.catalogo.application.dto.ModeloDTO;
import com.sistemasTarija.romeroChampions.catalogo.application.dto.ModeloListadoDTO;
import com.sistemasTarija.romeroChampions.catalogo.application.dto.RegistrarModeloRequest;
import com.sistemasTarija.romeroChampions.catalogo.application.mapper.ModeloMapper;
import com.sistemasTarija.romeroChampions.catalogo.application.port.in.ManageModeloUseCase;
import com.sistemasTarija.romeroChampions.catalogo.application.port.out.ModeloPersistencePort;
import com.sistemasTarija.romeroChampions.catalogo.domain.exception.ModeloColorFailedException;
import com.sistemasTarija.romeroChampions.catalogo.domain.exception.ModeloFailedException;
import com.sistemasTarija.romeroChampions.catalogo.domain.exception.options.TallaFailedException;
import com.sistemasTarija.romeroChampions.catalogo.domain.model.Modelo;
import com.sistemasTarija.romeroChampions.catalogo.domain.model.ModeloColor;
import com.sistemasTarija.romeroChampions.catalogo.domain.model.UsoVariante;
import com.sistemasTarija.romeroChampions.catalogo.domain.model.Variante;
import com.sistemasTarija.romeroChampions.catalogo.domain.exception.VarianteEnUsoException;
import com.sistemasTarija.romeroChampions.catalogo.application.dto.TallaImpactoDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ModeloService implements ManageModeloUseCase {

    private final ModeloPersistencePort modeloPersistencePort;
    private final ModeloMapper modeloMapper;

    @Transactional
    @Override
    public ModeloDTO createModelo(RegistrarModeloRequest request) {

        // 1. Map Request to Domain
        Modelo modelo = modeloMapper.toDomain(request);
        modelo.setEstado(true);
        validatePreciosColores(modelo);
        // 2. Generate Combinations (Business Logic)
        generateCombinations(modelo, request.getIdsTallas());

        // 3. Save
        Modelo savedModelo = modeloPersistencePort.saveModelo(modelo);

        // 4. Return DTO
        return modeloMapper.toDTO(savedModelo);
    }

    @Transactional
    @Override
    public ModeloDTO updateModelo(Integer id, RegistrarModeloRequest request) {
        // 1. Check existence
        Modelo existingModelo = modeloPersistencePort.findById(id)
                .orElseThrow(() -> new ModeloFailedException("Modelo no encontrado con id: " + id));

        // 2. Map Request to new Domain object
        Modelo modeloToUpdate = modeloMapper.toDomain(request);
        modeloToUpdate.setId(id);
        validatePreciosColores(modeloToUpdate);
        modeloToUpdate.setEstado(existingModelo.getEstado()); // Preserve state or update if needed? Usually update doesn't change logical delete state unless specified.

        // 3. Generate Combinations (Business Logic)
        generateCombinations(modeloToUpdate, request.getIdsTallas());

        // 3.1 No permitir quitar tallas/colores con historial; limpiar inventario vacío de los que sí se quitan
        prepararQuitarVariantes(existingModelo, modeloToUpdate, request.getIdsTallas());

        // 4. Save (Update)
        Modelo savedModelo = modeloPersistencePort.saveModelo(modeloToUpdate);

        return modeloMapper.toDTO(savedModelo);
    }

    @Override
    public ModeloDTO findModeloById(Integer id) {
        return modeloPersistencePort.findById(id)
                .map(modeloMapper::toDTO)
                .orElseThrow(() -> new ModeloFailedException("Modelo no encontrado con id: " + id));
    }

    @Override
    public List<ModeloDTO> findAllModelos() {
        return modeloPersistencePort.findAll().stream()
                .map(modeloMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    @Override
    public List<ModeloListadoDTO> findAllModelosListado() {
        // Uses optimized persistence method (avoids variants loading) and optimized mapper (avoids variants serialization)
        return modeloPersistencePort.findAllListado().stream()
                .map(modeloMapper::toListadoDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    @Override
    public void deleteModelo(Integer id) {
        Modelo modelo = modeloPersistencePort.findById(id)
                .orElseThrow(() -> new ModeloFailedException("Modelo no encontrado con id: " + id));
        
        modelo.setEstado(false);
        modeloPersistencePort.saveModelo(modelo);
    }

    @Transactional
    @Override
    public int agregarTallas(Integer idModelo, List<Integer> idsTallas) {
        Modelo modelo = modeloPersistencePort.findById(idModelo)
                .orElseThrow(() -> new ModeloFailedException("Modelo no encontrado con id: " + idModelo));
        if (!Boolean.TRUE.equals(modelo.getEstado())) {
            throw new ModeloFailedException("El modelo está inactivo");
        }
        if (modelo.getColores() == null || modelo.getColores().isEmpty()) {
            throw new ModeloFailedException("El modelo no tiene colores; agrega un color antes de agregar tallas");
        }
        List<Integer> ids = idsTallas == null ? List.of()
                : idsTallas.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (ids.isEmpty()) {
            throw new TallaFailedException("Debe indicar al menos una talla");
        }
        if (!modeloPersistencePort.existenTallas(ids)) {
            throw new TallaFailedException("Alguna de las tallas indicadas no existe");
        }
        return modeloPersistencePort.agregarVariantesFaltantes(idModelo, ids);
    }

    @Transactional(readOnly = true)
    @Override
    public List<TallaImpactoDTO> getImpactoTallas(Integer idModelo) {
        modeloPersistencePort.findById(idModelo)
                .orElseThrow(() -> new ModeloFailedException("Modelo no encontrado con id: " + idModelo));
        Map<Integer, List<UsoVariante>> porTalla = modeloPersistencePort.findUsoVariantes(idModelo).stream()
                .collect(Collectors.groupingBy(UsoVariante::idTalla, LinkedHashMap::new, Collectors.toList()));
        Map<Integer, String> nombres = modeloPersistencePort.findNombresTallas(porTalla.keySet());
        return porTalla.entrySet().stream()
                .map(e -> toImpacto(e.getKey(), nombres.getOrDefault(e.getKey(), "?"), e.getValue()))
                .collect(Collectors.toList());
    }

    @Transactional
    @Override
    public int eliminarTalla(Integer idModelo, Integer idTalla) {
        modeloPersistencePort.findById(idModelo)
                .orElseThrow(() -> new ModeloFailedException("Modelo no encontrado con id: " + idModelo));
        List<UsoVariante> usos = modeloPersistencePort.findUsoVariantes(idModelo).stream()
                .filter(u -> Objects.equals(u.idTalla(), idTalla))
                .collect(Collectors.toList());
        if (usos.isEmpty()) {
            return 0; // ya no existe: idempotente
        }
        String nombre = modeloPersistencePort.findNombresTallas(List.of(idTalla)).getOrDefault(idTalla, "?");
        TallaImpactoDTO impacto = toImpacto(idTalla, nombre, usos);
        if (!impacto.isEliminable()) {
            throw new VarianteEnUsoException(impacto.getMotivo());
        }
        modeloPersistencePort.limpiarInventarioSinStock(
                usos.stream().map(UsoVariante::idVariante).collect(Collectors.toList()));
        return modeloPersistencePort.eliminarVariantesDeTalla(idModelo, idTalla);
    }

    private TallaImpactoDTO toImpacto(Integer idTalla, String nombre, List<UsoVariante> usos) {
        long stock = usos.stream().mapToLong(UsoVariante::stock).sum();
        long recepciones = usos.stream().mapToLong(UsoVariante::recepciones).sum();
        long ventas = usos.stream().mapToLong(UsoVariante::ventas).sum();
        boolean eliminable = usos.stream().noneMatch(UsoVariante::tieneHistorial);
        return TallaImpactoDTO.builder()
                .idTalla(idTalla)
                .nombreTalla(nombre)
                .variantes(usos.size())
                .stock(stock)
                .recepciones(recepciones)
                .ventas(ventas)
                .eliminable(eliminable)
                .motivo(eliminable ? null
                        : "La talla " + nombre + " no se puede quitar: tiene " + describirUso(stock, recepciones, ventas) + ".")
                .build();
    }

    private static String describirUso(long stock, long recepciones, long ventas) {
        List<String> partes = new ArrayList<>();
        if (stock > 0) partes.add(stock + (stock == 1 ? " unidad en stock" : " unidades en stock"));
        if (recepciones > 0) partes.add(recepciones + (recepciones == 1 ? " ingreso (drop)" : " ingresos (drops)"));
        if (ventas > 0) partes.add(ventas + (ventas == 1 ? " venta" : " ventas"));
        if (partes.size() <= 1) return String.join("", partes);
        return String.join(", ", partes.subList(0, partes.size() - 1)) + " y " + partes.get(partes.size() - 1);
    }

    /**
     * Al editar un modelo, las variantes de tallas/colores desmarcados se borran.
     * Si alguna tiene historial se rechaza con un mensaje claro (antes fallaba por FK con un 500).
     */
    private void prepararQuitarVariantes(Modelo existente, Modelo nuevo, List<Integer> idsTallasPedidas) {
        Set<Integer> tallasPedidas = idsTallasPedidas == null ? Set.of() : new HashSet<>(idsTallasPedidas);
        Set<Integer> coloresPedidos = nuevo.getColores() == null ? Set.of()
                : nuevo.getColores().stream().map(ModeloColor::getIdColor).collect(Collectors.toSet());

        List<UsoVariante> aBorrar = modeloPersistencePort.findUsoVariantes(existente.getId()).stream()
                .filter(u -> !coloresPedidos.contains(u.idColor()) || !tallasPedidas.contains(u.idTalla()))
                .collect(Collectors.toList());
        if (aBorrar.isEmpty()) return;

        List<UsoVariante> conHistorial = aBorrar.stream().filter(UsoVariante::tieneHistorial).collect(Collectors.toList());
        if (!conHistorial.isEmpty()) {
            List<String> problemas = new ArrayList<>();
            // Tallas quitadas (en colores que se mantienen)
            Map<Integer, List<UsoVariante>> porTalla = conHistorial.stream()
                    .filter(u -> !tallasPedidas.contains(u.idTalla()))
                    .collect(Collectors.groupingBy(UsoVariante::idTalla, LinkedHashMap::new, Collectors.toList()));
            Map<Integer, String> nombres = modeloPersistencePort.findNombresTallas(porTalla.keySet());
            porTalla.forEach((idTalla, usos) -> problemas.add(
                    toImpacto(idTalla, nombres.getOrDefault(idTalla, "?"), usos).getMotivo()));
            // Colores quitados
            Map<Integer, String> codigoColor = existente.getColores() == null ? Map.of()
                    : existente.getColores().stream().collect(Collectors.toMap(
                            ModeloColor::getIdColor, c -> c.getCodigo() == null ? "sin código" : c.getCodigo(), (a, b) -> a));
            conHistorial.stream()
                    .filter(u -> !coloresPedidos.contains(u.idColor()))
                    .collect(Collectors.groupingBy(UsoVariante::idColor, LinkedHashMap::new, Collectors.toList()))
                    .forEach((idColor, usos) -> problemas.add("El color " + codigoColor.getOrDefault(idColor, "?")
                            + " no se puede quitar: tiene " + describirUso(
                                    usos.stream().mapToLong(UsoVariante::stock).sum(),
                                    usos.stream().mapToLong(UsoVariante::recepciones).sum(),
                                    usos.stream().mapToLong(UsoVariante::ventas).sum()) + "."));
            throw new VarianteEnUsoException(String.join(" ", problemas));
        }
        modeloPersistencePort.limpiarInventarioSinStock(
                aBorrar.stream().map(UsoVariante::idVariante).collect(Collectors.toList()));
    }

    /**
     * Precio/costo por color son opcionales (null = hereda del modelo),
     * pero si vienen deben ser valores validos.
     */
    private void validatePreciosColores(Modelo modelo) {
        if (modelo.getColores() == null) return;
        for (ModeloColor color : modelo.getColores()) {
            if (color.getPrecio() != null && color.getPrecio() <= 0) {
                throw new ModeloColorFailedException("El precio del color " + color.getCodigo() + " debe ser mayor a 0");
            }
            if (color.getCostoActual() != null && color.getCostoActual() < 0) {
                throw new ModeloColorFailedException("El costo del color " + color.getCodigo() + " no puede ser negativo");
            }
        }
    }

    private void generateCombinations(Modelo modelo, List<Integer> idsTallas) {
        if (modelo.getColores() != null && idsTallas != null) {
            for (ModeloColor modeloColor : modelo.getColores()) {
                List<Variante> variantes = new ArrayList<>();
                for (Integer idTalla : idsTallas) {
                    Variante variante = Variante.builder()
                            .idTalla(idTalla)
                            .build();
                    variantes.add(variante);
                }
                modeloColor.setVariantes(variantes);
            }
        }
    }
}
