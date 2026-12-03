package com.lucasdev.turnero.repo.appointment;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import com.lucasdev.turnero.domain.appointment.Appointment;

public interface AppointmentRepository extends JpaRepository<Appointment, Long>, JpaSpecificationExecutor<Appointment> {

	Optional<Appointment> findByManageToken(UUID manageToken);

	@Query("select a from Appointment a left join fetch a.promotion where a.manageToken = :token")
	Optional<Appointment> findWithPromotionByManageToken(@Param("token") UUID token);

	@Query("select a from Appointment a left join fetch a.promotion where a.id = :id")
	Optional<Appointment> findWithPromotionById(@Param("id") Long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from Appointment a where a.id = :id")
	Optional<Appointment> findForUpdate(@Param("id") Long id);

	@EntityGraph(attributePaths = "promotion")
	Page<Appointment> findAll(Specification<Appointment> specification, Pageable pageable);

	@EntityGraph(attributePaths = "promotion")
	Page<Appointment> findByCustomerId(Long customerId, Pageable pageable);

	@Query("""
			select a from Appointment a
			where a.barber.id in :barberIds
			  and a.status <> com.lucasdev.turnero.domain.appointment.AppointmentStatus.CANCELLED
			  and a.startsAt < :end and a.endsAt > :start
			  and (:excludeId is null or a.id <> :excludeId)
			""")
	List<Appointment> findOverlapping(@Param("barberIds") List<Long> barberIds,
			@Param("start") OffsetDateTime start,
			@Param("end") OffsetDateTime end,
			@Param("excludeId") Long excludeId);

	@Query("""
			select a from Appointment a
			where a.customer.id = :customerId
			  and a.status = com.lucasdev.turnero.domain.appointment.AppointmentStatus.COMPLETED
			  and a.startsAt < :end and a.endsAt > :start
			  and (:excludeId is null or a.id <> :excludeId)
			""")
	List<Appointment> findCustomerOverlapping(@Param("customerId") Long customerId,
			@Param("start") OffsetDateTime start,
			@Param("end") OffsetDateTime end,
			@Param("excludeId") Long excludeId);

	@Query("""
			select a from Appointment a
			left join fetch a.promotion
			where a.startsAt >= :start and a.startsAt < :end
			  and (:barberId is null or a.barber.id = :barberId)
			order by a.startsAt
			""")
	List<Appointment> findInRange(@Param("start") OffsetDateTime start,
			@Param("end") OffsetDateTime end,
			@Param("barberId") Long barberId);

	@Query("""
			select new com.lucasdev.turnero.dto.barber.BarberEarningsResponse(
				b.id,
				b.name,
				coalesce(sum(a.price), 0.00),
				coalesce(sum(a.discountAmount), 0.00),
				coalesce(sum(a.price - a.discountAmount), 0.00),
				coalesce(sum((a.price - a.discountAmount) * coalesce(a.commissionPct, 0) / 100), 0.00),
				coalesce(sum((a.price - a.discountAmount) * (100 - coalesce(a.commissionPct, 0)) / 100), 0.00)
			)
			from Barber b
			left join Appointment a on b.id = a.barber.id
				and a.status = 'CONFIRMED'
				and a.startsAt >= :from
				and a.startsAt < :to
			where b.active = true
			group by b.id, b.name
			order by b.name
			""")
	List<com.lucasdev.turnero.dto.barber.BarberEarningsResponse> findEarnings(
			@Param("from") OffsetDateTime from,
			@Param("to") OffsetDateTime to);

	@Query("select a.comercio.id from Appointment a where a.id = :id")
	Optional<Long> findComercioIdById(@Param("id") Long id);

	Optional<Appointment> findWithPromotionByIdAndComercioId(Long id, Long comercioId);


}
