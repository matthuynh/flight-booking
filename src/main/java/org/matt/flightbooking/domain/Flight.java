package org.matt.flightbooking.domain;

import java.util.Collections;
import java.util.Map;

public class Flight {
    private final String flightNumber;
    private final Map<Integer, Seat> seats;

    public Flight(String flightNumber, Map<Integer, Seat> seats) {
        this.flightNumber = flightNumber;
        this.seats = Collections.unmodifiableMap(seats);
    }

    public String getFlightNumber() {
        return flightNumber;
    }

    public Map<Integer, Seat> getSeats() {
        return seats;
    }

    public Seat getSeat(int seatNumber) {
        return seats.get(seatNumber);
    }
}
