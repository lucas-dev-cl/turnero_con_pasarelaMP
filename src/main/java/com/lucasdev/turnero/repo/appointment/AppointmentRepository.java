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
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import com.lucasdev.turnero.domain.appointment.Appointment;
import com.lucasdev.turnero.dto.payout.PendingPayoutResponse;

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

	/**
	 * Turnos futuros de un cliente para un email de contacto puntual ("Ver mis
	 * turnos").
	 *
	 * <p>El filtro por {@code contactEmail} es la regla de privacidad: un mismo
	 * telefono puede tener turnos pedidos con emails distintos y cada email solo
	 * ve los suyos. Trae servicio y barbero en la misma consulta porque el mail los
	 * muestra; sin esto seria un N+1.</p>
	 *
	 * <p>Ojo con los nombres del dominio: {@code COMPLETED} es el turno reservado y
	 * todavia no atendido (asi nacio el esquema) y {@code CONFIRMED} el ya atendido
	 * y cobrado. Los turnos que se listan son los primeros: los que estan por
	 * venir. Cancelados, ausentes y vencidos quedan afuera.</p>
	 */
	@Query("""
			select a from Appointment a
			join fetch a.service
			join fetch a.barber
			where a.comercio.id = :comercioId
			  and a.customer.id = :customerId
			  and a.contactEmail = :contactEmail
			  and a.status = COMPLETED
			  and a.startsAt > :now
			order by a.startsAt
			""")
	List<Appointment> findUpcomingByContactEmail(@Param("comercioId") Long comercioId,
			@Param("customerId") Long customerId,
			@Param("contactEmail") String contactEmail,
			@Param("now") OffsetDateTime now);

	@Query("select a.comercio.id from Appointment a where a.id = :id")
	Optional<Long> findComercioIdById(@Param("id") Long id);

	Optional<Appointment> findWithPromotionByIdAndComercioId(Long id, Long comercioId);

	// ------------------------------------------------------------ liquidaciones

	/**
	 * Lo adeudado por barbero: turnos atendidos (CONFIRMED) que todavia no
	 * entraron en ninguna liquidacion, agrupados en una sola consulta.
	 */
	@Query("""
			select new com.lucasdev.turnero.dto.payout.PendingPayoutResponse(
				b.id,
				b.name,
				count(a.id),
				coalesce(sum((a.price - a.discountAmount) * coalesce(a.commissionPct, 0) / 100), 0.00)
			)
			from Appointment a
			join a.barber b
			where a.comercio.id = :comercioId
			  and a.status = com.lucasdev.turnero.domain.appointment.AppointmentStatus.CONFIRMED
			  and a.payoutId is null
			group by b.id, b.name
			order by b.name
			""")
	List<PendingPayoutResponse> findPendingPayouts(@Param("comercioId") Long comercioId);

	@Query("""
			select a from Appointment a
			join fetch a.service
			join fetch a.customer
			where a.comercio.id = :comercioId
			  and a.barber.id = :barberId
			  and a.status = com.lucasdev.turnero.domain.appointment.AppointmentStatus.CONFIRMED
			  and a.payoutId is null
			  and a.endsAt < :to
			order by a.startsAt
			""")
	List<Appointment> findPendingForPayout(@Param("comercioId") Long comercioId,
			@Param("barberId") Long barberId,
			@Param("to") OffsetDateTime to);

	/**
	 * Igual que {@link #findPendingForPayout}, pero bloqueando las filas: dos
	 * liquidaciones simultaneas del mismo barbero no pueden tomar el mismo turno.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select a from Appointment a
			where a.comercio.id = :comercioId
			  and a.barber.id = :barberId
			  and a.status = com.lucasdev.turnero.domain.appointment.AppointmentStatus.CONFIRMED
			  and a.payoutId is null
			  and a.endsAt < :to
			order by a.id
			""")
	List<Appointment> findPendingForPayoutForUpdate(@Param("comercioId") Long comercioId,
			@Param("barberId") Long barberId,
			@Param("to") OffsetDateTime to);

	@Query("""
			select a from Appointment a
			join fetch a.service
			join fetch a.customer
			where a.payoutId = :payoutId
			order by a.startsAt
			""")
	List<Appointment> findAllByPayoutId(@Param("payoutId") Long payoutId);

	/** Suelta los turnos de una liquidacion anulada. */
	@Modifying
	@Query("update Appointment a set a.payoutId = null where a.payoutId = :payoutId")
	int clearPayout(@Param("payoutId") Long payoutId);
}
