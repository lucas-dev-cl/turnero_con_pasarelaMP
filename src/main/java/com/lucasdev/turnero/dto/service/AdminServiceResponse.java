package com.lucasdev.turnero.dto.service;

import java.math.BigDecimal;

public record AdminServiceResponse(Long id, String name, Integer durationMin, BigDecimal price, boolean active) {
}
