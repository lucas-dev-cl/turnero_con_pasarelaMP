package com.lucasdev.turnero.repo.barber;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.lucasdev.turnero.domain.barber.TimeOff;

public interface TimeOffRepository extends JpaRepository<TimeOff, Long> {

	@Query("""
			select t from TimeOff t
			where (t.barber is null or t.barber.id in :barberIds)
			  and t.startsAt < :end and t.endsAt > :start
			order by t.startsAt
			""")
	List<TimeOff> findOverlapping(@Param("barberIds") List<Long> barberIds,
			@Param("start") OffsetDateTime start,
			@Param("end") OffsetDateTime end);

	@Modifying
	@Query("delete from TimeOff t where t.id = :id and t.comercio.id = :comercioId")
	int deleteByIdAndComercioId(@Param("id") Long id, @Param("comercioId") Long comercioId);

	@Query("""
       select t from TimeOff t
       where t.comercio.id = :comercioId
         and t.startsAt < :end
         and t.endsAt > :start
         and (:barberId is null or t.barber.id = :barberId)
       order by t.startsAt
       """)
	List<TimeOff> findInRange(@Param("start") OffsetDateTime start,
							  @Param("end") OffsetDateTime end,
							  @Param("barberId") Long barberId,
							  @Param("comercioId") Long comercioId);

	Optional<TimeOff> findByIdAndComercioId(Long id, Long comercioId);
}
