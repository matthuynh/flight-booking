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
