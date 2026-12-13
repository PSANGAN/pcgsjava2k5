package com.pcgs.kafka.process.model;

/** Where the record landed in Kafka (from RecordMetadata). */
public record PublishResult(String topic, int partition, long offset, long timestamp) {
}