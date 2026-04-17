# FinTrack — Smart Banking API Platform

> Production-grade banking backend built with Java 21, Spring Boot 3, Microservices, and Spring AI.
> Built in 1 hour/day over 12 weeks as a portfolio project.

---

## Architecture

```
                        ┌─────────────────┐
                        │   API Gateway   │  :8080
                        │ Spring Cloud GW │
                        └────────┬────────┘
                                 │
          ┌──────────────────────┼──────────────────────┐
          │                      │                      │
   ┌──────▼──────┐      ┌───────▼───────┐     ┌────────▼───────┐
   │ User Service│      │Account Service│     │  Txn Service   │
   │    :8081    │      │    :8082      │     │    :8083       │
   └──────┬──────┘      └───────┬───────┘     └────────┬───────┘
          │                     │                      │
   ┌──────▼──────┐      ┌───────▼───────┐     ┌────────▼───────┐
   │MySQL:3306   │      │  MySQL:3306   │     │  MySQL:3306    │
   │fintrack_    │      │  fintrack_    │     │  fintrack_     │
   │users        │      │  accounts     │     │  transactions  │
   └─────────────┘      └───────────────┘     └────────────────┘
          │
   ┌──────▼──────┐      ┌───────────────┐     ┌────────────────┐
   │Redis:6379   │      │  Kafka (Upstash│     │  AI Service   │
   │ OTP storage │      │  or local)    │     │  Spring AI    │
   └─────────────┘      └───────────────┘     │  Gemini API   │
                                              └────────────────┘
```

## Tech Stack (100% Free)

| Layer | Technology |
|-------|------------|
| Language | Java 21 (Temurin — free OpenJDK) |
| Framework | Spring Boot 3.2 |
| Security | Spring Security + JWT (JJWT) |
| Database | MySQL 8 (local Docker) |
| Cache | Redis 7 (local Docker) |
| Messaging | Upstash Kafka (free tier) |
| Email (dev) | MailHog (local Docker) |
| Email (prod) | Brevo free tier (300/day) |
| AI | Google Gemini API (free tier) |
| Deploy | Railway.app (free tier) |
| CI/CD | GitHub Actions (free) |
| API Docs | Swagger UI (built-in) |

## Local Setup (One Time)

### Prerequisites
- Java 21 (https://adoptium.net)
- Docker Desktop (https://docker.com/products/docker-desktop)
- IntelliJ IDEA Community (https://jetbrains.com/idea/download)
- Git

### Start local infrastructure
```bash
# Clone the repo
git clone https://github.com/YOUR_USERNAME/fintrack.git
cd fintrack

# Start MySQL + Redis + MailHog
docker-compose up -d

# Verify everything is running
docker-compose ps
```

### Run User Service
```bash
cd user-service
mvn spring-boot:run
```

### Access points
| Service | URL |
|---------|-----|
| Swagger UI | http://localhost:8081/swagger-ui.html |
| Health Check | http://localhost:8081/actuator/health |
| MailHog (emails) | http://localhost:8025 |

## API Quick Test (copy-paste into Postman or terminal)

### Register
```bash
curl -X POST http://localhost:8081/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "firstName": "Ajay",
    "lastName": "Malewar",
    "email": "ajay@fintrack.com",
    "password": "password123",
    "phone": "9390892097"
  }'
```

### Login
```bash
curl -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "ajay@fintrack.com", "password": "password123"}'
```

### Get Profile (use token from login)
```bash
curl http://localhost:8081/api/users/me \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN_HERE"
```

## Build Progress

- [x] Week 1–2: User Service — Java 21, Spring Security, JWT, RBAC, OTP
- [ ] Week 3: Account Service — Microservices, API Gateway, Eureka
- [ ] Week 4: Transaction Service — JPA transactions, rate limiting
- [ ] Week 5: Notification Service — Kafka, async email
- [ ] Week 6–7: Report Service + CI/CD + Kubernetes
- [ ] Week 8: AI Assistant — Spring AI + Gemini

## Concepts Demonstrated

`Java 21 Records` `Spring Boot 3` `Spring Security Filter Chain` `JWT Access + Refresh Tokens`
`RBAC with @PreAuthorize` `BCrypt Password Hashing` `Redis OTP Storage` `@Async Email`
`Spring Data JPA Auditing` `Bean Validation` `Global Exception Handling` `Swagger UI`
`Docker Compose` `GitHub Actions CI/CD`

---
*Built by Ajay Namdev Malewar — Java Backend Developer*
