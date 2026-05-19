package org.matt.flightbooking.store;

import org.matt.flightbooking.dto.BookingResponse;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

@Component
public class IdempotencyStore {

    private final ConcurrentHashMap<String, BookingResponse> store = new ConcurrentHashMap<>();

    public BookingResponse get(String idempotencyKey) {
        return store.get(idempotencyKey);
    }

    public void put(String idempotencyKey, BookingResponse response) {
        store.put(idempotencyKey, response);
    }
}
