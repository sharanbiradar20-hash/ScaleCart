package com.scalecart.order;

import com.scalecart.common.kafka.KafkaErrorConfig;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.MessageListenerContainer;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// Failure handling: after retries, a poison message is published to <topic>.DLT instead of blocking the partition.
class KafkaFailureHandlingTest {
    @SuppressWarnings("unchecked")
    private KafkaTemplate<String, String> mockKafkaTemplate() {
        KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
        var factory = mock(ProducerFactory.class);
        when(factory.getConfigurationProperties()).thenReturn(Map.of("delivery.timeout.ms", 2000, "request.timeout.ms", 1000));
        when(kafka.getProducerFactory()).thenReturn(factory);
        when(kafka.send(any(ProducerRecord.class))).thenReturn(CompletableFuture.completedFuture(null));
        return kafka;
    }

    @Test
    void deadLetterRecovererPublishesToDltTopicWithoutHardcodedPartition() {
        var kafka = mockKafkaTemplate();
        DeadLetterPublishingRecoverer recoverer = new KafkaErrorConfig().deadLetterRecoverer(kafka);
        var record = new ConsumerRecord<>("order.created", 0, 0L, "42", "{bad json");

        recoverer.accept(record, new RuntimeException("boom"));

        var captor = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafka).send(captor.capture());
        assertEquals("order.created.DLT", captor.getValue().topic());
        assertNull(captor.getValue().partition(), "partition -1 should let Kafka choose an available DLT partition");
        assertEquals("42", captor.getValue().key());
        assertEquals("{bad json", captor.getValue().value());
    }

    @Test
    @SuppressWarnings("unchecked")
    void errorHandlerRetriesThreeTimesBeforePublishingToDlt() {
        var kafka = mockKafkaTemplate();
        var config = new KafkaErrorConfig();
        DeadLetterPublishingRecoverer recoverer = config.deadLetterRecoverer(kafka);
        DefaultErrorHandler handler = config.kafkaErrorHandler(recoverer);
        Consumer<String, String> consumer = mock(Consumer.class);
        MessageListenerContainer container = mock(MessageListenerContainer.class);
        var record = new ConsumerRecord<>("order.created", 0, 7L, "42", "{bad json");
        var boom = new RuntimeException("boom");

        // Initial delivery + 2 retries must not publish to DLT yet.
        for (int attempt = 1; attempt <= 3; attempt++) {
            assertFalse(handler.handleOne(boom, record, consumer, container), "attempt " + attempt + " should retry");
            verify(kafka, never()).send(any(ProducerRecord.class));
        }

        // 4th failure (after 3 retries) recovers the record by publishing to <topic>.DLT.
        assertTrue(handler.handleOne(boom, record, consumer, container), "4th failure should recover to DLT");
        var captor = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafka, times(1)).send(captor.capture());
        assertEquals("order.created.DLT", captor.getValue().topic());
    }
}
