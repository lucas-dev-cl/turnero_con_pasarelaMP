package com.lucasdev.turnero.repo.pago;

import com.lucasdev.turnero.domain.pagoMp.EstadoPago;
import com.lucasdev.turnero.domain.pagoMp.Pago;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/** Acceso a la tabla {@code pago}. */
public interface PagoRepository extends JpaRepository<Pago, Long> {

    /** Busca el pago de un turno en un estado dado. */
    Optional<Pago> findByTurnoIdAndEstado(Long turnoId, EstadoPago estado);

    /** Busca cualquier pago asociado a un turno. */
    Optional<Pago> findByTurnoId(Long turnoId);

    /** Indica si el turno ya tiene un pago en ese estado. */
    boolean existsByTurnoIdAndEstado(Long turnoId, EstadoPago estado);

    /** Devuelve el turno de una order, o vacío si no es de este sistema. */
    @Query("select p.turnoId from Pago p where p.mpOrderId = :orderId")
    Optional<Long> buscarTurnoIdPorOrderId(@Param("orderId") String orderId);

    /**
     * Trae el pago bloqueando la fila hasta que termine la transacción,
     * para que dos avisos simultáneos no lo procesen a la vez.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pago p where p.mpOrderId = :orderId")
    Optional<Pago> bloquearPorOrderId(@Param("orderId") String orderId);
}
