package com.lucasdev.turnero.web.admin;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lucasdev.turnero.dto.settings.SettingsRequest;
import com.lucasdev.turnero.dto.settings.SettingsResponse;
import com.lucasdev.turnero.service.settings.SettingsService;

import jakarta.validation.Valid;

/**
 * Controlador para la configuración del negocio desde el panel de administración.
 * 
 * <p>Endpoints disponibles:</p>
 * <ul>
 *   <li>GET / - Obtener configuración actual (intervalo de slots, anticipación mínima, días máximos, plazo de cancelación)</li>
 *   <li>PUT / - Actualizar configuración del negocio</li>
 * </ul>
 * 
 * <p>Este controlador está protegido por autenticación JWT (requiere token de admin).</p>
 */
@RestController
@RequestMapping("/api/v1/admin/settings")
public class AdminSettingsController {

	private final SettingsService settings;

	public AdminSettingsController(SettingsService settings) {
		this.settings = settings;
	}

	@GetMapping
	public SettingsResponse get() {
		return settings.settings();
	}

	@PutMapping
	public SettingsResponse update(@Valid @RequestBody SettingsRequest request) {
		return settings.update(request);
	}
}
