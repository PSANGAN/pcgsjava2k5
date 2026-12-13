package com.pcgs.kafka.process.event;

import com.pcgs.kafka.process.model.CreateOrderRequest;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * EVENT (Kafka message contract) - what is written to the topic as JSON.
 *
 * Relationship with OrderRequest:
 *   - copies the business fields (customerId, product, quantity, price)
 *   - ADDS what the server owns: eventId, orderId, eventType, totalAmount, createdAt
 * The request is the API contract; the event is the messaging contract.
 * They are kept separate so each can evolve independently.
 */
/** What we publish to Kafka: the request data plus event metadata. */
public record OrderEvent(
        String eventId,
        String eventType,
        Instant eventTime,
        String orderId,
        String customerId,
        String product,
        int quantity,
        BigDecimal amount) {

    public static final String ORDER_CREATED = "ORDER_CREATED";

    public static OrderEvent from(CreateOrderRequest r) {
        return new OrderEvent(
                UUID.randomUUID().toString(),
                ORDER_CREATED,
                Instant.now(),
                r.orderId(), r.customerId(), r.product(), r.quantity(), r.amount());
    }
}
