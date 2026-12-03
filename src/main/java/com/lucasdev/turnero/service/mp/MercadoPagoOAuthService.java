package com.lucasdev.turnero.service.mp;

import com.lucasdev.turnero.domain.comercio.ComercioMercadoPago;
import com.lucasdev.turnero.domain.pagoMp.MercadoPagoOAuthState;
import com.lucasdev.turnero.dto.oauth.ConexionMpStatusResponse;
import com.lucasdev.turnero.error.PagoNoPermitidoException;
import com.lucasdev.turnero.integration.mercadoPago.request.MercadoPagoOAuthProperties;
import com.lucasdev.turnero.repo.comercio.ComercioMercadoPagoRepository;
import com.lucasdev.turnero.repo.pago.MercadoPagoOAuthStateRepository;
import com.lucasdev.turnero.service.redis.RedisTokenService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

@Service
@Slf4j
public class MercadoPagoOAuthService {

    private static final Duration VIDA_STATE = Duration.ofMinutes(10);

    private final MercadoPagoOAuthStateRepository states;
    private final ComercioMercadoPagoRepository comercioMpRepo;
    private final MercadoPagoOAuthProperties props;
    private final WebClient webClient;
    private final SecureRandom random;
    private final RedisTokenService redisTokenService;

    public MercadoPagoOAuthService(MercadoPagoOAuthStateRepository states,
                                   ComercioMercadoPagoRepository comercioMpRepo,
                                   MercadoPagoOAuthProperties props,
                                   WebClient mercadoPagoWebClient,
                                   RedisTokenService redisTokenService) {
        this.states = states;
        this.comercioMpRepo = comercioMpRepo;
        this.props = props;
        this.webClient = mercadoPagoWebClient;
        this.random = new SecureRandom();
        this.redisTokenService = redisTokenService;
    }

    /**
     * Inicia la conexión de un comercio con Mercado Pago (flujo OAuth).
     *
     * <p>Genera un {@code state} aleatorio e impredecible, lo guarda en la base asociado al
     * comercio y con fecha de vencimiento, y devuelve la URL de Mercado Pago a la que hay que
     * mandar al dueño para que autorice la aplicación. El {@code state} se usa luego en el
     * callback para saber a qué comercio pertenece la conexión y para evitar que alguien
     * enganche su cuenta de MP a un comercio ajeno.</p>
     *
     * <p>Antes de crear el nuevo {@code state}, elimina los vencidos para no acumular basura.</p>
     *
     * @param comercioId id del comercio que se quiere conectar (debe salir del JWT, no del cliente)
     * @return URL de autorización de Mercado Pago, con el {@code state} incluido
     */
    public String urlDeConexion(Long comercioId) {
        // Borramos los estados que están vencidos
        states.borrarVencidos(Instant.now());

        byte[] bytes = new byte[32];
        random.nextBytes(bytes);

        // Generamos el siguiente estado
        String state = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant venceEn = Instant.now().plus(VIDA_STATE);
        states.save(new MercadoPagoOAuthState(state, comercioId, venceEn));

        String authorizationUrl = UriComponentsBuilder.fromUriString(props.authorizationUrl())
                .queryParam("client_id", props.clientId())
                .queryParam("response_type", "code")
                .queryParam("platform_id", "mp")
                .queryParam("state", state)
                .queryParam("redirect_uri", props.redirectUri())
                .encode()
                .build()
                .toUriString();

        log.info(
                "MP OAuth authorization URL generada | comercioId={} | clientId={} | redirectUri={} | venceEn={} | url={}",
                comercioId,
                props.clientId(),
                props.redirectUri(),
                venceEn,
                authorizationUrl
        );

        return authorizationUrl;
    }

