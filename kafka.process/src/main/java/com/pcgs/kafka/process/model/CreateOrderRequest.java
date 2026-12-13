package com.pcgs.kafka.process.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/** What the client sends (REST input model). */
public record CreateOrderRequest(
        @NotBlank String orderId,
        @NotBlank String customerId,
        @NotBlank String product,
        @Positive int quantity,
        @NotNull @DecimalMin("0.01") BigDecimal amount) {
}
