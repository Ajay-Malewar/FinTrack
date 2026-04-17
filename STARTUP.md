# Week 2 — Startup Guide
# Run each service in a SEPARATE terminal tab in IntelliJ (Alt+F12 → + button)

# ── STARTUP ORDER (important!) ────────────────────────────────────────
# Services must start in this order:
# 1. Docker (MySQL, Redis, MailHog)
# 2. Eureka Server  ← everything registers here first
# 3. User Service   ← registers with Eureka
# 4. Account Service ← registers with Eureka, discovers User Service
# 5. API Gateway    ← last, routes to all services

# ── TERMINAL 1: Infrastructure ────────────────────────────────────────
docker-compose up -d

# ── TERMINAL 2: Eureka Server ─────────────────────────────────────────
cd eureka-server
mvn spring-boot:run
# Wait until you see "Started EurekaServerApplication"
# Then open: http://localhost:8761

# ── TERMINAL 3: User Service ──────────────────────────────────────────
cd user-service
mvn spring-boot:run
# After start → check http://localhost:8761
# You should see "USER-SERVICE" appear in the Eureka dashboard

# ── TERMINAL 4: Account Service ───────────────────────────────────────
cd account-service
mvn spring-boot:run
# After start → check http://localhost:8761
# You should see "ACCOUNT-SERVICE" appear too

# ── TERMINAL 5: API Gateway ───────────────────────────────────────────
cd api-gateway
mvn spring-boot:run
# Now ALL traffic goes through port 8080

# ── VERIFY EVERYTHING IS WORKING ─────────────────────────────────────

# 1. Eureka dashboard — all 3 services should show as UP
#    http://localhost:8761

# 2. Register a user (via gateway on port 8080, NOT 8081 directly)
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"firstName":"Ajay","lastName":"Malewar","email":"ajay@fintrack.com","password":"password123","phone":"9390892097"}'

# 3. Login and get token
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"ajay@fintrack.com","password":"password123"}'
# Copy the accessToken from response

# 4. Open a bank account (use token from step 3)
curl -X POST http://localhost:8080/api/accounts \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_TOKEN_HERE" \
  -d '{"accountType":"SAVINGS","branchName":"Hyderabad Main"}'
# You should get an account number like FT240001

# 5. Get all your accounts
curl http://localhost:8080/api/accounts \
  -H "Authorization: Bearer YOUR_TOKEN_HERE"

# ── WHAT YOU JUST BUILT ───────────────────────────────────────────────
# Client → API Gateway (8080) → [JWT validated] → Account Service (8082)
#                                                        ↓ Feign
#                                                  User Service (8081)
#                                                  [gets owner name]
#
# Eureka (8761) knows where all services are running
# Circuit breaker protects Account Service if User Service goes down
