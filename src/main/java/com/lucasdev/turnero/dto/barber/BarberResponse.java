package com.lucasdev.turnero.dto.barber;

import java.util.List;

public record BarberResponse(Long id, String name, List<Long> serviceIds) {
}
