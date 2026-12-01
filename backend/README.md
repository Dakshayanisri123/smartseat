# SmartSeat – Spring Boot Backend

Spring Boot 3 (Java 21) REST API backend for **SmartSeat – Smart College Exam Seat Allocation System**, backed by MySQL 8 and JWT authentication.

## Prerequisites

- Java 21 (JDK 21)
- Apache Maven 3.9+
- MySQL 8.x running on `localhost:3306`

## 1. MySQL Database Setup

Create the database (or allow `createDatabaseIfNotExist=true` in `DB_URL` to create it automatically):

```sql
CREATE DATABASE IF NOT EXISTS smartseat_db;
```

## 2. Environment Variables Configuration

Never hardcode database passwords, JWT secrets, or AI API keys. Configure them via environment variables before running:

### PowerShell (Windows)

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/smartseat_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your_mysql_password"
$env:JWT_SECRET = "your-base64-or-long-256bit-secret-key-at-least-32-characters"
# Optional: Gemini API key for LLM-enhanced student chatbot (falls back to grounded rule-based engine if omitted)
$env:AI_API_KEY = ""
```

### Command Prompt (`cmd`)

```cmd
set DB_URL=jdbc:mysql://localhost:3306/smartseat_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
set DB_USERNAME=root
set DB_PASSWORD=your_mysql_password
set JWT_SECRET=your-base64-or-long-256bit-secret-key-at-least-32-characters
```

## 3. Running the Backend

```powershell
cd backend
mvn clean spring-boot:run
```

Or build and run the executable JAR:

```powershell
cd backend
mvn clean package -DskipTests
java -jar target/smartseat-backend-1.0.0.jar
```

The backend runs on `http://localhost:8080`.

## 4. Running Tests

Tests run against an isolated H2 in-memory database (`MODE=MySQL`) with zero external dependencies:

```powershell
cd backend
mvn clean test
```

## 5. Swagger / OpenAPI Documentation

Once the backend is running, open:

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

## 6. Demo Credentials (Local Demonstration Only)

On first startup against an empty database, `DataSeeder` automatically seeds 8 rooms (628 total seats), 760 students (CSE, ECE, ME, Civil), 6 exams, and published Day 1 Morning / Day 2 Morning seating charts:

- **Teacher / Exam Cell Portal**
  - Email: `examcell@college.edu`
  - Password: `teacher123`
- **Student Portal**
  - Roll Number: `2400080261` (or email `2400080261@smartseat.edu`)
  - Password: `student123`
