package org.matt.flightbooking.controller;

import org.matt.flightbooking.dto.BookingRequest;
import org.matt.flightbooking.dto.BookingResponse;
import org.matt.flightbooking.service.BookingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    public ResponseEntity<BookingResponse> book(@RequestBody BookingRequest request) {
        BookingResponse response = bookingService.bookSeat(request);
        return ResponseEntity.ok(response);
    }
}
