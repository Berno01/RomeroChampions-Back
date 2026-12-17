package com.sistemasTarija.romeroChampions.inventario.infrastructure.adapter.out.persistence.entity.modelo;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "variante")
@Getter
@Setter
public class VarianteInventarioEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_variante")
    private Integer id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_modelo_color")
    private ModeloColorInventarioEntity modeloColor;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_talla")
    private TallaInventarioEntity talla;

    // Oferta de la variante (hasta agotar stock). Esta entidad es la UNICA que escribe
    // estas columnas; en las demas entidades de "variante" son de solo lectura.
    // Las consume tambien el catalogo publico (FE-Catalogo/be).
    @Column(name = "precio_oferta")
    private Double precioOferta;

    @Column(name = "oferta_hasta")
    private LocalDateTime ofertaHasta;
}
