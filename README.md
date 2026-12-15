[![ci](https://github.com/pawelmakarow/payment-gateway-challenge-java/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/pawelmakarow/payment-gateway-challenge-java/actions/workflows/ci.yml?query=branch%3Amain) ![coverage](https://img.shields.io/endpoint?url=https://raw.githubusercontent.com/pawelmakarow/payment-gateway-challenge-java/badges/coverage.json) [![deployed](https://img.shields.io/endpoint?url=https://raw.githubusercontent.com/pawelmakarow/payment-gateway-challenge-java/badges/deployed.json)](https://github.com/pawelmakarow/payment-gateway-challenge-java/deployments/netcup) ![Java 17](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white) ![Spring Boot 3.1](https://img.shields.io/badge/Spring_Boot-3.1-6DB33F?logo=springboot&logoColor=white)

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

## Deploy

Each pull request gets a bot comment with a **Deploy** checkbox. Ticking it deploys the pull request's head commit to the VPS, once `ci` passed for it:

- the gateway and its own bank simulator run from `compose.deploy.yaml`, joined to the opserve observability stack;
- the public instance serves the API; its opserve portal shows metrics, logs and traces;
- the instance's domain lives in the `PUBLIC_DOMAIN` repository secret, not in the code.

The `deploy` workflow also runs by hand from the Actions tab.

## Design decisions

- **Full card number in `POST /authorize`**: _to comply with the requirements_
  - The template's request carried only the last four digits; the bank needs the full number.
  - The response still returns only the last four.
- **`Unknown` status (202)**: _to cover a slow or unresponsive bank_
  - A bank timeout leaves the outcome unknown; the payment is stored as `Unknown`.
  - The client may retry it.
- **Idempotency keys on the client and bank side**: _to make retries safe_
  - The same client key never creates a second payment.
  - The bank sees the same key for the same payment; the client's key is never sent to the bank.
  - Simultaneous requests with the same key may each reach the bank, with the same bank key; a final result is never overwritten.
- **CI**: _to maintain quality and catch regressions on each PR_
  - Every push runs unit tests with coverage, and integration tests.
- **Integration tests**: _to prove end-to-end integration with the bank_
  - They run the gateway against the bank simulator, and against a bank that never answers.
- **Logging around endpoints, bank calls and the repository**: _to see what each payment went through_
  - Each call logs its request and response at `INFO`; card number and CVV are masked.
  - At the endpoint, expected failures (not found, bank unavailable, bank timeout, bad idempotency key) log at `WARN` without a stack trace; anything else logs at `ERROR` with one.
  - A failed bank call logs at `ERROR` with its stack trace.
- **OpenTelemetry agent**: _to get metrics, traces and logs without code_
  - HTTP and JVM metrics, traces and logs, exported over OTLP; off by default.
  - With the agent, every console log line carries its `trace_id` and `span_id`.
- **Deploy from a pull request**: _to check a change on a real host before it merges_
  - Only a commit with a green `ci` run deploys; the deploy fails unless the new revision runs and authorizes a payment.
  - A simpler copy of the hello-service flow: one workflow, no rollback.
- **Business metrics**: _to see outcomes that HTTP status codes hide_
  - `payments.authorize` by `status`: Authorized and Declined both answer 201.
  - `bank.authorize` by `outcome`: Authorized, Declined, Timeout or Unavailable.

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