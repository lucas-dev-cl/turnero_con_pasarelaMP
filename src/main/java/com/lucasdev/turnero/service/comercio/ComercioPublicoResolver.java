package com.lucasdev.turnero.service.comercio;

import com.lucasdev.turnero.domain.comercio.Comercio;
import com.lucasdev.turnero.error.ApiException;
import com.lucasdev.turnero.repo.comercio.ComercioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Traduce el slug de la URL publica al comercio dueño de los datos.
 *
 * <p>Todas las rutas publicas ({@code /api/v1/{slug}/...}) resuelven el comercio
 * aca y despues consultan filtrando por {@code comercioId}. Ese id nunca lo manda
 * el cliente: sale del slug.</p>
 *
 * <p>El slug se normaliza antes de buscar para tolerar lo que hoy manda el front
 * (el nombre del comercio, ej. {@code "Peluqueria Demo"}): minusculas, sin
 * acentos y con guiones. Asi {@code "Peluqueria Demo"} y
 * {@code "peluqueria-demo"} llegan al mismo comercio.</p>
 */
@Service
public class ComercioPublicoResolver {

	private final ComercioRepository comercios;

	public ComercioPublicoResolver(ComercioRepository comercios) {
		this.comercios = comercios;
	}

	/**
	 * Comercio activo dueño del slug.
	 *
	 * @param slug segmento de la URL publica
	 * @return comercio activo
	 * @throws ApiException 404 {@code COMERCIO_NOT_FOUND} si no existe o esta inactivo
	 */
	@Transactional(readOnly = true)
	public Comercio porSlug(String slug) {
		String normalizado = normalizar(slug);
		if (normalizado.isEmpty()) {
			throw ApiException.notFound("COMERCIO_NOT_FOUND", "Comercio no encontrado");
		}
		return comercios.findBySlugAndActivoTrue(normalizado)
				.orElseThrow(() -> ApiException.notFound("COMERCIO_NOT_FOUND", "Comercio no encontrado"));
	}

	/**
	 * Lleva un texto al formato del slug: minusculas, sin acentos, solo
	 * {@code a-z0-9} y guiones simples.
	 *
	 * @param valor texto a normalizar (puede ser null)
	 * @return slug canonico, cadena vacia si no queda nada util
	 */
	public static String normalizar(String valor) {
		if (valor == null) {
			return "";
		}
		String sinAcentos = Normalizer.normalize(valor, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
		return sinAcentos.toLowerCase(Locale.ROOT)
				.replaceAll("[^a-z0-9]+", "-")
				.replaceAll("^-+|-+$", "");
	}
}
