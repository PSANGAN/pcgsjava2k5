package com.pcgs.kafka.process.model;

/**
 * OUTPUT MODEL - returned to the REST client.
 * For SYNC calls the Kafka metadata (partition/offset) is known; for ASYNC it is null.
 */
public record OrderResponse(String status, String eventId, String orderId, PublishResult kafka) {
}