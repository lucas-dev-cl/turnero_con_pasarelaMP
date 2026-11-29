package com.lucasdev.turnero.repo.barber;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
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

	@Query("""
			select t from TimeOff t
			where t.startsAt < :to and t.endsAt > :from
			  and (:barberId is null or t.barber is null or t.barber.id = :barberId)
			order by t.startsAt
			""")
	List<TimeOff> findInRange(@Param("from") OffsetDateTime from,
			@Param("to") OffsetDateTime to,
			@Param("barberId") Long barberId);
}
