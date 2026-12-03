# IS_Capstone_Backend

Backend service built with **Java 21**, **Spring Boot**, **Maven**, and **Supabase PostgreSQL**.

## Requirements

- **Java JDK 21** (LTS)
- **Maven 3.9+** (or IDE with built-in Maven support such as IntelliJ IDEA)
- A **Supabase** project (PostgreSQL database)

## Getting Started

1. **Configure environment variables:**
   Copy `.env.example` to `.env` and fill in your Supabase PostgreSQL credentials:
   ```bash
   cp .env.example .env
   ```

2. **Run the application:**
   ```bash
   mvn spring-boot:run
   ```

3. **Verify the server is running:**
   Open `http://localhost:8080/api/health` in your browser or API client.

## Project Structure

```text
src/main/java/com/iscapstone/backend/
├── config/          # CORS, security, and app configurations
├── controller/      # REST API endpoints
├── dto/             # Request and response payloads
├── entity/          # JPA entities mapped to PostgreSQL tables
├── exception/       # Global exception handling
├── repository/      # Spring Data JPA repositories
└── service/         # Business logic
```
