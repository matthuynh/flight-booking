package org.matt.flightbooking.dto;

public record BookingResponse(
        String flightNumber,
        int seatNumber,
        String customerId,
        String message
) {}
