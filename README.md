# FinPath Core Engine

[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2-green.svg)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue.svg)](https://www.postgresql.org/)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

**Secure backend for FinPath** — a financial education platform for students and immigrants.

## 🎯 Purpose

FinPath Core Engine provides the backend infrastructure for:
- **User Management** — Profiles, visa status tracking, financial situation data
- **Financial Goals** — Goal setting, progress tracking, achievement monitoring
- **Learning Progress** — Module completion, quiz scores, time tracking
- **Event Publishing** — Kafka events for analytics and personalization
- **Audit Logging** — Full compliance trail for all data changes

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────────────────┐
│                         FinPath Core Engine                         │
├─────────────────────────────────────────────────────────────────────┤
│                                                                     │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────────────────┐  │
│  │   REST API   │  │    Auth0     │  │      Rate Limiter        │  │
│  │  Controllers │  │    JWT       │  │      (Bucket4j)          │  │
│  └──────┬───────┘  └──────┬───────┘  └──────────────────────────┘  │
│         │                 │                                         │
│         ▼                 ▼                                         │
│  ┌─────────────────────────────────────────────────────────────┐   │
│  │                    Service Layer                             │   │
│  │  UserService │ ProfileService │ GoalService │ LearningService│   │
│  └──────────────────────────┬──────────────────────────────────┘   │
│                             │                                       │
│         ┌───────────────────┼───────────────────┐                  │
│         ▼                   ▼                   ▼                  │
│  ┌────────────┐     ┌────────────┐      ┌────────────┐            │
│  │ PostgreSQL │     │   Redis    │      │   Kafka    │            │
│  │  (Data)    │     │  (Cache)   │      │  (Events)  │            │
│  └────────────┘     └────────────┘      └────────────┘            │
│                                                                     │
└─────────────────────────────────────────────────────────────────────┘
```

## 🛠️ Tech Stack

| Technology | Purpose |
|------------|---------|
| **Java 21** | Core language |
| **Spring Boot 3.2** | Application framework |
| **PostgreSQL 16** | Primary database |
| **Redis 7** | Caching & sessions |
| **Apache Kafka** | Event streaming |
| **Auth0** | Authentication (OAuth 2.0 + JWT) |
| **Flyway** | Database migrations |
| **Docker** | Containerization |

## 🚀 Quick Start

### Prerequisites

- Java 21+
- Docker & Docker Compose
- Maven 3.9+

### 1. Clone the Repository

```bash
git clone https://github.com/yourusername/finpath-core.git
cd finpath-core
```

### 2. Set Up Auth0

1. Create an Auth0 account at [auth0.com](https://auth0.com)
2. Create a new API with identifier `https://api.finpath.com`
3. Create a `.env` file:

```bash
AUTH0_DOMAIN=your-tenant.auth0.com
AUTH0_AUDIENCE=https://api.finpath.com
```

### 3. Start with Docker Compose

```bash
# Start all services (PostgreSQL, Redis, Kafka, App)
docker-compose up -d

# View logs
docker-compose logs -f finpath-core
```

### 4. Or Run Locally

```bash
# Start dependencies only
docker-compose up -d postgres redis kafka

# Run the application
./mvnw spring-boot:run
```

### 5. Verify Installation

```bash
# Health check
curl http://localhost:8080/api/v1/health/live

# Swagger UI
open http://localhost:8080/swagger-ui.html
```

## 📁 Project Structure

```
finpath-core/
├── src/
│   ├── main/
│   │   ├── java/com/finpath/core/
│   │   │   ├── config/          # Security, Redis, Kafka config
│   │   │   ├── controller/      # REST API endpoints
│   │   │   ├── dto/             # Data Transfer Objects
│   │   │   ├── entity/          # JPA entities
│   │   │   ├── event/           # Kafka event publishers
│   │   │   ├── exception/       # Custom exceptions
│   │   │   ├── repository/      # JPA repositories
│   │   │   └── service/         # Business logic
│   │   └── resources/
│   │       ├── db/migration/    # Flyway migrations
│   │       └── application.yml  # Configuration
│   └── test/
├── docker-compose.yml
├── Dockerfile
└── pom.xml
```

## 🔌 API Endpoints

### Users
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/v1/users/me` | Get current user |
| GET | `/api/v1/users/me/profile` | Get user profile |
| PATCH | `/api/v1/users/me/profile` | Update profile |
| DELETE | `/api/v1/users/me` | Delete account |

### Financial Goals
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/v1/goals` | Create goal |
| GET | `/api/v1/goals` | List all goals |
| GET | `/api/v1/goals/{id}` | Get goal by ID |
| PATCH | `/api/v1/goals/{id}` | Update goal |
| PATCH | `/api/v1/goals/{id}/progress` | Update progress |
| DELETE | `/api/v1/goals/{id}` | Delete goal |
| GET | `/api/v1/goals/summary` | Get summary stats |

### Learning
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/v1/learning/modules` | List all modules |
| GET | `/api/v1/learning/modules/{slug}` | Get module details |
| POST | `/api/v1/learning/modules/{slug}/start` | Start module |
| PATCH | `/api/v1/learning/modules/{slug}/progress` | Update progress |
| POST | `/api/v1/learning/modules/{slug}/complete` | Complete module |
| GET | `/api/v1/learning/summary` | Get learning stats |

### Health
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/v1/health/live` | Liveness probe |
| GET | `/api/v1/health/ready` | Readiness probe |
| GET | `/api/v1/health` | Detailed health |

## 🔐 Authentication

All protected endpoints require a valid JWT token from Auth0.

```bash
# Include the token in the Authorization header
curl -H "Authorization: Bearer YOUR_JWT_TOKEN" \
     http://localhost:8080/api/v1/users/me
```

## 📊 Database Schema

### Key Tables

- **users** — Core user identity (linked to Auth0)
- **user_profiles** — Extended profile with visa status, financial situation
- **financial_goals** — User financial goals with progress tracking
- **learning_modules** — Educational content modules
- **user_learning_progress** — User progress through modules
- **audit_logs** — Immutable audit trail

### Visa Status Support

```java
public enum VisaStatus {
    F1_STUDENT,      // International student
    H1B_WORKER,      // Work visa
    H4_DEPENDENT,    // Dependent visa
    L1_TRANSFER,     // Intracompany transfer
    O1_EXTRAORDINARY,// Extraordinary ability
    GREEN_CARD,      // Permanent resident
    US_CITIZEN,      // Citizen
    OTHER_VISA,      // Other types
    NO_VISA_REQUIRED // No visa needed
}
```

## 📨 Kafka Events

Events are published for downstream services (analytics, notifications):

| Topic | Events |
|-------|--------|
| `finpath-user-events` | USER_CREATED, USER_LOGIN, PROFILE_UPDATED |
| `finpath-user-events` | GOAL_CREATED, GOAL_UPDATED, GOAL_COMPLETED |
| `finpath-user-events` | LEARNING_STARTED, LEARNING_COMPLETED |
| `finpath-audit-events` | All audit log entries |

## 🧪 Testing

```bash
# Run all tests
./mvnw test

# Run with coverage
./mvnw test jacoco:report

# Integration tests only
./mvnw test -Dtest="*IntegrationTest"
```

## 🐳 Docker Commands

```bash
# Build image
docker build -t finpath-core:latest .

# Run with environment variables
docker run -p 8080:8080 \
  -e DB_HOST=host.docker.internal \
  -e REDIS_HOST=host.docker.internal \
  finpath-core:latest

# View Kafka UI (debug mode)
docker-compose --profile debug up -d
open http://localhost:8090
```

## 📈 Monitoring

- **Health Endpoints**: `/api/v1/health/*`
- **Actuator**: `/actuator/health`, `/actuator/metrics`, `/actuator/prometheus`
- **OpenAPI**: `/swagger-ui.html`

## 🔧 Configuration

Key environment variables:

| Variable | Default | Description |
|----------|---------|-------------|
| `DB_HOST` | localhost | PostgreSQL host |
| `DB_PORT` | 5432 | PostgreSQL port |
| `DB_NAME` | finpath | Database name |
| `DB_USERNAME` | finpath | Database user |
| `DB_PASSWORD` | finpath_secret | Database password |
| `REDIS_HOST` | localhost | Redis host |
| `REDIS_PORT` | 6379 | Redis port |
| `KAFKA_BOOTSTRAP_SERVERS` | localhost:9092 | Kafka servers |
| `AUTH0_DOMAIN` | - | Auth0 domain |
| `AUTH0_AUDIENCE` | - | Auth0 API audience |

## 📄 License

MIT License - see [LICENSE](LICENSE) for details.

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

---

**Built with ❤️ for students and immigrants navigating financial decisions**
