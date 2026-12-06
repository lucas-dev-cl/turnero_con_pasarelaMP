package com.lucasdev.turnero.dto.payout;

import java.util.List;

public record PayoutDetailResponse(PayoutResponse payout, List<PayoutAppointmentResponse> appointments) {
}
