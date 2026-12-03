package com.lucasdev.turnero.integration.mercadoPago.webClient;

import com.lucasdev.turnero.domain.appointment.Appointment;
import com.lucasdev.turnero.error.PasarelaPagoException;
import com.lucasdev.turnero.repo.appointment.AppointmentRepository;
import com.lucasdev.turnero.service.mp.MercadoPagoOAuthService;
import com.lucasdev.turnero.service.mp.TokenOAuthComercio;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class TokenOAuthComercioImpl implements TokenOAuthComercio {

    private final AppointmentRepository appointments;
    private final MercadoPagoOAuthService oauthService;

    public TokenOAuthComercioImpl(AppointmentRepository appointments, MercadoPagoOAuthService oauthService) {
        this.appointments = appointments;
        this.oauthService = oauthService;
    }

    /**
     * Devuelve el access token vigente del comercio dueño del turno.
     *
     * <p>Este método implementa la interfaz {@link TokenOAuthComercio} y es utilizado por
     * {@link MercadoPagoTokenProvider} para obtener el token OAuth necesario para operar
     * con la API de Mercado Pago en nombre de un comercio específico.</p>
     *
     * <p>Flujo de operación:</p>
     * <ol>
     *   <li>Busca el turno por su ID para identificar el comercio dueño</li>
     *   <li>Llama a {@link MercadoPagoOAuthService#obtenerTokenVigente(Long)} con el ID del comercio</li>
     *   <li>El servicio de OAuth se encarga de verificar el vencimiento y refrescar el token si es necesario</li>
     * </ol>
     *
     * <p>El auto-refresh es transparente para este componente: si el token está vencido o próximo a vencer,
     * {@code MercadoPagoOAuthService} lo refresca automáticamente antes de devolverlo.</p>
     *
     * @param turnoId identificador del turno cuyo comercio dueño se necesita autenticar
     * @return access token vigente listo para usar en llamadas a la API de Mercado Pago
     * @throws PasarelaPagoException si el turno no existe o el comercio no tiene conexión OAuth activa
     */
    @Override
    @Transactional(readOnly = true)
    public String accessTokenDelTurno(Long turnoId) {
        Appointment turno = appointments.findById(turnoId)
                .orElseThrow(() -> new PasarelaPagoException("Turno no encontrado", null));

        // Usa obtenerTokenVigente que refresca automáticamente si está vencido
        return oauthService.obtenerTokenVigente(turno.getComercio().getId());
    }
}
