package com.sistemasTarija.romeroChampions.inventario.infrastructure.adapter.in.web;

import com.sistemasTarija.romeroChampions.inventario.application.dto.oferta.AplicarOfertaRequest;
import com.sistemasTarija.romeroChampions.inventario.application.dto.oferta.QuitarOfertaRequest;
import com.sistemasTarija.romeroChampions.inventario.application.port.in.GestionarOfertaUseCase;
import com.sistemasTarija.romeroChampions.inventario.domain.exception.OfertaFailedException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.function.Supplier;

/**
 * Ofertas por variante (hasta agotar stock). Solo administradores.
 *
 * GET  /api/ofertas          -> listado de variantes con oferta cargada
 * POST /api/ofertas/aplicar  -> { id_variantes: [..], tipo: "PORCENTAJE"|"PRECIO", valor: n }
 * POST /api/ofertas/quitar   -> { id_variantes: [..] }
 */
@RestController
@RequestMapping("/api/ofertas")
@RequiredArgsConstructor
public class OfertaController {

    private final GestionarOfertaUseCase ofertaUseCase;

    @GetMapping
    public ResponseEntity<?> listar(@RequestHeader(value = "X-Usuario-Id", required = false) Integer idUsuario) {
        return responder(() -> ofertaUseCase.listar(idUsuario));
    }

    @PostMapping("/aplicar")
    public ResponseEntity<?> aplicar(@RequestBody AplicarOfertaRequest request,
                                     @RequestHeader(value = "X-Usuario-Id", required = false) Integer idUsuario) {
        return responder(() -> ofertaUseCase.aplicar(request, idUsuario));
    }

    @PostMapping("/quitar")
    public ResponseEntity<?> quitar(@RequestBody QuitarOfertaRequest request,
                                    @RequestHeader(value = "X-Usuario-Id", required = false) Integer idUsuario) {
        return responder(() -> Map.of("quitadas",
                ofertaUseCase.quitar(request == null ? null : request.getIdVariantes(), idUsuario)));
    }

    private ResponseEntity<?> responder(Supplier<Object> accion) {
        try {
            return ResponseEntity.ok(accion.get());
        } catch (OfertaFailedException e) {
            HttpStatus status = e.isPermisoDenegado() ? HttpStatus.FORBIDDEN : HttpStatus.BAD_REQUEST;
            return ResponseEntity.status(status).body(Map.of("error", e.getMessage()));
        }
    }
}
