[![ci](https://github.com/pawelmakarow/payment-gateway-challenge-java/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/pawelmakarow/payment-gateway-challenge-java/actions/workflows/ci.yml?query=branch%3Amain) ![coverage](https://img.shields.io/endpoint?url=https://raw.githubusercontent.com/pawelmakarow/payment-gateway-challenge-java/badges/coverage.json) ![Java 17](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white) ![Spring Boot 3.1](https://img.shields.io/badge/Spring_Boot-3.1-6DB33F?logo=springboot&logoColor=white)

# Payment Gateway

## Run

```sh
docker compose up -d     # bank simulator on :8080
./gradlew bootRun        # gateway on :8090
```

## Test

```sh
./gradlew test                                    # unit tests
docker compose up -d && ./gradlew integrationTest # against the bank simulator
```

`integrationTest` reads `BANK_URL` (default `http://localhost:8080`).

## Telemetry

`bootRun` attaches the OpenTelemetry Java agent. Export is off by default. To send metrics, traces and logs to an OTLP collector:

```sh
OTEL_SDK_DISABLED=false \
OTEL_SERVICE_NAME=payment-gateway \
OTEL_EXPORTER_OTLP_ENDPOINT=http://localhost:4318 \
./gradlew bootRun
```

## Design decisions

**Full card number in `POST /authorize`**: __to comply with the requirements__

Initially the request carried only the last four digits. The bank needs the full card number to authorize, so the request now takes it. The response still returns only the last four.

**`Unknown` status (202)**: __to cover a slow or unresponsive bank__

A bank timeout leaves the outcome unknown. The payment is stored as `Unknown`, and the client may retry it.

**Idempotency keys on the client and bank side**: __to make retries safe__

A retry with the same client key never creates a second payment, and the bank sees the same key for the same payment. The client's key is never sent to the bank.

**CI**: __to maintain quality and catch regressions on each PR__

Every push runs unit tests with coverage, and integration tests.

**Integration tests**: __to prove end-to-end integration with the bank__

They run the gateway against the bank simulator, and against a bank that never answers.

# Instructions for candidates

This is the Java version of the Payment Gateway challenge. If you haven't already read this [README.md](https://github.com/cko-recruitment/) on the details of this exercise, please do so now.

## Requirements
- JDK 17
- Docker

## Template structure

src/ - A skeleton SpringBoot Application

test/ - Some simple JUnit tests

imposters/ - contains the bank simulator configuration. Don't change this

.editorconfig - don't change this. It ensures a consistent set of rules for submissions when reformatting code

docker-compose.yml - configures the bank simulator


## API Documentation
For documentation openAPI is included, and it can be found under the following url: **http://localhost:8090/swagger-ui/index.html**

**Feel free to change the structure of the solution, use a different library etc.**