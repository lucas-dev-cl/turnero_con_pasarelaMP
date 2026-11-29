package com.lucasdev.turnero.repo.barber;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.lucasdev.turnero.domain.barber.ServiceOffering;

public interface ServiceRepository extends JpaRepository<ServiceOffering, Long> {

	List<ServiceOffering> findByActiveTrueOrderByNameAsc();

	List<ServiceOffering> findAllByOrderByNameAsc();

	@Query("SELECT DISTINCT s FROM ServiceOffering s LEFT JOIN FETCH s.promotions p WHERE s.active = true ORDER BY s.name ASC")
	List<ServiceOffering> findActiveWithPromotions();

	default Optional<ServiceOffering> findActive(Long id) {
		return findById(id).filter(ServiceOffering::isActive);
	}

	static BigDecimal priceOrZero(ServiceOffering service) {
		return service.getPrice() == null ? BigDecimal.ZERO : service.getPrice();
	}
}
