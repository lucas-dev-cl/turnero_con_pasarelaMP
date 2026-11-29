package com.lucasdev.turnero.error;

import java.time.OffsetDateTime;

public record ApiErrorResponse(String code, String message, OffsetDateTime timestamp, String path) {

	public static ApiErrorResponse of(String code, String message, String path) {
		return new ApiErrorResponse(code, message, OffsetDateTime.now(), path);
	}
}
