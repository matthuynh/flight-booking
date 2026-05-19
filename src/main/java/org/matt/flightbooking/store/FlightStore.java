package org.matt.flightbooking.store;

import jakarta.annotation.PostConstruct;
import org.matt.flightbooking.domain.Flight;
import org.matt.flightbooking.domain.Seat;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class FlightStore {

    private final Map<String, Flight> flights = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        Map<Integer, Seat> seats = new HashMap<>();
        for (int i = 1; i <= 20; i++) {
            seats.put(i, new Seat(i));
        }
        flights.put("MH-101", new Flight("MH-101", seats));
    }

    public Flight findByFlightNumber(String flightNumber) {
        return flights.get(flightNumber);
    }
}
