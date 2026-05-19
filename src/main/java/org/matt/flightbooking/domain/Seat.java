package org.matt.flightbooking.domain;

public class Seat {
    private final int seatNumber;
    private volatile boolean booked;
    private volatile String customerId;

    public Seat(int seatNumber) {
        this.seatNumber = seatNumber;
        this.booked = false;
        this.customerId = null;
    }

    public int getSeatNumber() {
        return seatNumber;
    }

    public boolean isBooked() {
        return booked;
    }

    public String getCustomerId() {
        return customerId;
    }

    public void book(String customerId) {
        this.booked = true;
        this.customerId = customerId;
    }
}
