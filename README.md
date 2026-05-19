# Flight Booking

## Prerequisites

- Java 21 (via Homebrew: `brew install openjdk@21`)

Your shell's `JAVA_HOME` must point to Java 21. If it doesn't, set it permanently in `~/.zshrc`:

```sh
echo 'export JAVA_HOME=/opt/homebrew/opt/openjdk@21' >> ~/.zshrc
source ~/.zshrc
```

Verify:

```sh
java -version   # should show 21.x.x
```

## Run the server

```sh
./gradlew bootRun
```

The server starts on **http://localhost:8080**.

To stop it, press `Ctrl+C`.

## Build

```sh
./gradlew build
```

## Run tests

```sh
./gradlew test
```

## API: POST /bookings

### Book a seat

```sh
curl -s -w "\nHTTP %{http_code}\n" -X POST http://localhost:8080/bookings \
  -H "Content-Type: application/json" \
  -d '{"flightNumber":"MH-101","seatNumber":7,"customerId":"CUST-001","idempotencyKey":"key-001"}'
```

Expected: `200 OK`
```json
{"flightNumber":"MH-101","seatNumber":7,"customerId":"CUST-001","message":"Seat booked successfully"}
```

### Repeat with the same idempotency key (returns cached response)

```sh
curl -s -w "\nHTTP %{http_code}\n" -X POST http://localhost:8080/bookings \
  -H "Content-Type: application/json" \
  -d '{"flightNumber":"MH-101","seatNumber":7,"customerId":"CUST-001","idempotencyKey":"key-001"}'
```

Expected: `200 OK` — identical response from cache.

### Attempt to book an already-taken seat with a new idempotency key

```sh
curl -s -w "\nHTTP %{http_code}\n" -X POST http://localhost:8080/bookings \
  -H "Content-Type: application/json" \
  -d '{"flightNumber":"MH-101","seatNumber":7,"customerId":"CUST-002","idempotencyKey":"key-002"}'
```

Expected: `409 Conflict`
```json
{"error":"Seat 7 is already booked"}
```

### Unknown flight

```sh
curl -s -w "\nHTTP %{http_code}\n" -X POST http://localhost:8080/bookings \
  -H "Content-Type: application/json" \
  -d '{"flightNumber":"XX-999","seatNumber":1,"customerId":"CUST-001","idempotencyKey":"key-003"}'
```

Expected: `404 Not Found`
```json
{"error":"Flight XX-999 not found"}
```

### Seat number out of range

```sh
curl -s -w "\nHTTP %{http_code}\n" -X POST http://localhost:8080/bookings \
  -H "Content-Type: application/json" \
  -d '{"flightNumber":"MH-101","seatNumber":21,"customerId":"CUST-001","idempotencyKey":"key-004"}'
```

Expected: `404 Not Found`
```json
{"error":"Seat 21 not found"}
```

### Concurrency test — 10 parallel requests for the same seat, but with different customer IDs and different idempotency keys

Exactly one should succeed (200) and nine should fail (409):

```sh
for i in $(seq 1 10); do
  curl -s -w " HTTP %{http_code}\n" -X POST http://localhost:8080/bookings \
    -H "Content-Type: application/json" \
    -d "{\"flightNumber\":\"MH-101\",\"seatNumber\":5,\"customerId\":\"CUST-00$i\",\"idempotencyKey\":\"conc-$i\"}" &
done
wait
```

### Concurrency test — 10 parallel requests for the same seat and same customer ID with the same idempotency key

All 10 should succeed with a 200. Only 1 request actually booked the seat, the other 9 should return the idempotent response.

```sh
for i in $(seq 1 10); do
  curl -s -w " HTTP %{http_code}\n" -X POST http://localhost:8080/bookings \
    -H "Content-Type: application/json" \
    -d "{\"flightNumber\":\"MH-101\",\"seatNumber\":11,\"customerId\":\"CUST-001\",\"idempotencyKey\":\"conc-1\"}" &
done
wait
```

Expected: one line containing `200` and nine lines containing `409` (order may vary).
