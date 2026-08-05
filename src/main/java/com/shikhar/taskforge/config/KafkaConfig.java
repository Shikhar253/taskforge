package com.shikhar.taskforge.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    public static final String JOBS_TOPIC = "taskforge.jobs";
    public static final String JOBS_DLQ_TOPIC = "taskforge.jobs.dlq";

    @Bean
    public NewTopic jobsTopic() {
        return TopicBuilder.name(JOBS_TOPIC)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic jobsDlqTopic() {
        return TopicBuilder.name(JOBS_DLQ_TOPIC)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
