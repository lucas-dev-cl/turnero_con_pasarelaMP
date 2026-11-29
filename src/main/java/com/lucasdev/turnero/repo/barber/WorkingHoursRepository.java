package com.lucasdev.turnero.repo.barber;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.lucasdev.turnero.domain.barber.WorkingHours;

public interface WorkingHoursRepository extends JpaRepository<WorkingHours, Long> {

	@Query("""
			select w from WorkingHours w
			where w.barber.id = :barberId
			order by w.weekday, w.startTime
			""")
	List<WorkingHours> findByBarberId(@Param("barberId") Long barberId);

	@Query("""
			select w from WorkingHours w
			join fetch w.barber
			where w.barber.id in :barberIds
			order by w.weekday, w.startTime
			""")
	List<WorkingHours> findByBarberIdIn(@Param("barberIds") List<Long> barberIds);

	@Modifying
	@Query("delete from WorkingHours w where w.barber.id = :barberId")
	void deleteByBarberId(@Param("barberId") Long barberId);
}
