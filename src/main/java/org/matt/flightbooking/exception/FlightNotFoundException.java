package org.matt.flightbooking.exception;

public class FlightNotFoundException extends RuntimeException {
    public FlightNotFoundException(String flightNumber) {
        super("Flight " + flightNumber + " not found");
    }
}
