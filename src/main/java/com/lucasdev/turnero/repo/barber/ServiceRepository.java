package com.lucasdev.turnero.repo.barber;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.lucasdev.turnero.domain.barber.ServiceOffering;
import org.springframework.data.repository.query.Param;

public interface ServiceRepository extends JpaRepository<ServiceOffering, Long> {

	Optional<ServiceOffering> findByIdAndComercioId(Long serviceId, Long comercioId);

	List<ServiceOffering> findByActiveTrueOrderByNameAsc();

	List<ServiceOffering> findAllByComercioIdOrderByNameAsc(Long comercioId);

	@Query("""
       SELECT DISTINCT s FROM ServiceOffering s
       LEFT JOIN FETCH s.promotions p
       WHERE s.active = true AND s.comercio.id = :comercioId
       ORDER BY s.name ASC
       """)
	List<ServiceOffering> findActiveWithPromotions(@Param("comercioId") Long comercioId);

	@Query("""
       select s from ServiceOffering s
       where s.id = :id and s.active = true and s.comercio.id = :comercioId
       """)
	Optional<ServiceOffering> findActive(@Param("id") Long id, @Param("comercioId") Long comercioId);

	List<ServiceOffering> findAllByIdInAndComercioId(Collection<Long> ids, Long comercioId);

	static BigDecimal priceOrZero(ServiceOffering service) {
		return service.getPrice() == null ? BigDecimal.ZERO : service.getPrice();
	}
}
