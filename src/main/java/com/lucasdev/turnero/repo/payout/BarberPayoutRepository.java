package com.lucasdev.turnero.repo.payout;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.lucasdev.turnero.domain.payout.BarberPayout;

public interface BarberPayoutRepository
		extends JpaRepository<BarberPayout, Long>, JpaSpecificationExecutor<BarberPayout> {

	/** El barbero se trae junto con la liquidacion: el listado muestra su nombre. */
	@EntityGraph(attributePaths = "barber")
	Page<BarberPayout> findAll(Specification<BarberPayout> specification, Pageable pageable);

	@EntityGraph(attributePaths = "barber")
	Optional<BarberPayout> findByIdAndComercioId(Long id, Long comercioId);
}
