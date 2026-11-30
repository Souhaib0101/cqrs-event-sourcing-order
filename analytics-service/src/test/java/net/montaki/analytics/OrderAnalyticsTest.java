package net.montaki.analytics;

import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.StreamsConfig;
import org.apache.kafka.streams.TopologyTestDriver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

class OrderAnalyticsTest {
    @TempDir
    Path state;

    @Test
    void groupsByEventTimeAndIgnoresDuplicatesAndExpiredArrivals() {
        var builder = new StreamsBuilder();
        var topic = "orders.created.v1";
        new OrderAnalytics().orderWindows(builder, topic);
        var config = new Properties();
        config.setProperty(StreamsConfig.APPLICATION_ID_CONFIG, "analytics-test");
        config.setProperty(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092");
        config.setProperty(StreamsConfig.STATE_DIR_CONFIG, state.toString());
        var start = Instant.parse("2026-03-01T12:00:00Z");
        try (var driver = new TopologyTestDriver(builder.build(), config)) {
            var input = driver.createInputTopic(topic, new StringSerializer(), new StringSerializer());
            input.pipeInput("order-a", "1999", start.plusSeconds(1));
            input.pipeInput("order-b", "2001", start.plusSeconds(4));
            input.pipeInput("order-a", "1999", start.plusSeconds(1));
            input.pipeInput("order-c", "399", start.plusSeconds(5));
            input.pipeInput("order-d", "100", start.plusSeconds(2)); // Late, but still within grace.
            input.pipeInput("order-e", "600", start.plusSeconds(15));
            input.pipeInput("order-f", "700", start.plusSeconds(1)); // The first window has closed.

            var store = driver.<String, String>getWindowStore(OrderAnalytics.TOTALS);
            assertThat(store.fetch(OrderAnalytics.ALL_ORDERS, start.toEpochMilli())).isEqualTo("3:4100");
            assertThat(store.fetch(OrderAnalytics.ALL_ORDERS, start.plusSeconds(5).toEpochMilli())).isEqualTo("1:399");
            assertThat(store.fetch(OrderAnalytics.ALL_ORDERS, start.plusSeconds(15).toEpochMilli())).isEqualTo("1:600");
        }
    }
}
