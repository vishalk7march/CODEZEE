# Judge0 — Online Code Judge

A LeetCode-style online code judge built with **Java Spring Boot** (backend) and **vanilla HTML/CSS/JS** (frontend).

---

## Project Structure

```
code-judge/
├── pom.xml                          ← Maven build file
├── src/main/java/com/codejudge/
│   ├── CodeJudgeApplication.java    ← Spring Boot entry point
│   ├── controller/
│   │   └── JudgeController.java     ← REST API endpoints
│   ├── model/
│   │   ├── Problem.java             ← Problem entity
│   │   ├── TestCase.java            ← Test case entity
│   │   └── Submission.java          ← Submission entity
│   ├── dto/
│   │   └── Dtos.java                ← Request/Response DTOs
│   └── service/
│       ├── CodeExecutionEngine.java ← Compiles & runs code in subprocess
│       ├── JudgeService.java        ← Core judge orchestration
│       ├── Repositories.java        ← JPA repositories
│       └── DataSeeder.java          ← Seeds sample problems on startup
├── src/main/resources/
│   └── application.properties       ← App config (H2, port, etc.)
└── frontend/
    ├── index.html                   ← Main UI
    ├── css/style.css                ← Styles
    └── js/app.js                    ← API calls & UI logic
```

---

## Prerequisites

| Tool | Version |
|------|---------|
| Java JDK | 17+ |
| Maven | 3.8+ |
| Python 3 | (optional, for Python submissions) |
| g++ | (optional, for C++ submissions) |

---

## Running the Backend

```bash
# 1. Clone / unzip the project
cd code-judge

# 2. Build & run
mvn spring-boot:run
```

The server starts at **http://localhost:8080**

- H2 console: http://localhost:8080/h2-console  
  (JDBC URL: `jdbc:h2:mem:codejudge`, user: `sa`, password: empty)
- Health check: http://localhost:8080/api/health

---

## Running the Frontend

Open `frontend/index.html` directly in your browser, **or** serve it with any static server:

```bash
# Option A — Python
cd frontend
python3 -m http.server 5500

# Option B — Node (npx)
cd frontend
npx serve .
```

Then visit **http://localhost:5500**

---

## REST API Reference

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/problems` | List all problems (pass `?username=` for solved flags) |
| GET | `/api/problems/{id}` | Get problem detail + starter code (`?language=java`) |
| POST | `/api/run` | Run against sample test cases only |
| POST | `/api/submit` | Full submission (all test cases, persisted) |
| GET | `/api/submissions` | Submission history (`?username=`) |
| GET | `/api/health` | Server health check |

### POST /api/run — Request body
```json
{
  "problemId": 1,
  "code": "class Solution { ... }",
  "language": "java",
  "username": "alice",
  "runOnly": true
}
```

### POST /api/run — Response
```json
{
  "status": "ACCEPTED",
  "testsPassed": 3,
  "totalTests": 3,
  "runtimeMs": 45,
  "memoryKb": 12345,
  "results": [
    { "caseNumber": 1, "input": "...", "expectedOutput": "...", "actualOutput": "...", "passed": true, "runtimeMs": 15 }
  ]
}
```

---

## Supported Languages

| Language | Runtime | Notes |
|----------|---------|-------|
| Java | JDK 17 | Compiled with `javac`, run with `java` |
| Python | Python 3 | Run directly with `python3` |
| C++ | g++ | Compiled with `-O2 -std=c++17` |

---

## Production Considerations

The current execution engine runs code as OS subprocesses in temp directories. Before deploying to production, you should:

1. **Sandbox with Docker** — run each submission in an isolated container  
2. **Add resource limits** — CPU time, memory, file size via `ulimit` or cgroups  
3. **Use a real database** — replace H2 with PostgreSQL or MySQL  
4. **Add authentication** — Spring Security + JWT  
5. **Rate limiting** — prevent abuse of the judge endpoint  
6. **Queue submissions** — use a message queue (RabbitMQ/Kafka) for async judging  

---

## Switching to PostgreSQL

In `application.properties`, replace:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/codejudge
spring.datasource.driver-class-name=org.postgresql.Driver
spring.datasource.username=your_user
spring.datasource.password=your_password
spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect
spring.jpa.hibernate.ddl-auto=update
```

And add to `pom.xml`:
```xml
<dependency>
  <groupId>org.postgresql</groupId>
  <artifactId>postgresql</artifactId>
</dependency>
```