    /**
     * Completa la conexión cuando Mercado Pago devuelve al usuario al callback.
     *
     * <p>Pasos: busca el {@code state} recibido, lo consume (uso único) y verifica que no esté
     * vencido, canjea el {@code code} por los tokens de acceso y los guarda asociados al comercio
     * que originó el {@code state}. El comercio nunca se toma de un parámetro del callback.</p>
     *
     * @param code  código de autorización entregado por Mercado Pago
     * @param state valor generado en {@link #urlDeConexion(Long)}
     * @throws PagoNoPermitidoException si el {@code state} no existe, ya fue usado o venció
     */
    public void completarConexion(String code, String state) {
        // buscamos el estado generado
        MercadoPagoOAuthState pendiente = states.findById(state)
                .orElseThrow(() -> new PagoNoPermitidoException("Pedido de conexión inválido"));

        if (states.consumir(state) != 1 || pendiente.getVenceEn().isBefore(Instant.now())) {
            throw new PagoNoPermitidoException("El pedido de conexión venció");
        }
        MercadoPagoTokenResponse token = canjearCodigo(code);
        guardar(new ComercioMercadoPago(pendiente.getComercioId()), token);
    }

    /**
     * Canjea el código de autorización por los tokens OAuth del comercio.
     *
     * <p>Hace una llamada servidor a servidor al endpoint {@code /oauth/token} de Mercado Pago,
     * enviando el {@code code} junto con las credenciales de la aplicación en un formulario
     * {@code application/x-www-form-urlencoded}. Con {@code mp.oauth.test-token=true} Mercado
     * Pago devuelve credenciales de sandbox (cuentas de prueba).</p>
     *
     * @param code código de autorización recibido en el callback
     * @return respuesta de Mercado Pago con {@code access_token}, {@code refresh_token} y vencimiento
     */
    private MercadoPagoTokenResponse canjearCodigo(String code) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "authorization_code");
        form.add("code", code);
        form.add("client_id", props.clientId());
        form.add("client_secret", props.clientSecret());
        form.add("redirect_uri", props.redirectUri());
        form.add("test_token", String.valueOf(props.testToken()));

        return webClient.post()
                .uri("/oauth/token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .accept(MediaType.APPLICATION_JSON)
                .body(BodyInserters.fromFormData(form))
                .retrieve()
                .bodyToMono(MercadoPagoTokenResponse.class)
                .block();
    }

    /**
     * Guarda o actualiza los tokens OAuth de un comercio.
     *
     * <p>Los tokens permiten operar en Mercado Pago en nombre del comercio, por lo que
     * deben almacenarse protegidos y nunca exponerse en respuestas ni logs.</p>
     *
     * <p>El refresh token se guarda en Redis para mayor seguridad y acceso rápido.
     * El access token y metadata se guardan en la base de datos.</p>
     *
     * @param comercioMp entidad que representa la conexión del comercio con Mercado Pago
     * @param token      tokens devueltos por Mercado Pago al canjear el código
     */
    private void guardar(ComercioMercadoPago comercioMp, MercadoPagoTokenResponse token) {
        // Guardar refresh token en Redis
        redisTokenService.saveMpRefreshToken(comercioMp.getComercioId(), token.refreshToken());
        
        // Guardar access token y metadata en base de datos (sin refresh token)
        comercioMp.actualizar(token.userId(), token.accessToken(), null, token.calcularExpiracion());
        comercioMpRepo.save(comercioMp);
    }

    /**
     * Refresca el access token usando el refresh token.
     *
     * <p>Este método se utiliza cuando el access token actual está vencido o próximo a vencer.
     * Realiza una llamada al endpoint {@code /oauth/token} de Mercado Pago utilizando el
     * flujo {@code grant_type=refresh_token}.</p>
     *
     * <p>El proceso de refresh:</p>
     * <ul>
     *   <li>Obtiene el refresh_token desde Redis</li>
     *   <li>Envía el refresh_token junto con client_id y client_secret</li>
     *   <li>Recibe un nuevo access_token, un nuevo refresh_token y el tiempo de expiración</li>
     *   <li>Actualiza Redis con el nuevo refresh_token y la base de datos con el access_token</li>
     * </ul>
     *
     * <p>Nota: Mercado Pago puede rotar el refresh_token, por lo que siempre se debe guardar
     * el nuevo refresh_token devuelto, no reutilizar el anterior.</p>
     *
     * @param comercioMp entidad que representa la conexión del comercio con Mercado Pago
     * @return respuesta de Mercado Pago con los nuevos tokens (access_token, refresh_token y vencimiento)
     * @throws RuntimeException si falla la llamada a Mercado Pago o no hay refresh token en Redis
     */
    public MercadoPagoTokenResponse refrescarToken(ComercioMercadoPago comercioMp) {
        String refreshToken = redisTokenService.getMpRefreshToken(comercioMp.getComercioId());
        if (refreshToken == null) {
            throw new PagoNoPermitidoException("No hay refresh token disponible en Redis para el comercio");
        }

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "refresh_token");
        form.add("refresh_token", refreshToken);
        form.add("client_id", props.clientId());
        form.add("client_secret", props.clientSecret());

        MercadoPagoTokenResponse token = webClient.post()
                .uri("/oauth/token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .accept(MediaType.APPLICATION_JSON)
                .body(BodyInserters.fromFormData(form))
                .retrieve()
                .bodyToMono(MercadoPagoTokenResponse.class)
                .block();

        guardar(comercioMp, token);
        log.info("Token refrescado exitosamente | comercioId={} | nuevoVencimiento={}",
                comercioMp.getComercioId(), token.calcularExpiracion());

        return token;
    }

    /**
     * Devuelve un access token vigente para el comercio, con auto-refresh si es necesario.
     *
     * <p>Este es el método principal que deben usar los componentes que necesitan operar
     * con la API de Mercado Pago en nombre de un comercio. Garantiza que el token devuelto
     * esté vigente y listo para usar.</p>
     *
     * <p>Lógica de auto-refresh:</p>
     * <ul>
     *   <li>Busca la configuración OAuth del comercio en la base de datos</li>
     *   <li>Verifica el campo {@code vence_en} del access_token actual</li>
     *   <li>Si el token vence en menos de 5 minutos, llama a {@link #refrescarToken(ComercioMercadoPago)}</li>
     *   <li>Si el token está vigente, lo devuelve directamente sin hacer llamadas externas</li>
     * </ul>
     *
     * <p>El margen de 5 minutos es una medida de seguridad para evitar usar tokens que
     * podrían expirar durante una operación larga de la API.</p>
     *
     * @param comercioId identificador del comercio cuyo token se necesita
     * @return access_token vigente listo para usar en llamadas a la API de Mercado Pago
     * @throws PagoNoPermitidoException si el comercio no tiene una conexión OAuth activa con Mercado Pago
     * @throws RuntimeException si falla el refresh del token (error de red o de Mercado Pago)
     */
    public String obtenerTokenVigente(Long comercioId) {
        ComercioMercadoPago comercioMp = comercioMpRepo.findByComercioId(comercioId)
                .orElseThrow(() -> new PagoNoPermitidoException(
                        "El comercio no conectó Mercado Pago"));

        // Refrescar si vence en menos de 5 minutos (margen de seguridad)
        if (comercioMp.getVenceEn().isBefore(Instant.now().plus(Duration.ofMinutes(5)))) {
            MercadoPagoTokenResponse token = refrescarToken(comercioMp);
            return token.accessToken();
        }

        return comercioMp.getAccessToken();
    }

    /**
     * Verifica el estado de conexión de un comercio con Mercado Pago.
     *
     * <p>Este método permite al frontend saber si debe mostrar el botón de conexión
     * con Mercado Pago. Devuelve información sobre:</p>
     * <ul>
     *   <li>Si el comercio está conectado</li>
     *   <li>El ID de usuario de Mercado Pago</li>
     *   <li>La fecha de vencimiento del access token</li>
     *   <li>Si el token está vigente (no expiró)</li>
     * </ul>
     *
     * @param comercioId identificador del comercio a verificar
     * @return ConexionMpStatusResponse con el estado de la conexión
     */
    public ConexionMpStatusResponse verificarEstadoConexion(Long comercioId) {
        return comercioMpRepo.findByComercioId(comercioId)
                .map(comercioMp -> {
                    boolean tokenVigente = comercioMp.getVenceEn().isAfter(Instant.now().plus(Duration.ofMinutes(5)));
                    return ConexionMpStatusResponse.conectado(
                            comercioMp.getMpUserId(),
                            comercioMp.getVenceEn(),
                            tokenVigente
                    );
                })
                .orElse(ConexionMpStatusResponse.noConectado());
    }
}
