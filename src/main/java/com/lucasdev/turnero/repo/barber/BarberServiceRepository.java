package com.lucasdev.turnero.repo.barber;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.lucasdev.turnero.domain.barber.Barber;
import com.lucasdev.turnero.domain.barber.BarberService;
import com.lucasdev.turnero.domain.barber.BarberServiceId;

public interface BarberServiceRepository extends JpaRepository<BarberService, BarberServiceId> {

	@Query("""
			select bs.barber from BarberService bs
			where bs.service.id = :serviceId and bs.active = true and bs.barber.active = true
			order by bs.barber.name
			""")
	List<Barber> findActiveBarbersForService(@Param("serviceId") Long serviceId);

	@Query("""
			select case when count(bs) > 0 then true else false end from BarberService bs
			where bs.barber.id = :barberId and bs.service.id = :serviceId and bs.active = true
			""")
	boolean existsActiveAssignment(@Param("barberId") Long barberId, @Param("serviceId") Long serviceId);

	@Query("""
			select bs from BarberService bs
			join fetch bs.service
			where bs.barber.id = :barberId
			order by bs.service.name
			""")
	List<BarberService> findByBarberId(@Param("barberId") Long barberId);

	@Query("""
       select bs from BarberService bs
       where bs.barber.id in :barberIds and bs.active = true and bs.service.active = true
       """)
	List<BarberService> findActiveByBarberIds(@Param("barberIds") List<Long> barberIds);

	// BarberServiceRepository: asignaciones y sus servicios en una sola consulta
	@Query("""
       select bs from BarberService bs
       join fetch bs.service s
       where bs.barber.id in :barberIds
       order by s.name
       """)
	List<BarberService> findByBarberIdsWithService(@Param("barberIds") List<Long> barberIds);
}
