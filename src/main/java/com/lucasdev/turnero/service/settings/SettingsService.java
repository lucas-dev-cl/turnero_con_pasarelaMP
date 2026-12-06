package com.lucasdev.turnero.service.settings;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lucasdev.turnero.domain.comercio.Comercio;
import com.lucasdev.turnero.domain.setting.BusinessSettings;
import com.lucasdev.turnero.dto.settings.BookingRulesResponse;
import com.lucasdev.turnero.dto.settings.SettingsRequest;
import com.lucasdev.turnero.dto.settings.SettingsResponse;
import com.lucasdev.turnero.error.ApiException;
import com.lucasdev.turnero.repo.comercio.ComercioRepository;
import com.lucasdev.turnero.repo.setting.BusinessSettingsRepository;
import com.lucasdev.turnero.service.comercio.ComercioPublicoResolver;

/**
 * Configuración del negocio. La tabla `business_settings` tiene una fila por
 * comercio (su PK es `comercio_id`), así que toda lectura y escritura se hace
 * siempre contra el comercio indicado y nunca contra una fila fija.
 */
@Service
public class SettingsService {

		private final BusinessSettingsRepository repository;
	private final ComercioRepository comercios;
	private final ComercioPublicoResolver comerciosPublicos;
	private final String timeZone;

	public SettingsService(BusinessSettingsRepository repository, ComercioRepository comercios,
			ComercioPublicoResolver comerciosPublicos,
			@Value("${turnero.time-zone:America/Argentina/Buenos_Aires}") String timeZone) {
		this.repository = repository;
		this.comercios = comercios;
		this.comerciosPublicos = comerciosPublicos;
		this.timeZone = timeZone;
	}

	/**
	 * Configuración del comercio indicado.
	 *
	 * @param comercioId comercio dueño de la configuración
	 */
	@Transactional(readOnly = true)
	public BusinessSettings current(Long comercioId) {
		return repository.findById(comercioId)
				.orElseThrow(() -> ApiException.notFound("SETTINGS_NOT_FOUND",
						"El comercio no tiene configuracion cargada"));
	}

	/**
	 * Reglas de reserva que consume la pagina publica del comercio.
	 *
	 * @param slug comercio de la URL publica (lo resuelve {@link ComercioPublicoResolver})
	 */
	@Transactional(readOnly = true)
	public BookingRulesResponse bookingRules(String slug) {
		Comercio comercio = comerciosPublicos.porSlug(slug);
		BusinessSettings settings = current(comercio.getId());
		return new BookingRulesResponse(settings.getSlotIntervalMin(), settings.getMinNoticeMin(),
				settings.getMaxDaysAhead(), settings.getCancelNoticeMin(), timeZone);
	}

	@Transactional(readOnly = true)
	public SettingsResponse settings(Long comercioId) {
		return toResponse(current(comercioId));
	}

	/**
	 * Persiste la configuración en la fila del comercio indicado. Si el comercio
	 * todavía no tiene configuración, se crea asociada a ese comercio.
	 *
	 * @param request    valores nuevos
	 * @param comercioId comercio dueño de la configuración
	 */
	@Transactional
	public SettingsResponse update(SettingsRequest request, Long comercioId) {
		BusinessSettings settings = repository.findById(comercioId)
				.orElseGet(() -> nuevaConfiguracion(comercioId));
		settings.setSlotIntervalMin(request.slotIntervalMin());
		settings.setMinNoticeMin(request.minNoticeMin());
		settings.setMaxDaysAhead(request.maxDaysAhead());
		settings.setCancelNoticeMin(request.cancelNoticeMin());
		BusinessSettings saved = repository.save(settings);
		return toResponse(saved);
	}

	/** Crea la configuración vacía de un comercio (el ID sale del comercio por @MapsId). */
	private BusinessSettings nuevaConfiguracion(Long comercioId) {
		Comercio comercio = comercios.findById(comercioId)
				.orElseThrow(() -> ApiException.notFound("COMERCIO_NOT_FOUND", "Comercio no encontrado"));
		return new BusinessSettings(comercio);
	}

	private SettingsResponse toResponse(BusinessSettings settings) {
		return new SettingsResponse(settings.getSlotIntervalMin(), settings.getMinNoticeMin(),
				settings.getMaxDaysAhead(), settings.getCancelNoticeMin());
	}
}
