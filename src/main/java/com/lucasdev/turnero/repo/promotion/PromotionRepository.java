package com.lucasdev.turnero.repo.promotion;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.lucasdev.turnero.domain.promotion.Promotion;

public interface PromotionRepository extends JpaRepository<Promotion, Long>, JpaSpecificationExecutor<Promotion> {

	/**
	 * Promociones candidatas para una fecha, con dias y servicios en una sola consulta.
	 */
	@Query("""
			select p from Promotion p
			left join fetch p.weekdays
			left join fetch p.services
			where p.active = true and p.startsOn <= :date and p.endsOn >= :date
			""")
	List<Promotion> findCandidates(@Param("date") LocalDate date);

	@Query("""
			select distinct p from Promotion p
			left join fetch p.weekdays
			left join fetch p.services
			where p.id in :ids
			""")
	List<Promotion> findDetailsByIds(@Param("ids") Collection<Long> ids);

	@Query("""
       select distinct p from Promotion p
       left join fetch p.weekdays
       left join fetch p.services
       where p.id = :id and p.comercio.id = :comercioId
       """)
	Optional<Promotion> findDetailByIdAndComercioId(@Param("id") Long id,
													@Param("comercioId") Long comercioId);
}
