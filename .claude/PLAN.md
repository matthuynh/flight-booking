# Plan: Flight Booking System

## Context
Bootstrap a minimal flight seat booking feature on an existing bare Spring Boot 4.0.6 / Java 21 project. The project has no domain logic yet — only a `@SpringBootApplication` main class. The goal is to add a single `POST /bookings` REST endpoint that lets a client book a numbered seat on a known flight, with thread-safe overbooking prevention, idempotency support, and clear HTTP error codes. All state is in-memory; no database is used.

---

## Architecture: Controller → Service → In-Memory Store

```
org.matt.flightbooking/
├── domain/
│   ├── Seat.java            — mutable domain object (seat number + booked flag + customerId)
│   └── Flight.java          — immutable after init; Map<Integer, Seat> for O(1) lookup
├── dto/
│   ├── BookingRequest.java  — Java record {flightNumber, seatNumber, customerId, idempotencyKey}
│   └── BookingResponse.java — Java record {flightNumber, seatNumber, customerId, message}
├── exception/
│   ├── FlightNotFoundException.java
│   ├── SeatNotFoundException.java
│   └── SeatAlreadyBookedException.java
├── store/
│   ├── FlightStore.java          — @Component; pre-loads MH-101 via @PostConstruct
│   └── IdempotencyStore.java     — @Component; ConcurrentHashMap<String, BookingResponse>
├── service/
│   └── BookingService.java  — business logic + concurrency control + idempotency check
└── controller/
    ├── BookingController.java       — POST /bookings
    └── GlobalExceptionHandler.java  — @RestControllerAdvice maps exceptions → HTTP status
```

---

## Pre-Loaded Data

- **Flight number:** `MH-101`
- **Seats:** 20 seats, numbered 1–20

Generated in `FlightStore.init()`:
```java
for (int i = 1; i <= 20; i++)
    seats.add(new Seat(i));
```

---

## Key Design Decisions

**Thread-safe overbooking prevention:** `synchronized (seat)` in `BookingService.bookSeat()`.
- Lock is per-seat, not global — concurrent bookings for different seats don't block each other.
- `Seat.booked` and `Seat.customerId` are `volatile` for cross-thread visibility.
- `AtomicBoolean` alone is insufficient because we must atomically read `booked` AND set `customerId`.

**Idempotency:** Client provides an `idempotencyKey` string in the request body.
- `IdempotencyStore` holds a `ConcurrentHashMap<String, BookingResponse>`.
- In `BookingService.bookSeat()`, check the store before processing: if the key exists, return the cached `BookingResponse` immediately (no seat mutation).
- After a successful booking, store the response keyed by `idempotencyKey`.
- Idempotency check happens before the seat lock — a cached hit is a fast-path return with no contention.
- Only successful bookings (200 OK) are cached; error responses are not stored.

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
| Create | `src/main/java/org/matt/flightbooking/store/IdempotencyStore.java` |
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
{"flightNumber": "MH-101", "seatNumber": 7, "customerId": "CUST-001", "idempotencyKey": "uuid-or-any-string"}
```

**200 OK (new booking):**
```json
{"flightNumber": "MH-101", "seatNumber": 7, "customerId": "CUST-001", "message": "Seat booked successfully"}
```

**200 OK (duplicate idempotency key — returns cached response):**
```json
{"flightNumber": "MH-101", "seatNumber": 7, "customerId": "CUST-001", "message": "Seat booked successfully"}
```

**409 Conflict (seat taken):**
```json
{"error": "Seat 7 is already booked"}
```

**404 Not Found:**
```json
{"error": "Flight XX-999 not found"}
```

---

## Implementation Steps

| # | Step | Status |
|---|---|---|
| 1 | Create data model (`Seat.java`, `Flight.java`) and DTOs (`BookingRequest.java`, `BookingResponse.java`, exceptions) | ✅ DONE |
| 2 | Create in-memory stores (`FlightStore.java`, `IdempotencyStore.java`) | ✅ DONE |
| 3 | Create booking service (`BookingService.java`) | ⬜ TODO |
| 4 | Create REST controller (`BookingController.java`, `GlobalExceptionHandler.java`) | ⬜ TODO |

---

## Verification

1. Start server: `./gradlew bootRun`
2. Book a seat: `curl -X POST http://localhost:8080/bookings -H "Content-Type: application/json" -d '{"flightNumber":"MH-101","seatNumber":7,"customerId":"CUST-001","idempotencyKey":"key-001"}'`
3. Confirm 200 OK response
4. Repeat same request with same `idempotencyKey` — confirm 200 OK with identical cached response
5. Send same seat/flight but a different `idempotencyKey` — confirm 409 Conflict
6. Try unknown flight — confirm 404
7. Try seat number out of range (e.g. 21) — confirm 404
8. Concurrency test: fire 10 parallel requests for the same seat with different idempotency keys, verify exactly one 200 and nine 409s
