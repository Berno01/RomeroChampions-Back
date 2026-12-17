package com.sistemasTarija.romeroChampions.venta.infrastructure.adapter.out.persistence.entity.modelo;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "variante") @Getter @Setter
public class VarianteEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_variante")
    private Integer id;

    @ManyToOne @JoinColumn(name = "id_modelo_color")
    private ModeloColorEntity modeloColor;

    @ManyToOne @JoinColumn(name = "id_talla")
    private TallaEntity talla;

    // Solo lectura: la oferta se gestiona desde el modulo de inventario.
    @Column(name = "precio_oferta", insertable = false, updatable = false)
    private Double precioOferta;
}
