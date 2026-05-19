# Plan: Flight Booking System

## Context
Bootstrap a minimal flight seat booking feature on an existing bare Spring Boot 4.0.6 / Java 21 project. The project has no domain logic yet — only a `@SpringBootApplication` main class. The goal is to add a single `POST /bookings` REST endpoint that lets a client book a named seat on a known flight, with thread-safe overbooking prevention and clear HTTP error codes. All state is in-memory; no database is used.

---

## Architecture: Controller → Service → In-Memory Store

```
org.matt.flightbooking/
├── domain/
│   ├── Seat.java            — mutable domain object (seat number + booked flag + customerId)
│   └── Flight.java          — immutable after init; Map<String, Seat> for O(1) lookup
├── dto/
│   ├── BookingRequest.java  — Java record {flightNumber, seatNumber, customerId}
│   └── BookingResponse.java — Java record {flightNumber, seatNumber, customerId, message}
├── exception/
│   ├── FlightNotFoundException.java
│   ├── SeatNotFoundException.java
│   └── SeatAlreadyBookedException.java
├── store/
│   └── FlightStore.java     — @Component; pre-loads MH-101 via @PostConstruct
├── service/
│   └── BookingService.java  — business logic + concurrency control
└── controller/
    ├── BookingController.java       — POST /bookings
    └── GlobalExceptionHandler.java  — @RestControllerAdvice maps exceptions → HTTP status
```

---

## Pre-Loaded Data

- **Flight number:** `MH-101`
- **Seats:** 20 seats — rows 1–5, columns A/B/C/D (e.g. `1A`, `3C`, `5D`)

Generated in `FlightStore.init()`:
```java
String[] cols = {"A", "B", "C", "D"};
for (int row = 1; row <= 5; row++)
    for (String col : cols)
        seats.add(new Seat(row + col));
```

---

## Key Design Decisions

**Thread-safe overbooking prevention:** `synchronized (seat)` in `BookingService.bookSeat()`.
- Lock is per-seat, not global — concurrent bookings for different seats don't block each other.
- `Seat.booked` and `Seat.customerId` are `volatile` for cross-thread visibility.
- `AtomicBoolean` alone is insufficient because we must atomically read `booked` AND set `customerId`.

**Exception → HTTP mapping:**
| Exception | HTTP Status |
|---|---|
| `FlightNotFoundException` | 404 Not Found |
| `SeatNotFoundException` | 404 Not Found |
| `SeatAlreadyBookedException` | 409 Conflict |

**No extra dependencies** — plain Java only, no Lombok, no validation annotations.

**Java records for DTOs** — `BookingRequest` and `BookingResponse`.

---

## Files Created/Modified

| Action | File |
|---|---|
| Create | `src/main/java/org/matt/flightbooking/domain/Seat.java` |
| Create | `src/main/java/org/matt/flightbooking/domain/Flight.java` |
| Create | `src/main/java/org/matt/flightbooking/dto/BookingRequest.java` |
| Create | `src/main/java/org/matt/flightbooking/dto/BookingResponse.java` |
| Create | `src/main/java/org/matt/flightbooking/exception/FlightNotFoundException.java` |
| Create | `src/main/java/org/matt/flightbooking/exception/SeatNotFoundException.java` |
| Create | `src/main/java/org/matt/flightbooking/exception/SeatAlreadyBookedException.java` |
| Create | `src/main/java/org/matt/flightbooking/store/FlightStore.java` |
| Create | `src/main/java/org/matt/flightbooking/service/BookingService.java` |
| Create | `src/main/java/org/matt/flightbooking/controller/BookingController.java` |
| Create | `src/main/java/org/matt/flightbooking/controller/GlobalExceptionHandler.java` |
| Create | `CLAUDE.md` |
| Modify | `src/main/java/org/matt/flightbooking/FlightBookingApplication.java` |
| Create | `src/test/java/org/matt/flightbooking/service/BookingServiceTest.java` |
| Create | `src/test/java/org/matt/flightbooking/controller/BookingControllerTest.java` |

---

## API

### POST /bookings

**Request:**
```json
{"flightNumber": "MH-101", "seatNumber": "3C", "customerId": "CUST-001"}
```

**200 OK:**
```json
{"flightNumber": "MH-101", "seatNumber": "3C", "customerId": "CUST-001", "message": "Seat booked successfully"}
```

**409 Conflict (seat taken):**
```json
{"error": "Seat 3C is already booked"}
```

**404 Not Found:**
```json
{"error": "Flight XX-999 not found"}
```

---

## Verification

1. Start server: `./gradlew bootRun`
2. Book a seat: `curl -X POST http://localhost:8080/bookings -H "Content-Type: application/json" -d '{"flightNumber":"MH-101","seatNumber":"3C","customerId":"CUST-001"}'`
3. Confirm 200 OK response
4. Repeat same request — confirm 409 Conflict
5. Try unknown flight — confirm 404
6. Try unknown seat — confirm 404
7. Concurrency test: fire 10 parallel requests for the same seat, verify exactly one 200 and nine 409s
