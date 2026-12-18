package com.javapratice.securegate.alerts;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.javapratice.securegate.events.DecisionEvent;
import com.javapratice.securegate.events.DecisionPublisher;

import tools.jackson.databind.ObjectMapper;

@Component
public class AlertListener {

    private static final Logger log = LoggerFactory.getLogger(AlertListener.class);

    private final ObjectMapper mapper;
    private final AlertService alerts;

    public AlertListener(ObjectMapper mapper, AlertService alerts) {
        this.mapper = mapper;
        this.alerts = alerts;
    }

    @KafkaListener(topics = DecisionPublisher.TOPIC)
    public void onDecision(String json) {
        DecisionEvent event;
        try {
            event = mapper.readValue(json, DecisionEvent.class);
        } catch (RuntimeException e) {
            // A message we cannot read is skipped, so it cannot block the ones behind it.
            log.warn("Ignoring unreadable decision event: {}", e.toString());
            return;
        }
        alerts.recordIfRisky(event);
    }
}