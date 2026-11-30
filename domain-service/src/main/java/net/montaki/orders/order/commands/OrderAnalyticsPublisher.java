package net.montaki.orders.order.commands;

import net.montaki.orders.order.events.OrderEvents.OrderCreatedEvent;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.DisallowReplay;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
@Profile("order-command")
@ProcessingGroup("order-analytics-publisher")
@DisallowReplay
class OrderAnalyticsPublisher {
    private final KafkaTemplate<String, String> kafka;
    private final String topic;

    OrderAnalyticsPublisher(KafkaTemplate<String, String> kafka, @Value("${orders.analytics.topic:orders.created.v1}") String topic) {
        this.kafka = kafka;
        this.topic = topic;
    }

    @EventHandler
    void on(OrderCreatedEvent order) throws Exception {
        long cents = order.total().movePointRight(2).longValueExact();
        kafka.send(new ProducerRecord<>(topic, null, order.orderedAt().toEpochMilli(), order.id(), Long.toString(cents)))
                .get(20, TimeUnit.SECONDS);
    }
}
