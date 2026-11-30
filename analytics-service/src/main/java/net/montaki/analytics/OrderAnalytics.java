package net.montaki.analytics;

import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.*;
import org.apache.kafka.streams.processor.api.FixedKeyProcessor;
import org.apache.kafka.streams.processor.api.FixedKeyProcessorContext;
import org.apache.kafka.streams.processor.api.FixedKeyRecord;
import org.apache.kafka.streams.state.KeyValueStore;
import org.apache.kafka.streams.state.Stores;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration(proxyBeanMethods = false)
class OrderAnalytics {
    static final String TOTALS = "order-five-second-windows";
    static final String ALL_ORDERS = "orders";
    static final Duration WINDOW = Duration.ofSeconds(5);
    static final Duration GRACE = Duration.ofSeconds(10);
    static final Duration RETENTION = Duration.ofHours(1);
    private static final String SEEN = "seen-order-ids";

    @Bean
    KTable<Windowed<String>, String> orderWindows(StreamsBuilder builder,
                                                 @Value("${orders.analytics.topic:orders.created.v1}") String topic) {
        builder.addStateStore(Stores.keyValueStoreBuilder(Stores.persistentKeyValueStore(SEEN), Serdes.String(), Serdes.Long()));
        return builder.stream(topic, Consumed.with(Serdes.String(), Serdes.String()))
                .processValues(FirstOrder::new, SEEN)
                .groupBy((id, cents) -> ALL_ORDERS, Grouped.<String, Long>with(Serdes.String(), Serdes.Long())
                        .withName("orders-global"))
                .windowedBy(TimeWindows.ofSizeAndGrace(WINDOW, GRACE))
                .aggregate(() -> "0:0", (key, cents, previous) -> Totals.decode(previous).add(cents).encode(),
                        Materialized.<String, String>as(Stores.persistentWindowStore(TOTALS, RETENTION, WINDOW, false))
                                .withKeySerde(Serdes.String()).withValueSerde(Serdes.String()));
    }

    private static class FirstOrder implements FixedKeyProcessor<String, String, Long> {
        private FixedKeyProcessorContext<String, Long> context;
        private KeyValueStore<String, Long> seen;

        @Override
        public void init(FixedKeyProcessorContext<String, Long> context) {
            this.context = context;
            seen = context.getStateStore(SEEN);
        }

        @Override
        public void process(FixedKeyRecord<String, String> record) {
            if (record.key() == null || record.value() == null || seen.get(record.key()) != null) {
                return;
            }
            long cents;
            try {
                cents = Long.parseLong(record.value());
            } catch (NumberFormatException ignored) {
                return;
            }
            if (cents >= 0) {
                seen.put(record.key(), record.timestamp());
                context.forward(record.withValue(cents));
            }
        }
    }

    record Totals(long count, long cents) {
        Totals add(long amount) {
            return new Totals(Math.addExact(count, 1), Math.addExact(cents, amount));
        }

        String encode() {
            return count + ":" + cents;
        }

        static Totals decode(String value) {
            var fields = value.split(":", 2);
            return new Totals(Long.parseLong(fields[0]), Long.parseLong(fields[1]));
        }
    }
}
