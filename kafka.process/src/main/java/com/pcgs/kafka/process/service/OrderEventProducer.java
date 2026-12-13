package com.pcgs.kafka.process.service;

import com.pcgs.kafka.process.event.OrderEvent;
import com.pcgs.kafka.process.exception.EventPublishException;
import com.pcgs.kafka.process.exception.EventPublishTimeoutException;
import com.pcgs.kafka.process.model.PublishResult;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
public class OrderEventProducer {

    private static final Logger log = LoggerFactory.getLogger(OrderEventProducer.class);

    private final KafkaTemplate<String, OrderEvent> kafkaTemplate;
    private final String topic;
    private final long syncTimeoutMs;

    public OrderEventProducer(KafkaTemplate<String, OrderEvent> kafkaTemplate,
                              @Value("${app.kafka.topic.orders}") String topic,
                              @Value("${app.kafka.sync-timeout-ms}") long syncTimeoutMs) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
        this.syncTimeoutMs = syncTimeoutMs;
    }

    /** SYNC: block until the broker acknowledges (or fails). */
    public PublishResult sendSync(OrderEvent event) {
        try {
            SendResult<String, OrderEvent> result =
                    kafkaTemplate.send(buildRecord(event)).get(syncTimeoutMs, TimeUnit.MILLISECONDS);
            return toPublishResult(event, result);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new EventPublishException("Interrupted while publishing " + event.eventId(), e);
        } catch (ExecutionException e) {
            log.error("SYNC send failed eventId={} key={}", event.eventId(), event.orderId(), e.getCause());
            throw new EventPublishException("Kafka rejected event " + event.eventId(), e.getCause());
        } catch (TimeoutException e) {
            log.error("SYNC send timed out eventId={} after {} ms", event.eventId(), syncTimeoutMs);
            throw new EventPublishTimeoutException("No Kafka acknowledgement within " + syncTimeoutMs + " ms", e);
        } catch (RuntimeException e) {
            // thrown directly by send(): serialization error, buffer full / metadata fetch timeout (max.block.ms)
            log.error("SYNC send could not be started eventId={}", event.eventId(), e);
            throw new EventPublishException("Could not hand event to Kafka producer", e);
        }
    }

    /** ASYNC: return immediately; the outcome is handled in the callback. */
    public CompletableFuture<SendResult<String, OrderEvent>> sendAsync(OrderEvent event) {
        CompletableFuture<SendResult<String, OrderEvent>> future = kafkaTemplate.send(buildRecord(event));
        future.whenComplete((result, ex) -> {
            if (ex == null) {
                toPublishResult(event, result);
            } else {
                // Nobody is waiting on the HTTP call any more: log, alert, or write to an outbox/DLQ.
                log.error("ASYNC send FAILED eventId={} key={}", event.eventId(), event.orderId(), ex);
            }
        });
        return future;
    }

    private ProducerRecord<String, OrderEvent> buildRecord(OrderEvent event) {
        ProducerRecord<String, OrderEvent> record =
                new ProducerRecord<>(topic, null, event.orderId(), event);
        record.headers().add("event-id", event.eventId().getBytes(StandardCharsets.UTF_8));
        record.headers().add("event-type", event.eventType().getBytes(StandardCharsets.UTF_8));
        record.headers().add("source", "kafka.process".getBytes(StandardCharsets.UTF_8));
        return record;
    }

    private PublishResult toPublishResult(OrderEvent event, SendResult<String, OrderEvent> result) {
        RecordMetadata md = result.getRecordMetadata();
        log.info("Kafka ACK eventId={} key={} topic={} partition={} offset={} timestamp={}",
                event.eventId(), event.orderId(), md.topic(), md.partition(), md.offset(), md.timestamp());
        return new PublishResult(md.topic(), md.partition(), md.offset(), md.timestamp());
    }
}