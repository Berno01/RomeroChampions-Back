package com.sistemasTarija.romeroChampions.venta.infrastructure.adapter.out.persistence.entity.modelo;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "modelo_color") @Getter @Setter
public class ModeloColorEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_modelo_color")
    private Integer id;

    @Column(name = "codigo")
    private String codigo;

    @Column(name = "foto_url")
    private String fotoUrl;

    // Precio/costo propios del color (null = hereda del modelo)
    @Column(name = "precio")
    private Double precio;

    @Column(name = "costo_actual")
    private Double costoActual;

    @ManyToOne @JoinColumn(name = "id_modelo")
    private ModeloEntity modelo;

    @ManyToOne @JoinColumn(name = "id_color")
    private ColorEntity color;
}
