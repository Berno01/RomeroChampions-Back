package com.sistemasTarija.romeroChampions.venta.application.service;

import com.sistemasTarija.romeroChampions.venta.application.dto.catalogo.ColorDTO;
import com.sistemasTarija.romeroChampions.venta.application.dto.catalogo.DetallePrendaDTO;
import com.sistemasTarija.romeroChampions.venta.application.dto.catalogo.ResumenPrendaDTO;
import com.sistemasTarija.romeroChampions.venta.application.dto.catalogo.TallaDTO;
import com.sistemasTarija.romeroChampions.venta.application.port.in.FindCatalogoUseCase;
import com.sistemasTarija.romeroChampions.venta.application.port.out.InventarioCatalogoVentaPersistancePort;
import com.sistemasTarija.romeroChampions.venta.application.port.out.InventarioPersistancePort;
import com.sistemasTarija.romeroChampions.venta.domain.exception.InventarioFailedExeption;
import com.sistemasTarija.romeroChampions.venta.domain.model.Inventario;
import com.sistemasTarija.romeroChampions.venta.infrastructure.adapter.out.persistence.dto.InventarioRawDTO;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InventarioService implements FindCatalogoUseCase {
    private final InventarioCatalogoVentaPersistancePort catalogoPort;
    private final InventarioPersistancePort inventarioPort;


    @Override
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public List<ResumenPrendaDTO> getListadoGeneral(Integer idSucursal) {
        return catalogoPort.obtenerListadoResumen(idSucursal);
    }

    @Override
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public DetallePrendaDTO getDetalleModelo(Integer idModelo, Integer idSucursal) {
        List<InventarioRawDTO> rawList = catalogoPort.obtenerDetalleModeloRaw(idSucursal, idModelo);

        if (rawList.isEmpty()) {
            throw new InventarioFailedExeption("El modelo solicitado no existe o no tiene stock disponible en esta sucursal.");
        }

        // Extraer cabecera (primer registro)
        InventarioRawDTO cabecera = rawList.get(0);

        DetallePrendaDTO detalleDTO = new DetallePrendaDTO();
        detalleDTO.setIdModelo(cabecera.getIdModelo());
        detalleDTO.setNombreModelo(cabecera.getNombreModelo());
        detalleDTO.setPrecio(cabecera.getPrecio());
        detalleDTO.setNombreMarca(cabecera.getNombreMarca());
        detalleDTO.setNombreCategoria(cabecera.getNombreCategoria());
        detalleDTO.setNombreCorte(cabecera.getNombreEstilo());

        // Agrupar variantes por color
        Map<String, List<InventarioRawDTO>> variantesPorColor = rawList.stream()
                .collect(Collectors.groupingBy(InventarioRawDTO::getNombreColor));

        List<ColorDTO> listaColores = new ArrayList<>();

        variantesPorColor.forEach((nombreColor, listaVariantesDelColor) -> {
            InventarioRawDTO infoVisualColor = listaVariantesDelColor.get(0);

            ColorDTO colorDTO = new ColorDTO();
            colorDTO.setNombreColor(nombreColor);
            colorDTO.setCodigoHex(infoVisualColor.getCodigoHex());
            colorDTO.setCodigoModeloColor(infoVisualColor.getCodigoModeloColor());
            colorDTO.setFotoUrl(infoVisualColor.getFotoUrl());
            colorDTO.setPrecio(infoVisualColor.getPrecioColor());

            List<TallaDTO> listaTallas = listaVariantesDelColor.stream()
                    .map(item -> new TallaDTO(
                            item.getIdVariante(),
                            item.getNombreTalla(),
                            item.getStock(),
                            ofertaVigente(item.getPrecioOferta(), item.getPrecioColor())
                    ))
                    .collect(Collectors.toList());

            colorDTO.setTallas(listaTallas);
            listaColores.add(colorDTO);
        });

        detalleDTO.setColores(listaColores);

        // Calcular stock total
        Integer stockTotal = rawList.stream()
                .map(InventarioRawDTO::getStock)
                .reduce(0, Integer::sum);
        detalleDTO.setStockTotalSucursal(stockTotal);

        return detalleDTO;
    }

    /**
     * Registra un ingreso de mercadería al inventario.
     * Si existe el registro (Variante + Sucursal), suma la cantidad.
     * Si no existe, crea un nuevo registro.
     */
    @Transactional
    public void registrarIngreso(Integer idVariante, Integer idSucursal, Integer cantidad) {
        if (cantidad <= 0) {
            throw new InventarioFailedExeption("La cantidad a ingresar debe ser mayor a 0");
        }

        Optional<Inventario> optionalInventario = inventarioPort.findByIdVarianteAndIdSucursal(idVariante, idSucursal);

        if (optionalInventario.isPresent()) {
            // Ya existe: actualizar stock
            Inventario inventario = optionalInventario.get();
            inventario.increaseStock(cantidad);
            inventarioPort.save(inventario);
        } else {
            // No existe: crear nuevo registro
            Inventario nuevoInventario = new Inventario(null, idVariante, cantidad, idSucursal);
            inventarioPort.save(nuevoInventario);
        }
    }

    /**
     * Revierte un ingreso de mercadería (para anulaciones).
     * Resta la cantidad del stock. Valida que no quede negativo.
     */
    @Transactional
    public void revertirIngreso(Integer idVariante, Integer idSucursal, Integer cantidad) {
        if (cantidad <= 0) {
            throw new InventarioFailedExeption("La cantidad a revertir debe ser mayor a 0");
        }

        Inventario inventario = inventarioPort.findByIdVarianteAndIdSucursal(idVariante, idSucursal)
                .orElseThrow(() -> new InventarioFailedExeption(
                        "No se puede revertir: No existe inventario para Variante " + idVariante + 
                        " en Sucursal " + idSucursal));

        // decreaseStock ya valida que no quede negativo
        inventario.decreaseStock(cantidad);
        inventarioPort.save(inventario);
        // Corregir/anular un drop tambien puede dejar la variante sin stock global.
        inventarioPort.desactivarOfertaSiAgotada(idVariante);
    }

    /**
     * Precio de oferta que el POS debe cobrar, o null si no aplica.
     * Misma regla que el catalogo publico: positiva y menor al precio del color.
     */
    private static Double ofertaVigente(Double precioOferta, Double precioColor) {
        if (precioOferta == null || precioColor == null) return null;
        return precioOferta > 0 && precioOferta < precioColor ? precioOferta : null;
    }
}
