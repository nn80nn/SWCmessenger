# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

SWCmessenger is a secure Spring Boot messenger application with JWT authentication, WebSocket support, PostgreSQL database, and message status tracking. The project implements enterprise-grade security features including input validation, proper exception handling, and structured logging.

## Common Commands

**Build and Run:**
```bash
./mvnw clean compile
./mvnw spring-boot:run
```

**Testing:**
```bash
./mvnw test
./mvnw test -Dtest=ClassName#methodName  # Run single test
```

**Package:**
```bash
./mvnw clean package
```

## Architecture

**Technology Stack:**
- Spring Boot 3.4.2 with Java 17
- PostgreSQL database with JPA/Hibernate
- JWT authentication with JJWT library
- WebSocket messaging with SockJS fallback
- Jackson for JSON serialization
- SLF4J with Logback for logging
- Spring Security with BCrypt (12 rounds)
- Bean Validation (JSR-303)

**Security Features:**
- JWT token-based authentication with configurable expiration
- BCrypt password hashing with 12 rounds
- Input validation on all models and endpoints
- CORS restrictions (no wildcard origins)
- Global exception handling with proper error responses
- Structured logging without sensitive data exposure

**Core Components:**

1. **JWT Authentication**: `JwtService` handles token generation, validation, and email extraction. Tokens expire based on configuration and use HMAC-SHA256 signing.

2. **WebSocket Architecture**: `AuthWebSocketHandler` validates JWT tokens from URL parameters. WebSocket endpoint at `/ws` with SockJS fallback and strict CORS policy.

3. **Message System**: `MessageQueueService` handles real-time delivery with status tracking (SENT/DELIVERED/READ). Uses Jackson for JSON serialization and proper thread pool management.

4. **Validation & Error Handling**: Global exception handler provides consistent error responses. All models use Bean Validation annotations for input sanitization.

**Database Entities:**
- `Client`: User entity with validation (email, name, phone patterns)
- `ChatMessage`: Messages with status tracking and content validation
- Message status enum: SENT, DELIVERED, READ

**Key Implementation Details:**
- JWT tokens required for all WebSocket connections
- Message status automatically updated on delivery
- Heartbeat every 30 seconds with connection cleanup
- Proper thread pool shutdown on application termination
- All sensitive operations logged at appropriate levels

**Package Structure:**
- `controllers/`: REST endpoints with proper error handling
- `services/`: Business logic with JWT and message queue services
- `models/`: JPA entities with validation annotations
- `exceptions/`: Global exception handling
- `websocket/`: WebSocket handlers and session management
- `configuration/`: Spring and security configuration