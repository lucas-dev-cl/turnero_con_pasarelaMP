package com.lucasdev.turnero.repo.setting;

import org.springframework.data.jpa.repository.JpaRepository;

import com.lucasdev.turnero.domain.setting.BusinessSettings;

public interface BusinessSettingsRepository extends JpaRepository<BusinessSettings, Integer> {
}
