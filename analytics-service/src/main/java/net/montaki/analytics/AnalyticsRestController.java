package net.montaki.analytics;

import org.apache.kafka.streams.StoreQueryParameters;
import org.apache.kafka.streams.errors.InvalidStateStoreException;
import org.apache.kafka.streams.state.QueryableStoreTypes;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/analytics")
class AnalyticsRestController {
    private final StreamsBuilderFactoryBean streams;

    AnalyticsRestController(StreamsBuilderFactoryBean streams) {
        this.streams = streams;
    }

    @GetMapping("/windows")
    List<WindowView> windows(@RequestParam(defaultValue = "20") int limit) {
        if (limit < 1 || limit > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Limit must be between 1 and 100");
        }
        var kafkaStreams = streams.getKafkaStreams();
        if (kafkaStreams == null) {
            throw unavailable();
        }
        try {
            var store = kafkaStreams.store(StoreQueryParameters.fromNameAndType(OrderAnalytics.TOTALS,
                    QueryableStoreTypes.<String, String>windowStore()));
            var now = Instant.now();
            var result = new ArrayList<WindowView>();
            try (var entries = store.backwardFetch(OrderAnalytics.ALL_ORDERS, now.minus(OrderAnalytics.RETENTION), now)) {
                while (entries.hasNext() && result.size() < limit) {
                    var window = entries.next();
                    var start = Instant.ofEpochMilli(window.key);
                    var totals = OrderAnalytics.Totals.decode(window.value);
                    result.add(new WindowView(start, start.plus(OrderAnalytics.WINDOW), totals.count(),
                            BigDecimal.valueOf(totals.cents(), 2)));
                }
            }
            return result;
        } catch (InvalidStateStoreException exception) {
            throw unavailable();
        }
    }

    private ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Kafka Streams state is not ready");
    }

    record WindowView(Instant start, Instant end, long count, BigDecimal total) {
    }
}
