package org.matt.flightbooking.exception;

public class SeatNotFoundException extends RuntimeException {
    public SeatNotFoundException(int seatNumber) {
        super("Seat " + seatNumber + " not found");
    }
}
