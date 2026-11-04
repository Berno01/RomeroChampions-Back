package com.sistemasTarija.romeroChampions.catalogo.infrastructure.adapter.out.persistence.entity;

import com.sistemasTarija.romeroChampions.catalogo.infrastructure.adapter.out.persistence.entity.options.ColorCatalogoEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "modelo_color")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ModeloColorCatalogoEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_modelo_color")
    private Integer id;

    @Column(name = "codigo")
    private String codigo;

    @Column(name = "foto_url")
    private String fotoUrl;

    // Precio/costo propios del color (nullable: si es null se usa el del modelo)
    @Column(name = "precio")
    private Double precio;

    @Column(name = "costo_actual")
    private Double costoActual;

    @ManyToOne
    @JoinColumn(name = "id_modelo")
    private ModeloCatalogoEntity modelo;

    @Column(name = "id_color")
    private Integer idColor;

    @ManyToOne
    @JoinColumn(name = "id_color", insertable = false, updatable = false)
    private ColorCatalogoEntity color;

    @OneToMany(mappedBy = "modeloColor", cascade = CascadeType.ALL, orphanRemoval = true)
    @org.hibernate.annotations.BatchSize(size = 50)
    @Builder.Default
    private List<VarianteCatalogoEntity> variantes = new ArrayList<>();

    @OneToMany(mappedBy = "modeloColor", cascade = CascadeType.ALL, orphanRemoval = true)
    @org.hibernate.annotations.BatchSize(size = 50)
    @Builder.Default
    private List<ModeloColorFotoCatalogoEntity> fotos = new ArrayList<>();
}
