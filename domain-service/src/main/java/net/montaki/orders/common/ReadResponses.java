package net.montaki.orders.common;

import org.springframework.http.ResponseEntity;

import java.net.URI;

public final class ReadResponses {
    private ReadResponses() {
    }

    public record Accepted(String id) {
    }

    public static ResponseEntity<Accepted> accepted(String path, String id) {
        return ResponseEntity.accepted().location(URI.create(path + "/" + id)).body(new Accepted(id));
    }
}
