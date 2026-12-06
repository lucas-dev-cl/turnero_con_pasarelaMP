package com.lucasdev.turnero.error;

import org.springframework.http.HttpStatus;

/**
 * Error de negocio con un codigo estable para el cliente de la API.
 */
public class ApiException extends RuntimeException {

	private final String code;
	private final HttpStatus status;

	public ApiException(String code, HttpStatus status, String message) {
		super(message);
		this.code = code;
		this.status = status;
	}

	public String getCode() {
		return code;
	}

	public HttpStatus getStatus() {
		return status;
	}

	public static ApiException badRequest(String code, String message) {
		return new ApiException(code, HttpStatus.BAD_REQUEST, message);
	}

	public static ApiException notFound(String code, String message) {
		return new ApiException(code, HttpStatus.NOT_FOUND, message);
	}

	public static ApiException conflict(String code, String message) {
		return new ApiException(code, HttpStatus.CONFLICT, message);
	}

	public static ApiException unauthorized(String code, String message) {
		return new ApiException(code, HttpStatus.UNAUTHORIZED, message);
	}

	public static ApiException unprocessable(String code, String message) {
		return new ApiException(code, HttpStatus.valueOf(422), message);
	}

	/** Demasiados intentos sobre una accion publica (limite de pedidos de mail). */
	public static ApiException tooManyRequests(String code, String message) {
		return new ApiException(code, HttpStatus.TOO_MANY_REQUESTS, message);
	}
}
