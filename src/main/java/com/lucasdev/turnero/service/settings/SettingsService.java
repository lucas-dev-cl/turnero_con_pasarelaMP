package com.lucasdev.turnero.service.settings;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lucasdev.turnero.domain.setting.BusinessSettings;
import com.lucasdev.turnero.dto.settings.BookingRulesResponse;
import com.lucasdev.turnero.dto.settings.SettingsRequest;
import com.lucasdev.turnero.dto.settings.SettingsResponse;
import com.lucasdev.turnero.repo.setting.BusinessSettingsRepository;

@Service
public class SettingsService {

	private final BusinessSettingsRepository repository;
	private final String timeZone;

	public SettingsService(BusinessSettingsRepository repository,
		@Value("${turnero.time-zone:America/Argentina/Buenos_Aires}") String timeZone) {
		this.repository = repository;
		this.timeZone = timeZone;
	}

	@Transactional(readOnly = true)
	public BusinessSettings current() {
		return repository.findById(1)
				.orElseThrow(() -> new IllegalStateException("Falta la fila de business_settings"));
	}

	@Transactional(readOnly = true)
	public BookingRulesResponse bookingRules() {
		BusinessSettings settings = current();
		return new BookingRulesResponse(settings.getSlotIntervalMin(), settings.getMinNoticeMin(),
				settings.getMaxDaysAhead(), settings.getCancelNoticeMin(), timeZone);
	}

	@Transactional(readOnly = true)
	public SettingsResponse settings() {
		BusinessSettings settings = current();
		return new SettingsResponse(settings.getSlotIntervalMin(), settings.getMinNoticeMin(),
				settings.getMaxDaysAhead(), settings.getCancelNoticeMin());
	}

	@Transactional
	public SettingsResponse update(SettingsRequest request) {
		BusinessSettings settings = current();
		settings.setSlotIntervalMin(request.slotIntervalMin());
		settings.setMinNoticeMin(request.minNoticeMin());
		settings.setMaxDaysAhead(request.maxDaysAhead());
		settings.setCancelNoticeMin(request.cancelNoticeMin());
		return settings();
	}
}
