package org.matt.flightbooking.dto;

public record BookingRequest(
        String flightNumber,
        int seatNumber,
        String customerId,
        String idempotencyKey
) {}
