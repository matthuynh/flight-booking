package org.matt.flightbooking.service;

import org.matt.flightbooking.domain.Flight;
import org.matt.flightbooking.domain.Seat;
import org.matt.flightbooking.dto.BookingRequest;
import org.matt.flightbooking.dto.BookingResponse;
import org.matt.flightbooking.exception.FlightNotFoundException;
import org.matt.flightbooking.exception.SeatAlreadyBookedException;
import org.matt.flightbooking.exception.SeatNotFoundException;
import org.matt.flightbooking.store.FlightStore;
import org.matt.flightbooking.store.IdempotencyStore;
import org.springframework.stereotype.Service;

@Service
public class BookingService {

    private final FlightStore flightStore;
    private final IdempotencyStore idempotencyStore;

    public BookingService(FlightStore flightStore, IdempotencyStore idempotencyStore) {
        this.flightStore = flightStore;
        this.idempotencyStore = idempotencyStore;
    }

    public BookingResponse bookSeat(BookingRequest request) {
        if (request.idempotencyKey() == null) {
            throw new IllegalArgumentException("idempotencyKey is required");
        }

        BookingResponse cached = idempotencyStore.get(request.idempotencyKey());
        if (cached != null) {
            return cached;
        }

        Flight flight = flightStore.findByFlightNumber(request.flightNumber());
        if (flight == null) {
            throw new FlightNotFoundException(request.flightNumber());
        }

        Seat seat = flight.getSeat(request.seatNumber());
        if (seat == null) {
            throw new SeatNotFoundException(request.seatNumber());
        }

        synchronized (seat) {
            if (seat.isBooked()) {
                BookingResponse existingResponse = idempotencyStore.get(request.idempotencyKey());
                if (existingResponse != null) return existingResponse;
                throw new SeatAlreadyBookedException(request.seatNumber());
            }
            seat.book(request.customerId());
        }

        BookingResponse response = new BookingResponse(
                request.flightNumber(),
                request.seatNumber(),
                request.customerId(),
                "Seat booked successfully"
        );
        idempotencyStore.put(request.idempotencyKey(), response);
        return response;
    }
}
