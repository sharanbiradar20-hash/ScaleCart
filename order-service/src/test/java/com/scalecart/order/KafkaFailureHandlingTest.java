package com.scalecart.order;

import org.junit.jupiter.api.Test;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import com.scalecart.common.kafka.KafkaErrorConfig;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
// Failure handling: after retries, a poison message is published to <topic>.DLT instead of blocking the partition.

class KafkaFailureHandlingTest {
    @Test void deadLetterRecovererPublishesToDltTopic() {
        @SuppressWarnings("unchecked") KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
        var factory = mock(org.springframework.kafka.core.ProducerFactory.class);
        when(factory.getConfigurationProperties()).thenReturn(java.util.Map.of("delivery.timeout.ms", 2000, "request.timeout.ms", 1000));
        when(kafka.getProducerFactory()).thenReturn(factory);
        when(kafka.send(any(org.apache.kafka.clients.producer.ProducerRecord.class))).thenReturn(java.util.concurrent.CompletableFuture.completedFuture(null));
        DeadLetterPublishingRecoverer recoverer = new KafkaErrorConfig().deadLetterRecoverer(kafka);
        var record = new ConsumerRecord<>("order.created", 0, 0L, "42", "{bad json");
        recoverer.accept(record, new RuntimeException("boom"));
        var captor = org.mockito.ArgumentCaptor.forClass(org.apache.kafka.clients.producer.ProducerRecord.class);
        verify(kafka).send(captor.capture());
        assertEquals("order.created.DLT", captor.getValue().topic());
        assertEquals("42", captor.getValue().key());
        assertEquals("{bad json", captor.getValue().value());
    }
}
