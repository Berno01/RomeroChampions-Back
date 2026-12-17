package com.sistemasTarija.romeroChampions.inventario.application.service;

import com.sistemasTarija.romeroChampions.inventario.application.dto.oferta.AplicarOfertaRequest;
import com.sistemasTarija.romeroChampions.inventario.application.dto.oferta.OfertaActivaDTO;
import com.sistemasTarija.romeroChampions.inventario.application.dto.oferta.ResultadoOfertaDTO;
import com.sistemasTarija.romeroChampions.inventario.application.port.in.GestionarOfertaUseCase;
import com.sistemasTarija.romeroChampions.inventario.application.port.out.OfertaPersistencePort;
import com.sistemasTarija.romeroChampions.inventario.domain.exception.OfertaFailedException;
import com.sistemasTarija.romeroChampions.inventario.domain.model.PrecioVariante;
import com.sistemasTarija.romeroChampions.venta.application.port.in.FindUsuarioUseCase;
import com.sistemasTarija.romeroChampions.venta.domain.model.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Ofertas por variante (color + talla), "hasta agotar stock".
 * La oferta vale para el catalogo publico y para el POS. Se desactiva sola cuando el stock
 * global de la variante llega a 0 (ver InventarioVentaRepository.desactivarOfertaSiAgotada).
 * Si luego vuelve stock (devolucion, anulacion o nuevo drop) la oferta NO se reactiva.
 */
@Service
@RequiredArgsConstructor
public class OfertaService implements GestionarOfertaUseCase {

    private static final int MAX_VARIANTES_POR_OPERACION = 500;

    private final OfertaPersistencePort ofertaPort;
    private final FindUsuarioUseCase findUsuarioUseCase;

    @Override
    @Transactional
    public ResultadoOfertaDTO aplicar(AplicarOfertaRequest request, Integer idUsuario) {
        validarAdmin(idUsuario);
        if (request == null) throw new OfertaFailedException("Solicitud vacía.");

        Set<Integer> ids = limpiarIds(request.getIdVariantes());
        String tipo = request.getTipo() == null ? "" : request.getTipo().trim().toUpperCase();
        Double valor = request.getValor();

        if (!tipo.equals("PORCENTAJE") && !tipo.equals("PRECIO")) {
            throw new OfertaFailedException("Tipo de oferta inválido: use PORCENTAJE o PRECIO.");
        }
        if (valor == null || valor.isNaN() || valor <= 0) {
            throw new OfertaFailedException("El valor de la oferta debe ser mayor a 0.");
        }
        if (tipo.equals("PORCENTAJE") && valor >= 100) {
            throw new OfertaFailedException("El porcentaje de descuento debe ser menor a 100.");
        }

        Map<Integer, PrecioVariante> precios = ofertaPort.findPreciosByIds(ids).stream()
                .collect(Collectors.toMap(PrecioVariante::idVariante, Function.identity()));

        ResultadoOfertaDTO resultado = new ResultadoOfertaDTO(0, new ArrayList<>());
        for (Integer idVariante : ids) {
            PrecioVariante pv = precios.get(idVariante);
            String motivo = null;
            Double precioOferta = null;

            if (pv == null) {
                motivo = "La variante no existe.";
            } else if (pv.stockGlobal() == null || pv.stockGlobal() <= 0) {
                motivo = "Sin stock: la oferta es hasta agotar stock.";
            } else if (pv.precioBase() == null || pv.precioBase() <= 0) {
                motivo = "La variante no tiene precio base.";
            } else {
                precioOferta = tipo.equals("PORCENTAJE")
                        ? redondear(pv.precioBase() * (1 - valor / 100))
                        : redondear(valor);
                if (precioOferta <= 0) {
                    motivo = "El precio de oferta resultante no es válido.";
                } else if (precioOferta >= pv.precioBase()) {
                    motivo = "El precio de oferta debe ser menor al precio base (Bs " + pv.precioBase() + ").";
                }
            }

            if (motivo != null) {
                resultado.getOmitidas().add(new ResultadoOfertaDTO.Omitida(idVariante, motivo));
            } else {
                ofertaPort.asignarOferta(idVariante, precioOferta);
                resultado.setAplicadas(resultado.getAplicadas() + 1);
            }
        }
        return resultado;
    }

    @Override
    @Transactional
    public int quitar(List<Integer> idVariantes, Integer idUsuario) {
        validarAdmin(idUsuario);
        return ofertaPort.quitarOfertas(limpiarIds(idVariantes));
    }

    @Override
    @Transactional(readOnly = true)
    public List<OfertaActivaDTO> listar(Integer idUsuario) {
        validarAdmin(idUsuario);
        return ofertaPort.findOfertasCargadas();
    }

    private Set<Integer> limpiarIds(List<Integer> idVariantes) {
        if (idVariantes == null || idVariantes.isEmpty()) {
            throw new OfertaFailedException("Seleccione al menos una variante.");
        }
        Set<Integer> ids = idVariantes.stream()
                .filter(Objects::nonNull)
                .filter(id -> id > 0)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (ids.isEmpty()) {
            throw new OfertaFailedException("Seleccione al menos una variante válida.");
        }
        if (ids.size() > MAX_VARIANTES_POR_OPERACION) {
            throw new OfertaFailedException("Máximo " + MAX_VARIANTES_POR_OPERACION + " variantes por operación.");
        }
        return ids;
    }

    private void validarAdmin(Integer idUsuario) {
        if (idUsuario == null) {
            throw new OfertaFailedException("Usuario no identificado.", true);
        }
        Usuario usuario;
        try {
            usuario = findUsuarioUseCase.findById(idUsuario);
        } catch (RuntimeException e) {
            throw new OfertaFailedException("Usuario no encontrado.", true);
        }
        if (usuario == null || !usuario.isAdmin()) {
            throw new OfertaFailedException("Permiso denegado: solo los administradores gestionan ofertas.", true);
        }
    }

    private static double redondear(double valor) {
        return BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
