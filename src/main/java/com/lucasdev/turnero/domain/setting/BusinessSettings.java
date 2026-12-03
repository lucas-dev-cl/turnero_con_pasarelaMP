package com.lucasdev.turnero.domain.setting;

import com.lucasdev.turnero.domain.comercio.Comercio;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Configuración de la empresa (una por comercio)
 */
@Entity
@Table(name = "business_settings")
@Getter
@Setter
@NoArgsConstructor
public class BusinessSettings {

	@Id
	private Long comercioId;

	@OneToOne
	@MapsId
	@JoinColumn(name = "comercio_id")
	private Comercio comercio;

	// Intervalo de tiempo que se ofrecen las citas (ej cada 15min: 10:00, 10:15, 10:30, etc)
	@Column(name = "slot_interval_min", nullable = false)
	private Integer slotIntervalMin;

	// Anticipación mínima para reservar una cita
	@Column(name = "min_notice_min", nullable = false)
	private Integer minNoticeMin;

	// Máximo de días en adelante que se puede reservar
	@Column(name = "max_days_ahead", nullable = false)
	private Integer maxDaysAhead;

	// Tiempo mínimo de anticipación en minutos para cancelar un turno.
	// Por ejemplo, si es 60 minutos, un cliente no puede cancelar un turno que comienza en menos de 1 hora.
	@Column(name = "cancel_notice_min", nullable = false)
	private Integer cancelNoticeMin;

	public BusinessSettings(Comercio comercio) {
		this.comercio = comercio;
	}
}
