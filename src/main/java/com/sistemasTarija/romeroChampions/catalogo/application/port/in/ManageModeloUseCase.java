package com.sistemasTarija.romeroChampions.catalogo.application.port.in;

import com.sistemasTarija.romeroChampions.catalogo.application.dto.ModeloDTO;
import com.sistemasTarija.romeroChampions.catalogo.application.dto.ModeloListadoDTO;
import com.sistemasTarija.romeroChampions.catalogo.application.dto.RegistrarModeloRequest;
import com.sistemasTarija.romeroChampions.catalogo.application.dto.TallaImpactoDTO;

import java.util.List;

public interface ManageModeloUseCase {
    ModeloDTO createModelo(RegistrarModeloRequest request);
    ModeloDTO updateModelo(Integer id, RegistrarModeloRequest request);
    ModeloDTO findModeloById(Integer id);
    List<ModeloDTO> findAllModelos();
    List<ModeloListadoDTO> findAllModelosListado();
    void deleteModelo(Integer id);
    /** Agrega tallas a TODOS los colores del modelo (solo crea variantes faltantes, nunca borra). */
    int agregarTallas(Integer idModelo, List<Integer> idsTallas);
    /** Qué pasaría al quitar cada talla del modelo (stock, ingresos, ventas). */
    List<TallaImpactoDTO> getImpactoTallas(Integer idModelo);
    /** Quita una talla de todos los colores. Rechaza (VarianteEnUsoException) si tiene historial. */
    int eliminarTalla(Integer idModelo, Integer idTalla);
}
