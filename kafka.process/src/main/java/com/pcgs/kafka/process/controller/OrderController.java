package com.pcgs.kafka.process.controller;

import com.pcgs.kafka.process.event.OrderEvent;
import com.pcgs.kafka.process.model.CreateOrderRequest;
import com.pcgs.kafka.process.model.OrderResponse;
import com.pcgs.kafka.process.model.PublishResult;
import com.pcgs.kafka.process.service.OrderEventProducer;
import jakarta.validation.Valid;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderEventProducer producer;

    public OrderController(OrderEventProducer producer) {
        this.producer = producer;
    }

    @PostMapping("/sync")
    public ResponseEntity<OrderResponse> createSync(@Valid @RequestBody CreateOrderRequest request) {
        OrderEvent event = OrderEvent.from(request);
        PublishResult result = producer.sendSync(event);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new OrderResponse("PUBLISHED", event.eventId(), event.orderId(), result));
    }

    @PostMapping("/async")
    public ResponseEntity<OrderResponse> createAsync(@Valid @RequestBody CreateOrderRequest request) {
        OrderEvent event = OrderEvent.from(request);
        producer.sendAsync(event);
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(new OrderResponse("ACCEPTED", event.eventId(), event.orderId(), null));
    }
}
