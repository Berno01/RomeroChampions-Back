package com.sistemasTarija.romeroChampions.catalogo.infrastructure.adapter.in.web;

import com.sistemasTarija.romeroChampions.catalogo.application.dto.AgregarTallasRequest;
import com.sistemasTarija.romeroChampions.catalogo.application.dto.ModeloDTO;
import com.sistemasTarija.romeroChampions.catalogo.application.dto.ModeloListadoDTO;
import com.sistemasTarija.romeroChampions.catalogo.application.dto.RegistrarModeloRequest;
import com.sistemasTarija.romeroChampions.catalogo.application.dto.TallaImpactoDTO;
import com.sistemasTarija.romeroChampions.catalogo.application.port.in.ManageModeloUseCase;
import com.sistemasTarija.romeroChampions.catalogo.domain.exception.VarianteEnUsoException;
import com.sistemasTarija.romeroChampions.catalogo.domain.exception.options.TallaFailedException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/catalogo/modelo")
@RequiredArgsConstructor
public class ModeloController {

    private final ManageModeloUseCase manageModeloUseCase;

    @PostMapping
    public ResponseEntity<ModeloDTO> createModelo(@RequestBody RegistrarModeloRequest request) {
        ModeloDTO createdModelo = manageModeloUseCase.createModelo(request);
        return new ResponseEntity<>(createdModelo, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ModeloDTO> updateModelo(@PathVariable Integer id, @RequestBody RegistrarModeloRequest request) {
        ModeloDTO updatedModelo = manageModeloUseCase.updateModelo(id, request);
        return ResponseEntity.ok(updatedModelo);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ModeloDTO> getModeloById(@PathVariable Integer id) {
        ModeloDTO modelo = manageModeloUseCase.findModeloById(id);
        return ResponseEntity.ok(modelo);
    }

    @GetMapping
    public ResponseEntity<List<ModeloListadoDTO>> getAllModelos() {
        List<ModeloListadoDTO> modelos = manageModeloUseCase.findAllModelosListado();
        return ResponseEntity.ok(modelos);
    }

    @PostMapping("/{id}/tallas")
    public ResponseEntity<Map<String, Integer>> agregarTallas(@PathVariable Integer id,
                                                              @RequestBody AgregarTallasRequest request) {
        int creadas = manageModeloUseCase.agregarTallas(id, request.getIdsTallas());
        return ResponseEntity.ok(Map.of("variantesCreadas", creadas));
    }

    @GetMapping("/{id}/tallas/impacto")
    public ResponseEntity<List<TallaImpactoDTO>> getImpactoTallas(@PathVariable Integer id) {
        return ResponseEntity.ok(manageModeloUseCase.getImpactoTallas(id));
    }

    @DeleteMapping("/{id}/tallas/{idTalla}")
    public ResponseEntity<Map<String, Integer>> eliminarTalla(@PathVariable Integer id, @PathVariable Integer idTalla) {
        int borradas = manageModeloUseCase.eliminarTalla(id, idTalla);
        return ResponseEntity.ok(Map.of("variantesEliminadas", borradas));
    }

    /** Talla/color con historial: 409 con mensaje legible (el front lo muestra tal cual). */
    @ExceptionHandler(VarianteEnUsoException.class)
    public ResponseEntity<Map<String, String>> handleVarianteEnUso(VarianteEnUsoException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("mensaje", ex.getMessage()));
    }

    /** Validaciones de tallas (lista vacía, talla inexistente): 400 con mensaje. */
    @ExceptionHandler(TallaFailedException.class)
    public ResponseEntity<Map<String, String>> handleTallaInvalida(TallaFailedException ex) {
        return ResponseEntity.badRequest().body(Map.of("mensaje", ex.getMessage()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteModelo(@PathVariable Integer id) {
        manageModeloUseCase.deleteModelo(id);
        return ResponseEntity.noContent().build();
    }
}
