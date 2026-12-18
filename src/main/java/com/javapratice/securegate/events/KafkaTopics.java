package com.javapratice.securegate.events;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopics {

    @Bean
    NewTopic riskDecisionsTopic() {
        return TopicBuilder.name(DecisionPublisher.TOPIC).partitions(1).replicas(1).build();
    }
}