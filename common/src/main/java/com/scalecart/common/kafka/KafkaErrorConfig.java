package com.scalecart.common.kafka;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.*;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.*;
import org.springframework.util.backoff.FixedBackOff;

// Failed messages are retried 3 times, then sent to <topic>.DLT (dead-letter topic) instead of blocking the partition forever.
// Using partition -1 lets Kafka assign an available partition even if the DLT has a different partition count than the source topic.
@Configuration
@ConditionalOnBean(KafkaTemplate.class)
public class KafkaErrorConfig {
    @Bean
    public DeadLetterPublishingRecoverer deadLetterRecoverer(KafkaTemplate<String, String> kafka) {
        return new DeadLetterPublishingRecoverer(
            kafka,
            (ConsumerRecord<?, ?> record, Exception ex) -> new TopicPartition(record.topic() + ".DLT", -1)
        );
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(DeadLetterPublishingRecoverer recoverer) {
        return new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 3L));
    }
}
