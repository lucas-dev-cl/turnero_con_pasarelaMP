package com.lucasdev.turnero.domain.pagoMp;

import com.lucasdev.turnero.domain.comercio.Comercio;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Un intento de pago online de un turno. Mapea la tabla {@code pago}. */
@Entity
@Table(name = "pago")
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "turno_id", nullable = false)
    private Long turnoId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal monto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoPago estado;

    /** Clave que evita crear dos orders si se reintenta el mismo pago. */
    @Column(name = "idempotency_key", nullable = false, unique = true)
    private UUID idempotencyKey;

    @Column(name = "mp_order_id", unique = true, length = 64)
    private String mpOrderId;

    @Column(name = "checkout_url", length = 500)
    private String checkoutUrl;

    @Column(name = "creado_en", nullable = false)
    private Instant creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "comercio_id", nullable = false)
    private Comercio comercio;

    /** Constructor exigido por JPA. */
    protected Pago() {
    }

    /**
     * Crea un pago pendiente.
     *
     * @param turnoId  turno que se está cobrando
     * @param monto    importe en pesos
     * @param comercio comercio dueño del turno (columna obligatoria)
     * @return el pago nuevo, todavía sin order
     */
    public static Pago pendiente(Long turnoId, BigDecimal monto, Comercio comercio) {
        Pago pago = new Pago();
        pago.turnoId = turnoId;
        pago.monto = monto;
        pago.comercio = comercio;
        pago.estado = EstadoPago.PENDIENTE;
        pago.idempotencyKey = UUID.randomUUID();
        pago.creadoEn = Instant.now();
        pago.actualizadoEn = pago.creadoEn;
        return pago;
    }

    /**
     * Guarda los datos de la order creada en la pasarela.
     *
     * @param orderId     id de la order
     * @param checkoutUrl URL a la que se redirige al cliente
     */
    public void asignarOrder(String orderId, String checkoutUrl) {
        this.mpOrderId = orderId;
        this.checkoutUrl = checkoutUrl;
        this.actualizadoEn = Instant.now();
    }

    /**
     * Cambia el estado si la transición es válida.
     *
     * @param nuevo estado informado por la pasarela
     * @return true si el estado cambió
     */
    public boolean cambiarEstado(EstadoPago nuevo) {
        if (!estado.puedePasarA(nuevo)) {
            return false;
        }
        estado = nuevo;
        actualizadoEn = Instant.now();
        return true;
    }

    public Long getTurnoId() { return turnoId; }
    public BigDecimal getMonto() { return monto; }
    public UUID getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(UUID idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    public String getCheckoutUrl() { return checkoutUrl; }
    public EstadoPago getEstado() {return estado; }
}
