package com.lucasdev.turnero.service.comercio;

import com.lucasdev.turnero.repo.appointment.AppointmentRepository;
import com.lucasdev.turnero.repo.comercio.ComercioRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

/** Servicio de autorización para validar acceso a comercios. */
@Service
public class ComercioAccesoService implements ComercioAcceso {

    private final ComercioRepository comercios;
    private final AppointmentRepository appointments;

    public ComercioAccesoService(ComercioRepository comercios, AppointmentRepository appointments) {
        this.comercios = comercios;
        this.appointments = appointments;
    }

    @Override
    public boolean esDueno(String usuario, Long comercioId) {
        return comercios.existsByIdAndDuenoEmail(comercioId, usuario);
    }

    @Override
    public Long comercioIdDelTurno(Long turnoId) {
        return appointments.findComercioIdById(turnoId)
                .orElseThrow(() -> new EntityNotFoundException("Turno no encontrado"));
    }

    /**
     * Obtiene el comercioId del usuario autenticado desde el JWT.
     *
     * @return ID del comercio del usuario autenticado
     * @throws IllegalStateException si no hay usuario autenticado o no tiene comercioId
     */
    public Long obtenerComercioIdAutenticado() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt)) {
            throw new IllegalStateException("Usuario no autenticado");
        }
        Jwt jwt = (Jwt) auth.getPrincipal();
        Object comercioId = jwt.getClaim("comercioId");
        if (comercioId == null) {
            throw new IllegalStateException("El token no contiene comercioId");
        }
        return ((Number) comercioId).longValue();
    }

    /**
     * Verifica que el usuario autenticado pertenezca al comercio especificado.
     *
     * @param comercioId ID del comercio a verificar
     * @throws IllegalStateException si el usuario no pertenece al comercio
     */
    public void verificarAccesoComercio(Long comercioId) {
        Long comercioIdAutenticado = obtenerComercioIdAutenticado();
        if (!comercioIdAutenticado.equals(comercioId)) {
            throw new IllegalStateException("No tienes acceso a este comercio");
        }
    }
}
