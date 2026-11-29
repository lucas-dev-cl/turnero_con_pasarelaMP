package com.lucasdev.turnero.repo.barber;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.lucasdev.turnero.domain.barber.Barber;
import org.springframework.data.jpa.repository.Query;

public interface BarberRepository extends JpaRepository<Barber, Long> {

	List<Barber> findByActiveTrueOrderByNameAsc();

	List<Barber> findAllByOrderByNameAsc();

	@Query("""
       select b from Barber b
       left join fetch b.assignments a
       left join fetch a.service s
       order by b.name, s.name
       """)
	List<Barber> findAllWithServices();
}
