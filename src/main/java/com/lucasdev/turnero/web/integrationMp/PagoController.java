package com.lucasdev.turnero.web.integrationMp;

import com.lucasdev.turnero.dto.pago.IniciarPagoResponse;
import com.lucasdev.turnero.service.mp.PagoService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Endpoints de pago que usa el front. */
@RestController
public class PagoController {

    private final PagoService pagoService;

    public PagoController(PagoService pagoService) {
        this.pagoService = pagoService;
    }

    /**
     * Inicia (o retoma) el pago de un turno y devuelve la URL de checkout.
     *
     * <p>Se aceptan las dos rutas por compatibilidad: la version con
     * {@code /api/v1} es la canonica (igual que el resto de los endpoints
     * publicos) y es la que consume el front.</p>
     */
    @PostMapping({ "/api/v1/appointments/manage/{token}/pago", "/api/appointments/manage/{token}/pago" })
    public IniciarPagoResponse iniciar(@PathVariable UUID token) {
        return pagoService.iniciarPorToken(token);
    }
}
