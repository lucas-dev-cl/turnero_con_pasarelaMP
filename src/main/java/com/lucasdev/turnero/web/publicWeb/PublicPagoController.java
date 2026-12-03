package com.lucasdev.turnero.web.publicWeb;

import com.lucasdev.turnero.dto.pago.IniciarPagoResponse;
import com.lucasdev.turnero.service.mp.PagoService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Controlador público para iniciar pagos de citas.
 * 
 * <p>Los clientes usan este endpoint para obtener la URL de checkout de Mercado Pago
 * usando el token de gestión de su cita. No requiere autenticación JWT.</p>
 * 
 * <p>Flujo:</p>
 * <ol>
 *   <li>Cliente crea cita → recibe manageToken (UUID)</li>
 *   <li>Cliente llama a este endpoint con el manageToken</li>
 *   <li>Backend crea order en Mercado Pago y devuelve checkoutUrl</li>
 *   <li>Frontend redirige al cliente a la checkoutUrl de Mercado Pago</li>
 *   <li>Cliente paga en la pasarela de Mercado Pago</li>
 *   <li>Mercado Pago envía webhook al backend con el resultado</li>
 * </ol>
 */
@RestController
@RequestMapping("/api/v1")
public class PublicPagoController {

    private final PagoService pagoService;

    public PublicPagoController(PagoService pagoService) {
        this.pagoService = pagoService;
    }

    /**
     * Inicia el pago de una cita usando su token de gestión.
     * 
     * @param token Token de gestión de la cita (UUID)
     * @return IniciarPagoResponse con la URL de checkout de Mercado Pago
     */
    @PostMapping("/appointments/manage/{token}/pay")
    public IniciarPagoResponse iniciarPago(@PathVariable UUID token) {
        return pagoService.iniciarPorToken(token);
    }
}
