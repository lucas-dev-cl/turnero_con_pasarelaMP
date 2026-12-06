package com.lucasdev.turnero.repo.comercio;

import com.lucasdev.turnero.domain.comercio.Comercio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * Repositorio de comercios.
 */
public interface ComercioRepository extends JpaRepository<Comercio, Long> {

    @Query("SELECT c FROM Comercio c WHERE LOWER(REPLACE(c.nombre, ' ', '')) = LOWER(REPLACE(:slug, ' ', ''))")
    Optional<Comercio> findByNombreNormalized(@Param("slug") String slug);

    /**
     * Comercio activo dueño de un slug publico. El slug llega ya normalizado
     * (minusculas, sin acentos, con guiones); ver
     * {@code ComercioPublicoResolver.normalizar}.
     */
    Optional<Comercio> findBySlugAndActivoTrue(String slug);

    /**
     * Verifica si existe un comercio con ese ID y ese dueño.
     */
    boolean existsByIdAndDuenoEmail(Long id, String duenoEmail);
}
