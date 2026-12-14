[![ci](https://github.com/pawelmakarow/payment-gateway-challenge-java/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/pawelmakarow/payment-gateway-challenge-java/actions/workflows/ci.yml?query=branch%3Amain) ![coverage](https://img.shields.io/endpoint?url=https://raw.githubusercontent.com/pawelmakarow/payment-gateway-challenge-java/badges/coverage.json) ![Java 17](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white) ![Spring Boot 3.1](https://img.shields.io/badge/Spring_Boot-3.1-6DB33F?logo=springboot&logoColor=white)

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