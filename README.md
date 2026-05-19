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
curl -s -X POST http://localhost:8080/bookings \
  -H "Content-Type: application/json" \
  -d '{"flightNumber":"MH-101","seatNumber":7,"customerId":"CUST-001","idempotencyKey":"key-001"}' | jq
```

Expected: `200 OK`
```json
{"flightNumber":"MH-101","seatNumber":7,"customerId":"CUST-001","message":"Seat booked successfully"}
```

### Repeat with the same idempotency key (returns cached response)

```sh
curl -s -X POST http://localhost:8080/bookings \
  -H "Content-Type: application/json" \
  -d '{"flightNumber":"MH-101","seatNumber":7,"customerId":"CUST-001","idempotencyKey":"key-001"}' | jq
```

Expected: `200 OK` — identical response from cache.

### Attempt to book an already-taken seat with a new idempotency key

```sh
curl -s -o /dev/null -w "%{http_code}" -X POST http://localhost:8080/bookings \
  -H "Content-Type: application/json" \
  -d '{"flightNumber":"MH-101","seatNumber":7,"customerId":"CUST-002","idempotencyKey":"key-002"}'
```

Expected: `409 Conflict`
```json
{"error":"Seat 7 is already booked"}
```

### Unknown flight

```sh
curl -s -X POST http://localhost:8080/bookings \
  -H "Content-Type: application/json" \
  -d '{"flightNumber":"XX-999","seatNumber":1,"customerId":"CUST-001","idempotencyKey":"key-003"}' | jq
```

Expected: `404 Not Found`
```json
{"error":"Flight XX-999 not found"}
```

### Seat number out of range

```sh
curl -s -X POST http://localhost:8080/bookings \
  -H "Content-Type: application/json" \
  -d '{"flightNumber":"MH-101","seatNumber":21,"customerId":"CUST-001","idempotencyKey":"key-004"}' | jq
```

Expected: `404 Not Found`
```json
{"error":"Seat 21 not found on flight MH-101"}
```

### Concurrency test — 10 parallel requests for the same seat

Exactly one should succeed (200) and nine should fail (409):

```sh
for i in $(seq 1 10); do
  curl -s -o /dev/null -w "%{http_code}\n" -X POST http://localhost:8080/bookings \
    -H "Content-Type: application/json" \
    -d "{\"flightNumber\":\"MH-101\",\"seatNumber\":5,\"customerId\":\"CUST-00$i\",\"idempotencyKey\":\"conc-$i\"}" &
done
wait
```

Expected: one `200` and nine `409` lines (order may vary).
