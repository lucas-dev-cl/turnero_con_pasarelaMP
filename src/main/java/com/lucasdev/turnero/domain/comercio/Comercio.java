package com.lucasdev.turnero.domain.comercio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Comercio/empresa dueña de una peluquería.
 * Un usuario admin puede ser dueño de un solo comercio.
 */
@Entity
@Table(name = "comercio")
@Getter
@Setter
@NoArgsConstructor
public class Comercio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    /**
     * Identificador legible de la URL publica ({@code /api/v1/{slug}/...}).
     * Minusculas, sin acentos y con guiones; unico entre comercios.
     */
    @Column(nullable = false, unique = true, length = 60)
    private String slug;

    @Column(name = "dueno_email", nullable = false, unique = true, length = 255)
    private String duenoEmail;

    @Column(nullable = false)
    private Boolean activo = true;

    public Comercio(String nombre, String duenoEmail) {
        this.nombre = nombre;
        this.duenoEmail = duenoEmail;
        this.activo = true;
    }
}
