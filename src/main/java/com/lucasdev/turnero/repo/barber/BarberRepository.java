package com.lucasdev.turnero.repo.barber;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.lucasdev.turnero.domain.barber.Barber;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BarberRepository extends JpaRepository<Barber, Long> {

	List<Barber> findByComercioIdAndActiveTrueOrderByNameAsc(Long comercioId);

	Optional<Barber> findByIdAndComercioId(Long id, Long comercioId);

	@Query("""
      select b from Barber b
      left join fetch b.assignments a
      left join fetch a.service s
      where b.comercio.id = :comercioId
      order by b.name, s.name
      """)
	List<Barber> findAllWithServicesByComercioId(@Param("comercioId") Long comercioId);
}
