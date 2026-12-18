package com.javapratice.securegate.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import tools.jackson.databind.ObjectMapper;

@Component
public class DecisionPublisher {

    public static final String TOPIC = "risk.decisions";
    private static final Logger log = LoggerFactory.getLogger(DecisionPublisher.class);

    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper mapper;

    public DecisionPublisher(KafkaTemplate<String, String> kafka, ObjectMapper mapper) {
        this.kafka = kafka;
        this.mapper = mapper;
    }

    // Never throws. A payment check must not fail because Kafka is down.
    public void publish(DecisionEvent event) {
        try {
            String json = mapper.writeValueAsString(event);
            // The account id is the key, so one account's events stay in order.
            kafka.send(TOPIC, event.accountId(), json).whenComplete((result, error) -> {
                if (error != null) {
                    log.warn("Could not publish decision for {}: {}", event.accountId(), error.toString());
                }
            });
        } catch (RuntimeException e) {
            log.warn("Could not publish decision for {}: {}", event.accountId(), e.toString());
        }
    }
}